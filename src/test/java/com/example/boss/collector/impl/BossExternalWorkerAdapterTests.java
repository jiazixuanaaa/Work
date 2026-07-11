package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import com.example.boss.enums.FailureType;
import com.example.boss.enums.TaskStatus;
import java.io.File;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the optional BOSS external worker adapter.
 */
class BossExternalWorkerAdapterTests {

    private final CollectorProperties collectorProperties = new CollectorProperties();

    private final BossExternalWorkerAdapter adapter = new BossExternalWorkerAdapter(
            collectorProperties,
            new ObjectMapper());

    /**
     * Verifies the adapter accepts common field aliases from an external Python scraper.
     */
    @Test
    void parseOutputMapsCommonWorkerAliases() {
        String output = """
                {
                  "page_count": 2,
                  "jobs": [
                    {
                      "job_id": "boss-1",
                      "job_title": "Java后端开发",
                      "company": "示例科技",
                      "area": "上海",
                      "salary": "20-30K",
                      "experience": "3-5年",
                      "education": "本科",
                      "url": "https://www.zhipin.com/job_detail/boss-1.html",
                      "description": "熟悉 Java、Spring Boot、MySQL"
                    }
                  ]
                }
                """;

        CollectionResult result = adapter.parseOutput(output, context());

        assertThat(result.getStatus()).isEqualTo(TaskStatus.SUCCESS);
        assertThat(result.getPageCount()).isEqualTo(2);
        assertThat(result.getFetchedCount()).isEqualTo(1);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getTitle()).isEqualTo("Java后端开发");
        assertThat(result.getItems().get(0).getCompanyName()).isEqualTo("示例科技");
        assertThat(result.getItems().get(0).getSalaryMin()).isNotNull();
        assertThat(result.getItems().get(0).getRawJson()).contains("boss-1");
    }

    /**
     * Verifies invalid worker output fails before it can enter persistence.
     */
    @Test
    void parseOutputFailsWhenNoValidJobExists() {
        CollectionResult result = adapter.parseOutput("{\"jobs\":[{\"title\":\"缺公司\"}]}", context());

        assertThat(result.getStatus()).isEqualTo(TaskStatus.FAILED);
        assertThat(result.getFailureType()).isEqualTo(FailureType.PAGE_STRUCTURE_CHANGED);
        assertThat(result.getItems()).isEmpty();
    }

    /**
     * Verifies optional context fields do not break worker output normalization.
     */
    @Test
    void parseOutputAllowsMissingKeywordContext() {
        String output = """
                [
                  {
                    "title": "Java开发工程师",
                    "companyName": "示例公司",
                    "detailUrl": "https://www.zhipin.com/job_detail/boss-2.html"
                  }
                ]
                """;
        CollectionContext context = context();
        context.setKeyword(null);

        CollectionResult result = adapter.parseOutput(output, context);

        assertThat(result.getStatus()).isEqualTo(TaskStatus.SUCCESS);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getContentHash()).isNotBlank();
    }

    /**
     * Verifies the adapter can execute a configured worker process and parse its stdout JSON.
     */
    @Test
    void collectExecutesWorkerCommandAndPassesEnvironment() {
        collectorProperties.setRealEnabled(true);
        collectorProperties.setBossExternalEnabled(true);
        collectorProperties.setBossExternalTimeoutMs(30000);
        collectorProperties.setBossExternalCommand(workerStubCommand());
        CollectionContext context = context();
        context.setCityName("Shanghai");

        CollectionResult result = adapter.collect(context);

        assertThat(result.getStatus()).isEqualTo(TaskStatus.SUCCESS);
        assertThat(result.getFetchedCount()).isEqualTo(1);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getTitle()).isEqualTo("Java Worker");
        assertThat(result.getItems().get(0).getCompanyName()).isEqualTo("External Worker Co");
        assertThat(result.getItems().get(0).getRawDescription()).contains("CITY", "Shanghai", "50");
    }

    /**
     * Verifies enabling the adapter without a command produces a clear configuration failure.
     */
    @Test
    void collectFailsWhenCommandMissing() {
        collectorProperties.setRealEnabled(true);
        collectorProperties.setBossExternalEnabled(true);

        CollectionResult result = adapter.collect(context());

        assertThat(result.getStatus()).isEqualTo(TaskStatus.FAILED);
        assertThat(result.getFailureMessage()).contains("命令未配置");
    }

    private CollectionContext context() {
        return CollectionContext.builder()
                .taskId(1L)
                .taskRunId(2L)
                .platformCode("boss")
                .directionCode("java_backend")
                .keyword("Java")
                .cityScope("CITY")
                .cityName("上海")
                .targetLimit(50)
                .build();
    }

    private String workerStubCommand() {
        return quote(javaExecutable())
                + " -cp "
                + quote(System.getProperty("java.class.path"))
                + " "
                + WorkerStub.class.getName();
    }

    private String javaExecutable() {
        String executableName = System.getProperty("os.name", "").toLowerCase().contains("win")
                ? "java.exe"
                : "java";
        return System.getProperty("java.home")
                + File.separator
                + "bin"
                + File.separator
                + executableName;
    }

    private String quote(String value) {
        return "\"" + value + "\"";
    }

    /**
     * Minimal external process used to verify command execution and environment propagation.
     */
    public static class WorkerStub {

        /**
         * Writes one valid worker JSON result to stdout.
         *
         * @param args ignored command arguments
         */
        public static void main(String[] args) {
            String description = String.join(
                    " ",
                    env("BOSS_COLLECTOR_CITY_SCOPE"),
                    env("BOSS_COLLECTOR_CITY_NAME"),
                    env("BOSS_COLLECTOR_TARGET_LIMIT"));
            System.out.println("""
                    {"pageCount":1,"jobs":[{"title":"%s Worker","companyName":"External Worker Co","detailUrl":"https://www.zhipin.com/job_detail/external-worker.html","description":"%s"}]}
                    """.formatted(json(env("BOSS_COLLECTOR_KEYWORD")), json(description)));
        }

        private static String env(String name) {
            return System.getenv(name) == null ? "" : System.getenv(name);
        }

        private static String json(String value) {
            return value
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\r", "\\r")
                    .replace("\n", "\\n");
        }
    }
}
