# BOSS External Worker Adapter

This directory contains a thin local wrapper for the backend BOSS external
collector contract. It does not vendor or copy any third-party scraper code.

The backend runs the configured command, injects `BOSS_COLLECTOR_*`
environment variables, and expects stdout JSON. This wrapper can adapt a local
tool such as `eatmoreduck/boss-zhipin-scraper` to that contract.

## Backend Command

Use a command like this in `/settings/system`:

```powershell
python tools\boss-worker\boss_worker.py --command-template "python G:\tools\boss-zhipin-scraper\scripts\boss_cdp_raw.py --keyword {keyword} --city {city} --pages {pages} --format json"
```

If the wrapped scraper writes JSON files instead of stdout, pass a result
directory placeholder supported by your local command, then let this wrapper
read the latest JSON file:

```powershell
python tools\boss-worker\boss_worker.py --command-template "python G:\tools\boss-zhipin-scraper\scripts\boss_cdp_raw.py --keyword {keyword} --city {city} --pages {pages} --format json --output-dir {result_dir}"
```

The exact third-party command flags must match the installed scraper version.
If its CLI changes, update only the command template; the Java backend contract
stays unchanged.

## Local Self Test

Run this without network access or a browser session:

```powershell
python tools\boss-worker\boss_worker.py --self-test
```

Expected stdout shape:

```json
{"pageCount":1,"jobs":[{"title":"Java Backend Engineer","companyName":"Example Tech","detailUrl":"https://www.zhipin.com/job_detail/example.html"}]}
```

## Environment Variables From Backend

The Java adapter sets these before running the command:

- `BOSS_COLLECTOR_KEYWORD`
- `BOSS_COLLECTOR_CITY_SCOPE`
- `BOSS_COLLECTOR_CITY_NAME`
- `BOSS_COLLECTOR_EXPERIENCE`
- `BOSS_COLLECTOR_SALARY_RANGE`
- `BOSS_COLLECTOR_TARGET_LIMIT`
- `BOSS_COLLECTOR_TASK_ID`
- `BOSS_COLLECTOR_TASK_RUN_ID`
- `BOSS_COLLECTOR_OUTPUT_FORMAT=json`

Command templates can use placeholders such as `{keyword}`, `{city}`,
`{pages}`, `{target_limit}`, `{experience}`, `{salary_range}`, and
`{result_dir}`.

## Output Contract

The wrapper prints one JSON object to stdout:

```json
{
  "pageCount": 1,
  "jobs": [
    {
      "title": "Java Backend Engineer",
      "companyName": "Example Tech",
      "detailUrl": "https://www.zhipin.com/job_detail/example.html",
      "salaryText": "20-30K",
      "city": "Shanghai",
      "experienceRequirement": "3-5 years",
      "educationRequirement": "Bachelor",
      "rawDescription": "Java, Spring Boot, MySQL"
    }
  ]
}
```

Each job must include title, company, and detail URL after normalization.
Invalid rows are dropped before stdout is emitted.

## Safety Boundary

- Do not put platform account passwords in this project or in settings.
- The scraper must reuse a local browser session that the user logged into.
- Stop on login, captcha, or risk-control challenges.
- This worker only improves BOSS collection. Other platforms still need their
  own collectors.
- If third-party code is vendored later, keep its license file and attribution.
