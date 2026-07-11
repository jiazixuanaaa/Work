package com.example.boss;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.collector.JobPlatformCollector;
import com.example.boss.domain.CollectedJobItem;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import com.example.boss.client.LlmClient;
import com.example.boss.dto.CollectionTaskDetailResponse;
import com.example.boss.domain.ExtractedSkill;
import com.example.boss.domain.LlmSkillExtractionInput;
import com.example.boss.domain.LlmCallConfiguration;
import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.entity.SkillCatalogEntity;
import com.example.boss.entity.SkillExtractionTaskEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.enums.SkillExtractionTaskStatus;
import com.example.boss.mapper.DailySkillStatMapper;
import com.example.boss.mapper.JobPlatformMapper;
import com.example.boss.mapper.JobPostingMapper;
import com.example.boss.mapper.JobPostingSnapshotMapper;
import com.example.boss.mapper.JobSkillMapper;
import com.example.boss.mapper.PersonalSkillProfileMapper;
import com.example.boss.mapper.SkillCatalogMapper;
import com.example.boss.scheduler.CollectionScheduler;
import com.example.boss.scheduler.SkillExtractionScheduler;
import com.example.boss.scheduler.SkillStatisticScheduler;
import com.example.boss.service.SkillExtractionService;
import com.example.boss.service.SkillStatisticService;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Smoke tests for application bootstrapping and the first backend API group.
 */
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class BossApplicationTests {

    private final Integer port;

    private final DailySkillStatMapper dailySkillStatMapper;

    private final JobPlatformMapper jobPlatformMapper;

    private final PersonalSkillProfileMapper personalSkillProfileMapper;

    private final SkillCatalogMapper skillCatalogMapper;

    private final JobPostingMapper jobPostingMapper;

    private final JobPostingSnapshotMapper jobPostingSnapshotMapper;

    private final JobSkillMapper jobSkillMapper;

    private final SkillStatisticService skillStatisticService;

    private final SkillExtractionService skillExtractionService;

    private final CollectionScheduler collectionScheduler;

    private final SkillExtractionScheduler skillExtractionScheduler;

    private final SkillStatisticScheduler skillStatisticScheduler;

    /**
     * Creates the application smoke test.
     *
     * @param port random HTTP port
     * @param dailySkillStatMapper daily skill statistic mapper
     * @param jobPlatformMapper job platform mapper
     * @param personalSkillProfileMapper personal skill mapper
     * @param skillCatalogMapper skill catalog mapper
     * @param jobPostingMapper job posting mapper
     * @param jobPostingSnapshotMapper job snapshot mapper
     * @param jobSkillMapper job skill mapper
     * @param skillStatisticService skill statistic service
     * @param skillExtractionService skill extraction service
     * @param collectionScheduler collection scheduler
     * @param skillExtractionScheduler skill extraction scheduler
     * @param skillStatisticScheduler skill statistic scheduler
     */
    BossApplicationTests(@LocalServerPort Integer port,
                         DailySkillStatMapper dailySkillStatMapper,
                         JobPlatformMapper jobPlatformMapper,
                         PersonalSkillProfileMapper personalSkillProfileMapper,
                         SkillCatalogMapper skillCatalogMapper,
                         JobPostingMapper jobPostingMapper,
                         JobPostingSnapshotMapper jobPostingSnapshotMapper,
                         JobSkillMapper jobSkillMapper,
                         SkillStatisticService skillStatisticService,
                         SkillExtractionService skillExtractionService,
                         CollectionScheduler collectionScheduler,
                         SkillExtractionScheduler skillExtractionScheduler,
                         SkillStatisticScheduler skillStatisticScheduler) {
        this.port = port;
        this.dailySkillStatMapper = dailySkillStatMapper;
        this.jobPlatformMapper = jobPlatformMapper;
        this.personalSkillProfileMapper = personalSkillProfileMapper;
        this.skillCatalogMapper = skillCatalogMapper;
        this.jobPostingMapper = jobPostingMapper;
        this.jobPostingSnapshotMapper = jobPostingSnapshotMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.skillStatisticService = skillStatisticService;
        this.skillExtractionService = skillExtractionService;
        this.collectionScheduler = collectionScheduler;
        this.skillExtractionScheduler = skillExtractionScheduler;
        this.skillStatisticScheduler = skillStatisticScheduler;
    }

    /**
     * Test-only LLM client configuration that avoids external network calls.
     */
    @TestConfiguration
    static class TestLlmClientConfiguration {

        /**
         * Provides a deterministic LLM client for integration tests.
         *
         * @return fake LLM client
         */
        @Bean
        @Primary
        LlmClient testLlmClient() {
            return new LlmClient() {
                @Override
                public SkillExtractionResult extractSkills(LlmSkillExtractionInput input) {
                    return SkillExtractionResult.builder()
                            .summary("test summary")
                            .skills(List.of(ExtractedSkill.builder()
                                    .name("Spring Boot")
                                    .category(SkillCategory.backend)
                                    .confidence(BigDecimal.valueOf(0.95))
                                    .evidence("熟悉 Spring Boot 开发")
                                    .build()))
                            .build();
                }

                @Override
                public SkillExtractionResult extractSkills(LlmSkillExtractionInput input,
                                                            LlmCallConfiguration configuration) {
                    return extractSkills(input);
                }

                @Override
                public String provider() {
                    return "test-llm";
                }

                @Override
                public String model() {
                    return "test-model";
                }
            };
        }

        /**
         * Provides a deterministic collector for persistence integration tests.
         *
         * @return test platform collector
         */
        @Bean
        JobPlatformCollector testJobPlatformCollector() {
            return new JobPlatformCollector() {
                @Override
                public String platformCode() {
                    return "testcollector";
                }

                @Override
                public CollectionResult collect(CollectionContext context) {
                    CollectedJobItem item = CollectedJobItem.builder()
                            .platformJobId("collector-test-" + context.getTaskRunId())
                            .title("Collected " + context.getKeyword() + " Engineer")
                            .companyName("Collector Test Company")
                            .city("杭州")
                            .salaryText("25-35K")
                            .salaryMin(BigDecimal.valueOf(25000))
                            .salaryMax(BigDecimal.valueOf(35000))
                            .experienceRequirement("3-5年")
                            .educationRequirement("本科")
                            .detailUrl("https://example.com/collector-test/" + context.getTaskRunId())
                            .publishTime(LocalDateTime.of(2026, 7, 8, 9, 0))
                            .rawDescription("测试采集岗位要求熟悉 Spring Boot、MySQL 和接口开发。")
                            .rawJson("{\"source\":\"testcollector\",\"keyword\":\"" + context.getKeyword() + "\"}")
                            .contentHash("")
                            .build();
                    return CollectionResult.success(1, 1, List.of(item));
                }
            };
        }
    }

    /**
     * Verifies that the application context starts and exposes seeded platform data.
     */
    @Test
    void platformEndpointReturnsSeededPlatforms() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/platforms"))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"code\":\"boss\"")
                .contains("\"name\":\"BOSS直聘\"");
    }

    /**
     * Verifies collection task create, resume, cancel, and page endpoints.
     */
    @Test
    void collectionTaskEndpointsManageWaitingTaskLifecycle() throws Exception {
        HttpResponse<String> createResponse = sendPost("/api/collection/tasks",
                "{\"directionIds\":[],\"platformIds\":[],\"targetLimit\":50}");
        assertThat(createResponse.statusCode()).isEqualTo(200);

        Long taskId = extractLong(createResponse.body(), "id");
        String taskNo = extractString(createResponse.body(), "taskNo");
        assertThat(createResponse.body())
                .contains("\"status\":\"WAITING_MANUAL\"")
                .contains("\"runs\"")
                .contains("登录态")
                .contains("不会绕过平台风控");

        HttpResponse<String> resumeResponse = sendPost("/api/collection/tasks/" + taskId + "/resume", "");
        assertThat(resumeResponse.statusCode()).isEqualTo(200);
        assertThat(resumeResponse.body()).contains("\"status\":\"WAITING_MANUAL\"");

        HttpResponse<String> cancelResponse = sendPost("/api/collection/tasks/" + taskId + "/cancel", "");
        assertThat(cancelResponse.statusCode()).isEqualTo(200);
        assertThat(cancelResponse.body()).contains("\"status\":\"CANCELED\"");

        HttpResponse<String> pageResponse = sendGet("/api/collection/tasks?pageNo=1&pageSize=10&status=CANCELED");
        assertThat(pageResponse.statusCode()).isEqualTo(200);
        assertThat(pageResponse.body())
                .contains("\"records\"")
                .contains(taskNo)
                .contains("\"status\":\"CANCELED\"");
    }

    /**
     * Verifies the daily collection scheduler creates a scheduled task visible to the API.
     */
    @Test
    void collectionSchedulerCreatesScheduledCollectionTask() throws Exception {
        CollectionTaskDetailResponse scheduledTask = collectionScheduler.runDailyCollection();
        assertThat(scheduledTask.getTaskNo()).isNotBlank();
        assertThat(scheduledTask.getTriggerType().name()).isEqualTo("SCHEDULED");
        assertThat(scheduledTask.getStatus().name()).isEqualTo("WAITING_MANUAL");
        assertThat(scheduledTask.getTotalFetched()).isZero();
        assertThat(scheduledTask.getTotalSaved()).isZero();

        HttpResponse<String> pageResponse = sendGet("/api/collection/tasks?pageNo=1&pageSize=10&status=WAITING_MANUAL");
        assertThat(pageResponse.statusCode()).isEqualTo(200);
        assertThat(pageResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains(scheduledTask.getTaskNo())
                .contains("\"triggerType\":\"SCHEDULED\"")
                .contains("\"status\":\"WAITING_MANUAL\"");
    }

    /**
     * Verifies successful collector results are persisted and exposed through job query endpoints.
     */
    @Test
    @Sql(statements = {
            "DELETE FROM skill_extraction_task WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'collector-test-%'))",
            "DELETE FROM job_skill WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'collector-test-%'))",
            "DELETE FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'collector-test-%')",
            "DELETE FROM job_posting WHERE platform_job_id LIKE 'collector-test-%'",
            "DELETE FROM collection_task WHERE id IN "
                    + "(SELECT task_id FROM collection_task_run WHERE platform_id IN "
                    + "(SELECT id FROM job_platform WHERE code = 'testcollector'))",
            "DELETE FROM collection_task_run WHERE platform_id IN "
                    + "(SELECT id FROM job_platform WHERE code = 'testcollector')",
            "DELETE FROM job_platform WHERE code = 'testcollector'"
    }, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
    @Sql(statements = {
            "DELETE FROM skill_extraction_task WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'collector-test-%'))",
            "DELETE FROM job_skill WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'collector-test-%'))",
            "DELETE FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'collector-test-%')",
            "DELETE FROM job_posting WHERE platform_job_id LIKE 'collector-test-%'",
            "DELETE FROM collection_task WHERE id IN "
                    + "(SELECT task_id FROM collection_task_run WHERE platform_id IN "
                    + "(SELECT id FROM job_platform WHERE code = 'testcollector'))",
            "DELETE FROM collection_task_run WHERE platform_id IN "
                    + "(SELECT id FROM job_platform WHERE code = 'testcollector')",
            "DELETE FROM job_platform WHERE code = 'testcollector'"
    }, executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void collectionTaskPersistsCollectedJobsAndJobEndpointsReadThem() throws Exception {
        Long platformId = seedTestPlatform();
        HttpResponse<String> createResponse = sendPost("/api/collection/tasks",
                "{\"directionIds\":[1],\"platformIds\":[" + platformId + "],\"targetLimit\":5}");
        assertThat(createResponse.statusCode()).isEqualTo(200);
        assertThat(createResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"status\":\"SUCCESS\"")
                .contains("\"totalFetched\":3")
                .contains("\"totalSaved\":3")
                .contains("\"platformName\":\"测试采集平台\"")
                .contains("\"savedCount\":1");

        HttpResponse<String> pageResponse = sendGet("/api/jobs?pageNo=1&pageSize=10&platformId="
                + platformId + "&keyword=Collected");
        assertThat(pageResponse.statusCode()).isEqualTo(200);
        assertThat(pageResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"total\":3")
                .contains("\"title\":\"Collected")
                .contains("\"platformName\":\"测试采集平台\"")
                .contains("\"directionName\":\"Java后端\"");

        Long jobId = extractLong(pageResponse.body(), "id");
        HttpResponse<String> detailResponse = sendGet("/api/jobs/" + jobId);
        assertThat(detailResponse.statusCode()).isEqualTo(200);
        assertThat(detailResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"companyName\":\"Collector Test Company\"")
                .contains("\"rawDescription\":\"测试采集岗位要求熟悉 Spring Boot、MySQL 和接口开发。\"")
                .contains("\"snapshots\"");
    }

    /**
     * Verifies job query endpoints expose real empty-state and not-found responses before collection data exists.
     */
    @Test
    void jobEndpointsReturnEmptyPageAndNotFoundDetail() throws Exception {
        HttpResponse<String> pageResponse = sendGet("/api/jobs?pageNo=1&pageSize=10&keyword=NoSuchJobTitle");
        assertThat(pageResponse.statusCode()).isEqualTo(200);
        assertThat(pageResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"records\":[]")
                .contains("\"total\":0");

        HttpResponse<String> dateFilteredPageResponse = sendGet(
                "/api/jobs?pageNo=1&pageSize=20&startDate=2026-06-09&endDate=2026-07-08");
        assertThat(dateFilteredPageResponse.statusCode()).isEqualTo(200);
        assertThat(dateFilteredPageResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"records\":[]")
                .contains("\"total\":0");

        HttpResponse<String> detailResponse = sendGet("/api/jobs/999999");
        assertThat(detailResponse.statusCode()).isEqualTo(200);
        assertThat(detailResponse.body())
                .contains("\"code\":\"NOT_FOUND\"")
                .contains("岗位不存在");
    }

    /**
     * Verifies skill endpoints expose real empty-state responses before statistics exist.
     */
    @Test
    void skillEndpointsReturnEmptyRankingAndTrendsBeforeStatsExist() throws Exception {
        HttpResponse<String> rankingResponse = sendGet(
                "/api/skills/ranking?directionId=1&startDate=2026-07-01&endDate=2026-07-08");
        assertThat(rankingResponse.statusCode()).isEqualTo(200);
        assertThat(rankingResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":[]");

        HttpResponse<String> trendsResponse = sendGet(
                "/api/skills/trends?directionId=1&skillNames=Spring%20Boot&startDate=2026-07-01&endDate=2026-07-08");
        assertThat(trendsResponse.statusCode()).isEqualTo(200);
        assertThat(trendsResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":[]");
    }

    /**
     * Verifies dashboard endpoints expose stable zero and empty-state responses before market data exists.
     */
    @Test
    void dashboardEndpointsReturnStableEmptyStateBeforeMarketDataExists() throws Exception {
        HttpResponse<String> overviewResponse = sendGet(
                "/api/dashboard/overview?startDate=2026-07-01&endDate=2026-07-08");
        assertThat(overviewResponse.statusCode()).isEqualTo(200);
        assertThat(overviewResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"todayJobCount\":0")
                .contains("\"todaySnapshotCount\":0")
                .contains("\"skillCount\":0")
                .contains("\"highPriorityRecommendationCount\":0")
                .contains("\"latestTaskStatus\"")
                .contains("\"topSkills\":[]");

        HttpResponse<String> platformResponse = sendGet(
                "/api/dashboard/platform-comparison?startDate=2026-07-01&endDate=2026-07-08");
        assertThat(platformResponse.statusCode()).isEqualTo(200);
        assertThat(platformResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":[]");

        HttpResponse<String> directionResponse = sendGet(
                "/api/dashboard/direction-comparison?startDate=2026-07-01&endDate=2026-07-08");
        assertThat(directionResponse.statusCode()).isEqualTo(200);
        assertThat(directionResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":[]");
    }

    /**
     * Verifies backend validation rejects invalid query parameters and request bodies.
     */
    @Test
    void controllerValidationRejectsInvalidRequests() throws Exception {
        assertValidationFailed(sendGet("/api/jobs?pageNo=0&pageSize=10"), "pageNo");
        assertValidationFailed(sendGet("/api/jobs?pageNo=1&pageSize=101"), "pageSize");
        assertValidationFailed(
                sendGet("/api/jobs?startDate=2026-07-10&endDate=2026-07-01"),
                "startDate");
        assertValidationFailed(sendGet("/api/jobs/not-a-number"), "id");
        assertValidationFailed(sendGet("/api/collection/tasks?pageNo=0"), "pageNo");
        assertValidationFailed(
                sendGet("/api/dashboard/overview?startDate=2026-07-10&endDate=2026-07-01"),
                "startDate");
        assertValidationFailed(
                sendGet("/api/skills/ranking?startDate=2026-07-01&endDate=2026-07-08"),
                "directionId");
        assertValidationFailed(
                sendGet("/api/skills/trends?directionId=1&skillNames=&startDate=2026-07-01&endDate=2026-07-08"),
                "skillNames");
        assertValidationFailed(
                sendGet("/api/skills/trends?directionId=1&skillNames=Java&skillNames=Spring&skillNames=MySQL"
                        + "&skillNames=Redis&skillNames=Kafka&skillNames=Docker"
                        + "&startDate=2026-07-01&endDate=2026-07-08"),
                "skillNames");
        assertValidationFailed(sendPost("/api/personal-skills",
                "{\"skillName\":\"Invalid Level\",\"category\":\"backend\",\"currentLevel\":6,"
                        + "\"targetLevel\":5,\"priorityEnabled\":true}"), "currentLevel");
        HttpResponse<String> missingCollectionArrayResponse = sendPost("/api/collection/tasks", "{}");
        assertValidationFailed(missingCollectionArrayResponse, "directionIds");
        assertThat(missingCollectionArrayResponse.body()).contains("platformIds");
        assertValidationFailed(sendPost("/api/collection/tasks", ""), "请求体");
        assertValidationFailed(sendPost("/api/collection/tasks", "{"), "请求体");
    }

    /**
     * Verifies personal skill CRUD endpoints.
     */
    @Test
    void personalSkillEndpointsManageCrudLifecycle() throws Exception {
        HttpResponse<String> listEmptyResponse = sendGet("/api/personal-skills");
        assertThat(listEmptyResponse.statusCode()).isEqualTo(200);
        assertThat(listEmptyResponse.body()).contains("\"code\":\"SUCCESS\"");

        Long springBootCatalogId = catalogSkillId("spring_boot");
        HttpResponse<String> createResponse = sendPost("/api/personal-skills",
                "{\"skillName\":\"Spring Boot\",\"category\":\"backend\",\"currentLevel\":2,"
                        + "\"targetLevel\":4,\"priorityEnabled\":true,\"note\":\"test\"}");
        assertThat(createResponse.statusCode()).isEqualTo(200);
        Long personalSkillId = extractLong(createResponse.body(), "id");
        assertThat(createResponse.body())
                .contains("\"skillId\":" + springBootCatalogId)
                .contains("\"skillName\":\"Spring Boot\"")
                .contains("\"normalizedName\":\"spring_boot\"")
                .contains("\"currentLevel\":2");

        HttpResponse<String> updateResponse = sendPut("/api/personal-skills/" + personalSkillId,
                "{\"skillName\":\"JUnit Backend\",\"category\":\"backend\",\"currentLevel\":3,"
                        + "\"targetLevel\":5,\"priorityEnabled\":false,\"note\":\"updated\"}");
        assertThat(updateResponse.statusCode()).isEqualTo(200);
        assertThat(updateResponse.body())
                .contains("\"skillId\":null")
                .contains("\"normalizedName\":\"junit_backend\"")
                .contains("\"currentLevel\":3")
                .contains("\"targetLevel\":5")
                .contains("\"priorityEnabled\":false");

        HttpResponse<String> queryResponse = sendGet("/api/personal-skills?keyword=JUnit");
        assertThat(queryResponse.statusCode()).isEqualTo(200);
        assertThat(queryResponse.body()).contains("\"id\":" + personalSkillId);

        HttpResponse<String> deleteResponse = sendDelete("/api/personal-skills/" + personalSkillId);
        assertThat(deleteResponse.statusCode()).isEqualTo(200);
        assertThat(deleteResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":true");
    }

    /**
     * Verifies learning endpoints expose real empty states before statistics exist.
     */
    @Test
    void learningEndpointsReturnEmptyStateBeforeStatsExist() throws Exception {
        HttpResponse<String> recommendationResponse = sendGet(
                "/api/learning/recommendations?directionId=5&startDate=2026-04-01&endDate=2026-04-07");
        assertThat(recommendationResponse.statusCode()).isEqualTo(200);
        assertThat(recommendationResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":[]");

        HttpResponse<String> generateResponse = sendPost("/api/learning/recommendations/generate",
                "{\"directionId\":5,\"startDate\":\"2026-04-01\",\"endDate\":\"2026-04-07\"}");
        assertThat(generateResponse.statusCode()).isEqualTo(200);
        assertThat(generateResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":[]");

        HttpResponse<String> planResponse = sendGet("/api/learning/plan?directionId=5");
        assertThat(planResponse.statusCode()).isEqualTo(200);
        assertThat(planResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"data\":[]");
    }

    /**
     * Verifies learning recommendation scoring and plan generation from real statistic rows.
     */
    @Test
    void learningGenerationScoresRecommendationAndCreatesPlan() throws Exception {
        Long directionId = 1L;
        LocalDate startDate = LocalDate.of(2026, 5, 8);
        LocalDate endDate = LocalDate.of(2026, 5, 14);
        seedPersonalSkill("Spring Boot Test Rec", "spring_boot_test_rec", "backend", 1, 5);
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            seedDailySkillStat(
                    date,
                    directionId,
                    "Spring Boot Test Rec",
                    "spring_boot_test_rec",
                    "backend",
                    2,
                    3,
                    BigDecimal.valueOf(30000));
        }

        HttpResponse<String> generateResponse = sendPost("/api/learning/recommendations/generate",
                "{\"directionId\":1,\"startDate\":\"2026-05-08\",\"endDate\":\"2026-05-14\"}");
        assertThat(generateResponse.statusCode()).isEqualTo(200);
        assertThat(generateResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"skillName\":\"Spring Boot Test Rec\"")
                .contains("\"currentLevel\":1")
                .contains("\"targetLevel\":4")
                .contains("\"marketHeatScore\":100.00")
                .contains("\"trendGrowthScore\":100.00")
                .contains("\"personalGapScore\":60.00")
                .contains("\"salarySignalScore\":100.00");
        assertThat(extractDecimal(generateResponse.body(), "priorityScore")).isEqualByComparingTo("80.00");

        HttpResponse<String> listResponse = sendGet(
                "/api/learning/recommendations?directionId=1&startDate=2026-05-08&endDate=2026-05-14");
        assertThat(listResponse.statusCode()).isEqualTo(200);
        assertThat(listResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"directionName\":\"Java后端\"")
                .contains("\"normalizedName\":\"spring_boot_test_rec\"");

        HttpResponse<String> planResponse = sendGet("/api/learning/plan?directionId=1");
        assertThat(planResponse.statusCode()).isEqualTo(200);
        assertThat(planResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"weekNo\":1")
                .contains("\"skillName\":\"Spring Boot Test Rec\"")
                .contains("\"status\":\"NOT_STARTED\"");
    }

    /**
     * Verifies daily skill statistics are generated from persisted job skills.
     */
    @Test
    @Sql(statements = {
            "DELETE FROM daily_skill_stat WHERE normalized_name IN ('spring_stat', 'redis_stat')",
            "DELETE FROM job_skill WHERE normalized_name IN ('spring_stat', 'redis_stat')",
            "DELETE FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id IN ('stat-test-001', 'stat-test-002'))",
            "DELETE FROM job_posting WHERE platform_job_id IN ('stat-test-001', 'stat-test-002')"
    }, executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void skillStatisticServiceAggregatesExtractedJobSkills() throws Exception {
        LocalDate statDate = LocalDate.of(2026, 3, 20);
        Long firstJobId = seedJobPosting(
                1L,
                "stat-test-001",
                "Java Backend Engineer",
                BigDecimal.valueOf(20000),
                BigDecimal.valueOf(30000));
        Long secondJobId = seedJobPosting(
                1L,
                "stat-test-002",
                "Senior Backend Engineer",
                BigDecimal.valueOf(30000),
                BigDecimal.valueOf(40000));
        Long firstSnapshotId = seedJobSnapshot(firstJobId, 2L, statDate, "Spring Boot Redis");
        Long secondSnapshotId = seedJobSnapshot(secondJobId, 2L, statDate, "Spring Boot Microservice");
        seedJobSkill(firstSnapshotId, "Spring Stat", "spring_stat", "backend", BigDecimal.valueOf(0.9000));
        seedJobSkill(secondSnapshotId, "Spring Stat", "spring_stat", "backend", BigDecimal.valueOf(0.8000));
        seedJobSkill(firstSnapshotId, "Redis Stat", "redis_stat", "middleware", BigDecimal.valueOf(0.7000));

        List<DailySkillStatEntity> generatedStats = skillStatisticService.generateDailyStats(statDate, 2L, 0L);
        assertThat(generatedStats).hasSize(2);
        assertThat(generatedStats.get(0).getNormalizedName()).isEqualTo("spring_stat");
        assertThat(generatedStats.get(0).getJobCount()).isEqualTo(2);
        assertThat(generatedStats.get(0).getMentionCount()).isEqualTo(2);
        assertThat(generatedStats.get(0).getAvgConfidence()).isEqualByComparingTo("0.8500");
        assertThat(generatedStats.get(0).getAvgSalaryMax()).isEqualByComparingTo("35000.00");

        HttpResponse<String> rankingResponse = sendGet(
                "/api/skills/ranking?directionId=2&startDate=2026-03-20&endDate=2026-03-20");
        assertThat(rankingResponse.statusCode()).isEqualTo(200);
        assertThat(rankingResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"skillName\":\"Spring Stat\"")
                .contains("\"normalizedName\":\"spring_stat\"")
                .contains("\"jobCount\":2")
                .contains("\"mentionCount\":2")
                .contains("\"avgSalaryMax\":35000.00");
    }

    /**
     * Verifies AI skill extraction tasks write structured job skills.
     */
    @Test
    void skillExtractionServiceWritesTaskAndJobSkills() {
        Long jobId = seedJobPosting(
                1L,
                "extract-test-001",
                "Spring Boot Developer",
                BigDecimal.valueOf(18000),
                BigDecimal.valueOf(28000));
        Long snapshotId = seedJobSnapshot(jobId, 1L, LocalDate.of(2026, 2, 10), "需要熟悉 Spring Boot 开发");

        SkillExtractionTaskEntity task = skillExtractionService.extractSnapshot(snapshotId);
        assertThat(task.getStatus()).isEqualTo(SkillExtractionTaskStatus.SUCCESS.name());
        assertThat(task.getProvider()).isEqualTo("test-llm");
        assertThat(task.getModel()).isEqualTo("test-model");
        assertThat(task.getInputHash()).hasSize(64);

        List<JobSkillEntity> skills = jobSkillMapper.selectList(new LambdaQueryWrapper<JobSkillEntity>()
                .eq(JobSkillEntity::getSnapshotId, snapshotId));
        assertThat(skills).hasSize(1);
        assertThat(skills.get(0).getSkillId()).isNotNull();
        assertThat(skills.get(0).getSkillName()).isEqualTo("Spring Boot");
        assertThat(skills.get(0).getNormalizedName()).isEqualTo("spring_boot");
        assertThat(skills.get(0).getCategory()).isEqualTo("backend");
        assertThat(skills.get(0).getConfidence()).isEqualByComparingTo("0.9500");

        SkillExtractionTaskEntity secondTask = skillExtractionService.extractSnapshot(snapshotId);
        assertThat(secondTask.getId()).isEqualTo(task.getId());
        List<JobSkillEntity> unchangedSkills = jobSkillMapper.selectList(new LambdaQueryWrapper<JobSkillEntity>()
                .eq(JobSkillEntity::getSnapshotId, snapshotId));
        assertThat(unchangedSkills).hasSize(1);
    }

    /**
     * Verifies scheduler candidate lookup skips recent successful snapshots instead of starving older pending ones.
     */
    @Test
    @Sql(statements = {
            "DELETE FROM skill_extraction_task WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%'))",
            "DELETE FROM job_skill WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%'))",
            "DELETE FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%')",
            "DELETE FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%'"
    }, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
    @Sql(statements = {
            "DELETE FROM skill_extraction_task WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%'))",
            "DELETE FROM job_skill WHERE snapshot_id IN "
                    + "(SELECT id FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%'))",
            "DELETE FROM job_posting_snapshot WHERE job_id IN "
                    + "(SELECT id FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%')",
            "DELETE FROM job_posting WHERE platform_job_id LIKE 'extract-candidate-%'"
    }, executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void skillExtractionCandidatesSkipRecentSuccessfulSnapshots() {
        Long olderJobId = seedJobPosting(
                1L,
                "extract-candidate-old",
                "Older Java Backend Engineer",
                BigDecimal.valueOf(18000),
                BigDecimal.valueOf(28000));
        Long olderSnapshotId = seedJobSnapshot(olderJobId, 1L, LocalDate.of(2026, 2, 9), "旧快照需要 Spring Boot");
        Long recentJobId = seedJobPosting(
                1L,
                "extract-candidate-recent",
                "Recent Java Backend Engineer",
                BigDecimal.valueOf(20000),
                BigDecimal.valueOf(30000));
        Long recentSnapshotId = seedJobSnapshot(recentJobId, 1L, LocalDate.of(2026, 2, 10), "新快照需要 Spring Boot");

        SkillExtractionTaskEntity recentTask = skillExtractionService.extractSnapshot(recentSnapshotId);
        assertThat(recentTask.getStatus()).isEqualTo(SkillExtractionTaskStatus.SUCCESS.name());

        List<Long> candidateIds = skillExtractionService.listPendingSnapshotIds(1);

        assertThat(candidateIds).containsExactly(olderSnapshotId);
    }

    /**
     * Verifies schedulers can run the extraction and statistic chain without changing API contracts.
     */
    @Test
    void schedulersExtractSkillsAndGenerateReadableStatistics() throws Exception {
        LocalDate statDate = LocalDate.of(2026, 1, 15);
        Long jobId = seedJobPosting(
                1L,
                "scheduler-test-001",
                "Scheduler Spring Boot Developer",
                BigDecimal.valueOf(22000),
                BigDecimal.valueOf(32000));
        Long snapshotId = seedJobSnapshot(jobId, 1L, statDate, "调度测试需要熟悉 Spring Boot");

        int extractionAttempts = skillExtractionScheduler.processPendingSnapshots();
        assertThat(extractionAttempts).isGreaterThanOrEqualTo(1);
        List<JobSkillEntity> extractedSkills = jobSkillMapper.selectList(new LambdaQueryWrapper<JobSkillEntity>()
                .eq(JobSkillEntity::getSnapshotId, snapshotId));
        assertThat(extractedSkills)
                .extracting(JobSkillEntity::getNormalizedName)
                .contains("spring_boot");

        int statisticAttempts = skillStatisticScheduler.generateStatsForDate(statDate);
        assertThat(statisticAttempts).isGreaterThan(0);
        HttpResponse<String> rankingResponse = sendGet(
                "/api/skills/ranking?directionId=1&startDate=2026-01-15&endDate=2026-01-15");
        assertThat(rankingResponse.statusCode()).isEqualTo(200);
        assertThat(rankingResponse.body())
                .contains("\"code\":\"SUCCESS\"")
                .contains("\"normalizedName\":\"spring_boot\"")
                .contains("\"jobCount\":1");
    }

    private HttpResponse<String> sendGet(String path) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> sendPost(String path, String body) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(body.isEmpty() ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> sendPut(String path, String body) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> sendDelete(String path) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .DELETE()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Asserts the normalized validation error envelope.
     *
     * @param response HTTP response
     * @param messagePart expected message fragment
     */
    private void assertValidationFailed(HttpResponse<String> response, String messagePart) {
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"code\":\"VALIDATION_FAILED\"")
                .contains(messagePart);
    }

    private Long extractLong(String json, String fieldName) {
        Matcher matcher = Pattern.compile("\"" + fieldName + "\":(\\d+)").matcher(json);
        assertThat(matcher.find()).isTrue();
        return Long.valueOf(matcher.group(1));
    }

    private String extractString(String json, String fieldName) {
        Matcher matcher = Pattern.compile("\"" + fieldName + "\":\"([^\"]+)\"").matcher(json);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private BigDecimal extractDecimal(String json, String fieldName) {
        Matcher matcher = Pattern.compile("\"" + fieldName + "\":([0-9]+(?:\\.[0-9]+)?)").matcher(json);
        assertThat(matcher.find()).isTrue();
        return new BigDecimal(matcher.group(1));
    }

    private Long catalogSkillId(String normalizedName) {
        return skillCatalogMapper.selectOne(new LambdaQueryWrapper<SkillCatalogEntity>()
                        .eq(SkillCatalogEntity::getNormalizedName, normalizedName))
                .getId();
    }

    private Long seedTestPlatform() {
        LocalDateTime now = LocalDateTime.now();
        JobPlatformEntity entity = new JobPlatformEntity();
        entity.setCode("testcollector");
        entity.setName("测试采集平台");
        entity.setBaseUrl("https://example.com/testcollector");
        entity.setEnabled(true);
        entity.setSortOrder(999);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        jobPlatformMapper.insert(entity);
        return entity.getId();
    }

    private void seedPersonalSkill(String skillName,
                                   String normalizedName,
                                   String category,
                                   Integer currentLevel,
                                   Integer targetLevel) {
        LocalDateTime now = LocalDateTime.now();
        PersonalSkillProfileEntity entity = new PersonalSkillProfileEntity();
        entity.setSkillName(skillName);
        entity.setNormalizedName(normalizedName);
        entity.setCategory(category);
        entity.setCurrentLevel(currentLevel);
        entity.setTargetLevel(targetLevel);
        entity.setPriorityEnabled(true);
        entity.setNote("");
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        personalSkillProfileMapper.insert(entity);
    }

    private void seedDailySkillStat(LocalDate statDate,
                                    Long directionId,
                                    String skillName,
                                    String normalizedName,
                                    String category,
                                    Integer jobCount,
                                    Integer mentionCount,
                                    BigDecimal avgSalaryMax) {
        DailySkillStatEntity entity = new DailySkillStatEntity();
        entity.setStatDate(statDate);
        entity.setDirectionId(directionId);
        entity.setPlatformId(0L);
        entity.setSkillName(skillName);
        entity.setNormalizedName(normalizedName);
        entity.setCategory(category);
        entity.setJobCount(jobCount);
        entity.setMentionCount(mentionCount);
        entity.setAvgConfidence(BigDecimal.valueOf(0.9000));
        entity.setAvgSalaryMin(avgSalaryMax.subtract(BigDecimal.valueOf(5000)));
        entity.setAvgSalaryMax(avgSalaryMax);
        entity.setRankNo(1);
        entity.setCreatedAt(LocalDateTime.now());
        dailySkillStatMapper.insert(entity);
    }

    private Long seedJobPosting(Long platformId,
                                String platformJobId,
                                String title,
                                BigDecimal salaryMin,
                                BigDecimal salaryMax) {
        LocalDateTime now = LocalDateTime.now();
        JobPostingEntity entity = new JobPostingEntity();
        entity.setPlatformId(platformId);
        entity.setPlatformJobId(platformJobId);
        entity.setTitle(title);
        entity.setCompanyName("Statistic Test Company");
        entity.setCity("杭州");
        entity.setSalaryText("20-40K");
        entity.setSalaryMin(salaryMin);
        entity.setSalaryMax(salaryMax);
        entity.setExperienceRequirement("3-5年");
        entity.setEducationRequirement("本科");
        entity.setDetailUrl("https://example.com/jobs/" + platformJobId);
        entity.setPublishTime(now);
        entity.setFirstSeenAt(now);
        entity.setLastSeenAt(now);
        entity.setContentHash("hash-" + platformJobId);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        jobPostingMapper.insert(entity);
        return entity.getId();
    }

    private Long seedJobSnapshot(Long jobId, Long directionId, LocalDate snapshotDate, String description) {
        JobPostingSnapshotEntity entity = new JobPostingSnapshotEntity();
        entity.setJobId(jobId);
        entity.setTaskRunId(1L);
        entity.setDirectionId(directionId);
        entity.setSnapshotDate(snapshotDate);
        entity.setRawTitle(description);
        entity.setRawDescription(description);
        entity.setRawJson("{}");
        entity.setContentHash("snapshot-" + jobId + "-" + description.hashCode());
        entity.setCreatedAt(LocalDateTime.now());
        jobPostingSnapshotMapper.insert(entity);
        return entity.getId();
    }

    private void seedJobSkill(Long snapshotId,
                              String skillName,
                              String normalizedName,
                              String category,
                              BigDecimal confidence) {
        JobSkillEntity entity = new JobSkillEntity();
        entity.setSnapshotId(snapshotId);
        entity.setSkillName(skillName);
        entity.setNormalizedName(normalizedName);
        entity.setCategory(category);
        entity.setConfidence(confidence);
        entity.setEvidence(skillName + " evidence");
        entity.setSource("TEST");
        entity.setCreatedAt(LocalDateTime.now());
        jobSkillMapper.insert(entity);
    }

}
