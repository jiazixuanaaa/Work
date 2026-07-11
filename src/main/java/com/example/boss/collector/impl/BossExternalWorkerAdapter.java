package com.example.boss.collector.impl;

import com.example.boss.collector.SalaryParser;
import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectedJobItem;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import com.example.boss.enums.FailureType;
import com.example.boss.enums.TaskStatus;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Optional adapter that lets the BOSS collector delegate data fetching to a local external worker.
 *
 * <p>The external process must write JSON to stdout. The backend still owns task status, data
 * normalization, persistence, skill extraction, and statistics. This keeps third-party scraper code
 * out of the Java package while allowing a Python CDP worker such as boss-zhipin-scraper to be used
 * behind the unified collector boundary.</p>
 */
@Component
public class BossExternalWorkerAdapter {

    private static final int DEFAULT_TIMEOUT_MS = 120000;

    private static final int MIN_TIMEOUT_MS = 1000;

    private static final int MAX_TIMEOUT_MS = 600000;

    private final CollectorProperties collectorProperties;

    private final ObjectMapper objectMapper;

    /**
     * Creates the adapter.
     *
     * @param collectorProperties runtime collector properties
     * @param objectMapper JSON mapper
     */
    public BossExternalWorkerAdapter(CollectorProperties collectorProperties, ObjectMapper objectMapper) {
        this.collectorProperties = collectorProperties;
        this.objectMapper = objectMapper;
    }

    /**
     * Returns whether the BOSS external worker is enabled.
     *
     * @return true when enabled
     */
    public boolean enabled() {
        return Boolean.TRUE.equals(collectorProperties.getBossExternalEnabled());
    }

    /**
     * Executes the configured worker and converts its stdout JSON into a standard collection result.
     *
     * @param context collection context
     * @return standard collection result
     */
    public CollectionResult collect(CollectionContext context) {
        if (!Boolean.TRUE.equals(collectorProperties.getRealEnabled())) {
            return CollectionResult.waitingManual(
                    FailureType.LOGIN_REQUIRED,
                    "BOSS 外部采集 worker 已启用，但真实平台采集开关未开启",
                    "在系统设置中开启真实平台采集后再执行 BOSS 外部采集");
        }
        if (!StringUtils.hasText(collectorProperties.getBossExternalCommand())) {
            return CollectionResult.failed(FailureType.UNKNOWN, "BOSS 外部采集 worker 命令未配置");
        }

        List<String> command = splitCommand(collectorProperties.getBossExternalCommand());
        if (command.isEmpty()) {
            return CollectionResult.failed(FailureType.UNKNOWN, "BOSS 外部采集 worker 命令为空");
        }

        try {
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            applyEnvironment(processBuilder.environment(), context);
            Process process = processBuilder.start();
            CompletableFuture<String> stdout = readAsync(process.getInputStream());
            CompletableFuture<String> stderr = readAsync(process.getErrorStream());
            boolean finished = process.waitFor(timeoutMs(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                return CollectionResult.failed(FailureType.NETWORK_ERROR, "BOSS 外部采集 worker 执行超时");
            }

            String stdoutContent = stdout.join();
            String stderrContent = stderr.join();
            if (process.exitValue() != 0) {
                return CollectionResult.failed(
                        FailureType.UNKNOWN,
                        "BOSS 外部采集 worker 执行失败，退出码 "
                                + process.exitValue() + ": " + shorten(stderrContent + "\n" + stdoutContent));
            }
            return parseOutput(stdoutContent, context);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return CollectionResult.failed(FailureType.UNKNOWN, "BOSS 外部采集 worker 执行被中断");
        } catch (IOException | RuntimeException exception) {
            return CollectionResult.failed(FailureType.UNKNOWN, "BOSS 外部采集 worker 执行失败: " + exception.getMessage());
        }
    }

    /**
     * Parses worker stdout JSON into a standard collection result.
     *
     * @param output stdout JSON
     * @param context collection context
     * @return parsed collection result
     */
    CollectionResult parseOutput(String output, CollectionContext context) {
        if (!StringUtils.hasText(output)) {
            return CollectionResult.failed(FailureType.PAGE_STRUCTURE_CHANGED, "BOSS 外部采集 worker 未输出 JSON");
        }
        try {
            JsonNode root = parseJson(output);
            JsonNode jobsNode = jobsNode(root);
            if (jobsNode == null || !jobsNode.isArray()) {
                return CollectionResult.failed(FailureType.PAGE_STRUCTURE_CHANGED, "BOSS 外部采集 worker 输出中缺少 jobs 数组");
            }
            List<CollectedJobItem> items = new ArrayList<>();
            for (JsonNode jobNode : jobsNode) {
                CollectedJobItem item = toCollectedJobItem(jobNode, context);
                if (item != null) {
                    items.add(item);
                }
            }
            if (items.isEmpty()) {
                return CollectionResult.failed(FailureType.PAGE_STRUCTURE_CHANGED, "BOSS 外部采集 worker 未返回有效岗位");
            }
            return CollectionResult.success(pageCount(root), items.size(), items);
        } catch (RuntimeException exception) {
            return CollectionResult.failed(FailureType.PAGE_STRUCTURE_CHANGED, "BOSS 外部采集 worker JSON 解析失败: " + exception.getMessage());
        }
    }

    private void applyEnvironment(Map<String, String> environment, CollectionContext context) {
        environment.put("BOSS_COLLECTOR_OUTPUT_FORMAT", "json");
        environment.put("PYTHONIOENCODING", "utf-8");
        environment.put("BOSS_COLLECTOR_KEYWORD", nullToEmpty(context.getKeyword()));
        environment.put("BOSS_COLLECTOR_CITY_SCOPE", nullToEmpty(context.getCityScope()));
        environment.put("BOSS_COLLECTOR_CITY_NAME", nullToEmpty(context.getCityName()));
        environment.put("BOSS_COLLECTOR_EXPERIENCE", nullToEmpty(context.getExperience()));
        environment.put("BOSS_COLLECTOR_SALARY_RANGE", nullToEmpty(context.getSalaryRange()));
        environment.put("BOSS_COLLECTOR_TARGET_LIMIT", Integer.toString(targetLimit(context)));
        environment.put("BOSS_COLLECTOR_TASK_ID", context.getTaskId() == null ? "" : context.getTaskId().toString());
        environment.put("BOSS_COLLECTOR_TASK_RUN_ID", context.getTaskRunId() == null ? "" : context.getTaskRunId().toString());
    }

    private CompletableFuture<String> readAsync(InputStream inputStream) {
        return CompletableFuture.supplyAsync(() -> readAll(inputStream));
    }

    private String readAll(InputStream inputStream) {
        try (inputStream) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("读取 BOSS 外部采集 worker 输出失败", exception);
        }
    }

    private JsonNode parseJson(String output) {
        String trimmed = output.trim();
        try {
            return objectMapper.readTree(trimmed);
        } catch (RuntimeException exception) {
            String[] lines = trimmed.split("\\R");
            for (int index = lines.length - 1; index >= 0; index--) {
                String line = lines[index].trim();
                if (line.startsWith("{") || line.startsWith("[")) {
                    return objectMapper.readTree(line);
                }
            }
            throw exception;
        }
    }

    private JsonNode jobsNode(JsonNode root) {
        if (root.isArray()) {
            return root;
        }
        for (String fieldName : List.of("jobs", "items", "data", "results", "jobList", "job_list")) {
            JsonNode candidate = root.get(fieldName);
            if (candidate != null && candidate.isArray()) {
                return candidate;
            }
        }
        return null;
    }

    private CollectedJobItem toCollectedJobItem(JsonNode node, CollectionContext context) {
        String title = text(node, "title", "jobTitle", "job_title", "positionName", "position");
        String companyName = text(node, "companyName", "company", "company_name", "brandName", "brand_name");
        String detailUrl = text(node, "detailUrl", "detail_url", "jobUrl", "job_url", "url", "link", "href");
        String platformJobId = text(node, "platformJobId", "platform_job_id", "jobId", "job_id", "encryptJobId", "securityId", "lid");
        if (!StringUtils.hasText(platformJobId) && StringUtils.hasText(detailUrl)) {
            platformJobId = detailUrl.length() <= 128 ? detailUrl : hash(detailUrl).substring(0, 32);
        }
        if (!StringUtils.hasText(detailUrl) && StringUtils.hasText(platformJobId)) {
            detailUrl = "https://www.zhipin.com/job_detail/" + encode(platformJobId) + ".html";
        }
        if (!StringUtils.hasText(title) || !StringUtils.hasText(companyName) || !StringUtils.hasText(detailUrl)) {
            return null;
        }

        String salaryText = text(node, "salaryText", "salary_text", "salary");
        String city = text(node, "city", "area", "jobArea", "job_area", "location");
        String experience = text(node, "experienceRequirement", "experience_requirement", "experience", "jobExperience", "exp");
        String education = text(node, "educationRequirement", "education_requirement", "education", "degree");
        String rawDescription = text(node, "rawDescription", "raw_description", "description", "jobDescription", "requirement", "text");
        String rawJson = node.toString();
        return CollectedJobItem.builder()
                .platformJobId(StringUtils.hasText(platformJobId) ? platformJobId.trim() : hash(rawJson).substring(0, 32))
                .title(title.trim())
                .companyName(companyName.trim())
                .city(nullToEmpty(city).trim())
                .salaryText(nullToEmpty(salaryText).trim())
                .salaryMin(SalaryParser.parseMonthlyMin(salaryText))
                .salaryMax(SalaryParser.parseMonthlyMax(salaryText))
                .experienceRequirement(nullToEmpty(experience).trim())
                .educationRequirement(nullToEmpty(education).trim())
                .detailUrl(detailUrl.trim())
                .publishTime(parsePublishTime(text(node, "publishTime", "publish_time", "updatedAt", "updated_at")))
                .rawDescription(StringUtils.hasText(rawDescription) ? rawDescription.trim() : title.trim())
                .rawJson(rawJson)
                .contentHash(hash(String.join("\n", title, companyName, salaryText, city, detailUrl, rawDescription,
                        nullToEmpty(context.getKeyword()))))
                .build();
    }

    private String text(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.get(fieldName);
            if (value != null && !value.isNull()) {
                String text = value.isTextual() ? value.asText() : value.toString();
                if (StringUtils.hasText(text)) {
                    return text.trim();
                }
            }
        }
        return "";
    }

    private LocalDateTime parsePublishTime(String value) {
        if (!StringUtils.hasText(value)) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(value.trim());
        } catch (DateTimeParseException exception) {
            return LocalDateTime.now();
        }
    }

    private int pageCount(JsonNode root) {
        if (!root.isObject()) {
            return 1;
        }
        for (String fieldName : List.of("pageCount", "page_count", "pages")) {
            JsonNode value = root.get(fieldName);
            if (value != null && value.canConvertToInt() && value.asInt() > 0) {
                return value.asInt();
            }
        }
        return 1;
    }

    private int targetLimit(CollectionContext context) {
        Integer targetLimit = context.getTargetLimit();
        return targetLimit == null || targetLimit < 1 ? 300 : targetLimit;
    }

    private int timeoutMs() {
        Integer timeoutMs = collectorProperties.getBossExternalTimeoutMs();
        if (timeoutMs == null) {
            return DEFAULT_TIMEOUT_MS;
        }
        return Math.min(Math.max(timeoutMs, MIN_TIMEOUT_MS), MAX_TIMEOUT_MS);
    }

    private List<String> splitCommand(String command) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        for (int index = 0; index < command.length(); index++) {
            char value = command.charAt(index);
            if (value == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
            } else if (value == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
            } else if (Character.isWhitespace(value) && !inSingleQuote && !inDoubleQuote) {
                if (!current.isEmpty()) {
                    parts.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(value);
            }
        }
        if (!current.isEmpty()) {
            parts.add(current.toString());
        }
        return parts;
    }

    private String shorten(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String normalized = value.trim().replaceAll("\\s+", " ");
        return normalized.length() <= 500 ? normalized : normalized.substring(0, 500);
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String hash(String raw) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(messageDigest.digest(nullToEmpty(raw).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to hash external collected job content", exception);
        }
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
