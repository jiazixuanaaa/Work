#!/usr/bin/env python3
"""Adapter from a local BOSS scraper command to Boss Radar stdout JSON.

The Java backend executes this script as an external worker. This script reads
the backend-provided BOSS_COLLECTOR_* environment variables, optionally invokes
an existing local scraper such as eatmoreduck/boss-zhipin-scraper, normalizes
common field names, and prints one JSON object to stdout.

It does not store credentials and does not bypass login, captcha, or risk
controls. The wrapped scraper must reuse the user's already-authorized local
browser session.
"""

from __future__ import annotations

import argparse
import json
import math
import os
import shlex
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import Any


JOB_LIST_FIELDS = ("jobs", "items", "data", "results", "jobList", "job_list", "list", "rows")

TITLE_FIELDS = (
    "title",
    "jobTitle",
    "job_title",
    "jobName",
    "job_name",
    "positionName",
    "position",
    "name",
    "job",
    "position_name",
    "职位名称",
    "岗位名称",
    "职位",
    "岗位",
)

COMPANY_FIELDS = (
    "companyName",
    "company",
    "company_name",
    "brandName",
    "brand_name",
    "companyShortName",
    "company_short_name",
    "公司名称",
    "公司",
)

URL_FIELDS = (
    "detailUrl",
    "detail_url",
    "jobUrl",
    "job_url",
    "url",
    "link",
    "href",
    "详情链接",
    "职位链接",
    "链接",
)

ID_FIELDS = (
    "platformJobId",
    "platform_job_id",
    "jobId",
    "job_id",
    "encryptJobId",
    "securityId",
    "lid",
)

CITY_FIELDS = ("city", "area", "jobArea", "job_area", "location", "城市", "地区", "工作地点")
SALARY_FIELDS = ("salaryText", "salary_text", "salary", "薪资", "薪资范围")
EXPERIENCE_FIELDS = (
    "experienceRequirement",
    "experience_requirement",
    "experience",
    "jobExperience",
    "exp",
    "经验",
    "经验要求",
)
EDUCATION_FIELDS = ("educationRequirement", "education_requirement", "education", "degree", "学历", "学历要求")
DESCRIPTION_FIELDS = (
    "rawDescription",
    "raw_description",
    "description",
    "jobDescription",
    "requirement",
    "text",
    "岗位描述",
    "职位描述",
    "要求",
)
PUBLISH_TIME_FIELDS = ("publishTime", "publish_time", "updatedAt", "updated_at", "发布时间", "更新时间")


def main() -> int:
    """Run the worker adapter and write normalized JSON to stdout."""
    parser = argparse.ArgumentParser(description="Normalize local BOSS scraper output for Boss Radar.")
    parser.add_argument("--command-template", default=os.getenv("BOSS_WORKER_COMMAND_TEMPLATE", ""))
    parser.add_argument("--input-json", default="", help="Read scraper JSON from this file instead of running a command.")
    parser.add_argument("--result-dir", default="", help="Directory to scan for a JSON result file when stdout is not JSON.")
    parser.add_argument("--timeout", type=int, default=int(os.getenv("BOSS_WORKER_TIMEOUT_SECONDS", "120")))
    parser.add_argument("--page-size", type=int, default=int(os.getenv("BOSS_WORKER_PAGE_SIZE", "15")))
    parser.add_argument("--shell", action="store_true", help="Run the command template through the OS shell.")
    parser.add_argument("--debug", action="store_true", help="Write diagnostic details to stderr.")
    parser.add_argument("--self-test", action="store_true", help="Print a sample normalized response and exit.")
    args = parser.parse_args()

    if args.self_test:
        write_json(normalize_output(sample_payload(), page_count=1))
        return 0

    values = worker_values(args.page_size)
    with tempfile.TemporaryDirectory(prefix="boss-worker-") as temp_dir:
        result_dir = Path(args.result_dir or temp_dir)
        values["result_dir"] = str(result_dir)

        if args.input_json:
            payload = read_json_file(Path(args.input_json))
            write_json(normalize_output(payload, page_count=values["pages"]))
            return 0

        if not args.command_template.strip():
            print(
                "Missing --command-template or BOSS_WORKER_COMMAND_TEMPLATE. "
                "Use --self-test to verify the adapter contract.",
                file=sys.stderr,
            )
            return 2

        command = args.command_template.format_map(SafeFormat(values))
        completed = run_command(command, args.timeout, args.shell, args.debug)
        payload = parse_json_text(completed.stdout)
        if payload is None:
            payload = read_latest_json(result_dir)
        if payload is None:
            print("Wrapped scraper did not produce parseable JSON on stdout or in result-dir.", file=sys.stderr)
            if completed.stderr.strip():
                print(shorten(completed.stderr), file=sys.stderr)
            return 3

        write_json(normalize_output(payload, page_count=values["pages"]))
        return 0


def worker_values(page_size: int) -> dict[str, Any]:
    """Build command-template variables from backend environment variables."""
    target_limit = positive_int(os.getenv("BOSS_COLLECTOR_TARGET_LIMIT"), 300)
    safe_page_size = max(page_size, 1)
    return {
        "keyword": os.getenv("BOSS_COLLECTOR_KEYWORD", ""),
        "city_scope": os.getenv("BOSS_COLLECTOR_CITY_SCOPE", ""),
        "city": os.getenv("BOSS_COLLECTOR_CITY_NAME", "") or "全国",
        "experience": os.getenv("BOSS_COLLECTOR_EXPERIENCE", ""),
        "salary_range": os.getenv("BOSS_COLLECTOR_SALARY_RANGE", ""),
        "target_limit": target_limit,
        "pages": max(1, math.ceil(target_limit / safe_page_size)),
        "task_id": os.getenv("BOSS_COLLECTOR_TASK_ID", ""),
        "task_run_id": os.getenv("BOSS_COLLECTOR_TASK_RUN_ID", ""),
    }


def run_command(command: str, timeout: int, use_shell: bool, debug: bool) -> subprocess.CompletedProcess[str]:
    """Execute the wrapped scraper command."""
    if debug:
        print(f"Running scraper command: {command}", file=sys.stderr)
    command_value: str | list[str]
    if use_shell:
        command_value = command
    else:
        command_value = shlex.split(command, posix=os.name != "nt")
    return subprocess.run(
        command_value,
        shell=use_shell,
        check=False,
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        timeout=timeout,
    )


def normalize_output(payload: Any, page_count: int) -> dict[str, Any]:
    """Normalize scraper JSON into the backend worker output contract."""
    jobs = find_jobs(payload)
    normalized_jobs = [normalize_job(job) for job in jobs if isinstance(job, dict)]
    normalized_jobs = [job for job in normalized_jobs if job.get("title") and job.get("companyName") and job.get("detailUrl")]
    return {"pageCount": page_count, "jobs": normalized_jobs}


def find_jobs(payload: Any) -> list[Any]:
    """Find a list of job dictionaries in common scraper JSON shapes."""
    if isinstance(payload, list):
        return payload
    if not isinstance(payload, dict):
        return []
    for field_name in JOB_LIST_FIELDS:
        candidate = payload.get(field_name)
        if isinstance(candidate, list):
            return candidate
        if isinstance(candidate, dict):
            nested = find_jobs(candidate)
            if nested:
                return nested
    for value in payload.values():
        if isinstance(value, (dict, list)):
            nested = find_jobs(value)
            if nested:
                return nested
    return []


def normalize_job(item: dict[str, Any]) -> dict[str, Any]:
    """Map common BOSS scraper fields to the Java adapter aliases."""
    detail_url = absolute_boss_url(text(item, URL_FIELDS))
    description = text(item, DESCRIPTION_FIELDS)
    skills = text(item, ("skills", "skillList", "skill_list", "技能", "标签"))
    if skills and skills not in description:
        description = f"{description}\nSkills: {skills}".strip()
    return {
        "platformJobId": text(item, ID_FIELDS),
        "title": text(item, TITLE_FIELDS),
        "companyName": text(item, COMPANY_FIELDS),
        "detailUrl": detail_url,
        "city": text(item, CITY_FIELDS),
        "salaryText": text(item, SALARY_FIELDS),
        "experienceRequirement": text(item, EXPERIENCE_FIELDS),
        "educationRequirement": text(item, EDUCATION_FIELDS),
        "rawDescription": description,
        "publishTime": text(item, PUBLISH_TIME_FIELDS),
        "source": "boss-worker",
    }


def text(item: dict[str, Any], field_names: tuple[str, ...]) -> str:
    """Return the first non-empty string value for a set of possible field names."""
    for field_name in field_names:
        if field_name not in item:
            continue
        value = item[field_name]
        if value is None:
            continue
        if isinstance(value, list):
            value = ", ".join(str(part) for part in value if part is not None)
        elif isinstance(value, dict):
            value = json.dumps(value, ensure_ascii=False, separators=(",", ":"))
        value_text = str(value).strip()
        if value_text:
            return value_text
    return ""


def absolute_boss_url(value: str) -> str:
    """Convert relative BOSS links to absolute links."""
    if not value:
        return ""
    if value.startswith("http://") or value.startswith("https://"):
        return value
    if value.startswith("//"):
        return "https:" + value
    if value.startswith("/"):
        return "https://www.zhipin.com" + value
    return value


def parse_json_text(value: str) -> Any | None:
    """Parse full stdout or the last JSON-looking line from stdout."""
    stripped = value.strip()
    if not stripped:
        return None
    try:
        return json.loads(stripped)
    except json.JSONDecodeError:
        pass
    for line in reversed(stripped.splitlines()):
        candidate = line.strip()
        if candidate.startswith("{") or candidate.startswith("["):
            try:
                return json.loads(candidate)
            except json.JSONDecodeError:
                continue
    return None


def read_json_file(path: Path) -> Any:
    """Read JSON from a local file."""
    with path.open("r", encoding="utf-8") as file:
        return json.load(file)


def read_latest_json(directory: Path) -> Any | None:
    """Read the newest JSON file from a result directory."""
    if not directory.exists() or not directory.is_dir():
        return None
    candidates = sorted(directory.glob("*.json"), key=lambda path: path.stat().st_mtime, reverse=True)
    for candidate in candidates:
        try:
            return read_json_file(candidate)
        except (OSError, json.JSONDecodeError):
            continue
    return None


def write_json(payload: dict[str, Any]) -> None:
    """Write the final backend worker JSON contract to stdout."""
    print(json.dumps(payload, ensure_ascii=False, separators=(",", ":")))


def positive_int(value: str | None, fallback: int) -> int:
    """Parse a positive integer with a fallback."""
    try:
        parsed = int(value or "")
    except ValueError:
        return fallback
    return parsed if parsed > 0 else fallback


def shorten(value: str, limit: int = 1000) -> str:
    """Keep stderr diagnostics bounded for the Java adapter."""
    normalized = " ".join(value.split())
    return normalized if len(normalized) <= limit else normalized[:limit]


def sample_payload() -> dict[str, Any]:
    """Return one sample payload for local contract testing."""
    return {
        "jobs": [
            {
                "job_title": "Java Backend Engineer",
                "company": "Example Tech",
                "url": "https://www.zhipin.com/job_detail/example.html",
                "salary": "20-30K",
                "area": "Shanghai",
                "experience": "3-5 years",
                "education": "Bachelor",
                "description": "Java, Spring Boot, MySQL, Redis",
            }
        ]
    }


class SafeFormat(dict[str, Any]):
    """Format-map fallback that leaves unknown placeholders visible."""

    def __missing__(self, key: str) -> str:
        """Return an empty string for unknown placeholders."""
        return ""


if __name__ == "__main__":
    raise SystemExit(main())
