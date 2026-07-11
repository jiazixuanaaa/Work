# 后端实现规格

## 1. 实现目标

后端必须按 `docs/openapi.yaml`、`docs/DATABASE_SCHEMA.md` 和本文档实现 V1。接口字段、响应结构、枚举值、表字段和状态机不得自行改名。

## 2. 包结构

所有代码位于 `src/main/java/com/example/boss`。

```text
com.example.boss
  config
  controller
  dto
  entity
  mapper
  repository
  service
  service.impl
  domain
  collector
  collector.impl
  client
  scheduler
  handler
```

## 3. 编码规范

- Java 使用 4 空格缩进。
- DTO 使用 Lombok `@Data`、`@NoArgsConstructor`、`@Builder`。
- Entity 使用 Lombok `@Data` 和 MyBatis-Plus 注解。
- Service 使用接口 + `service.impl` 实现类。
- Spring Bean 使用构造器注入和 `private final` 字段。
- Controller 保持薄层，只做参数接收、调用 Service、返回 `ApiResponse`。
- 所有显式类、接口、枚举和方法添加 JavaDoc。

## 4. 必须新增依赖

`pom.xml` 增加：

- `mybatis-plus-spring-boot4-starter`，用于匹配 Spring Boot 4。
- Flyway MySQL 支持。
- Playwright Java。
- H2 test dependency，用于后端接口烟测和 Flyway 迁移验证。
- OpenAPI 校验或生成相关依赖由实现阶段选择 Maven 插件，但运行时接口以 `docs/openapi.yaml` 为准。

Spring Boot 4 环境下必须显式注册 `Flyway` Bean 并在启动时执行 `migrate`，迁移位置固定为 `classpath:db/migration`。

## 5. 配置

`application.yaml` 必须包含：

```yaml
app:
  time-zone: Asia/Shanghai
  collector:
    daily-cron: "0 0 8 * * ?"
    target-limit: 300
    headless: false
    real-enabled: false
    user-data-dir: ""
    page-timeout-ms: 30000
    boss-external-enabled: false
    boss-external-command: ""
    boss-external-timeout-ms: 120000
  llm:
    protocol: ${LLM_PROTOCOL:OPENAI_COMPATIBLE}
    base-url: ${LLM_BASE_URL:}
    api-key: ${LLM_API_KEY:}
    model: ${LLM_MODEL:gpt-4.1-mini}
```

数据库密码不得写死在仓库中，使用环境变量或本地 profile。

运行时系统配置通过 `app_setting` 键值表和 `GET/PUT /api/settings` 管理。采集开关、授权浏览器目录、无头模式、目标上限、页面超时、BOSS 外部 worker 开关/命令/超时、LLM 调用协议、LLM Base URL、LLM 模型和 LLM API Key 保存后应立即同步到活动配置 Bean，无需重启后端。`GET /api/settings` 不得返回 LLM API Key 明文，只返回 `llmApiKeyConfigured`；环境变量中的 `LLM_API_KEY` 不自动种子写入数据库，只有用户通过前端显式设置或清空时才写入 `app_setting`。`GET /api/settings/options` 返回 LLM 预设、后端机器自动检测到的 `browserProfiles`、检测结果说明、结构化平台采集模式和 BOSS worker 配置提示；浏览器检测覆盖 Windows、macOS、Linux 常见 Chrome、Edge 和 Chromium 用户数据目录，只返回真实存在且可读的目录。`POST /api/settings/llm/test` 使用当前运行时配置发起一次小型技能提取测试并返回成功/失败原因。`PUT /api/settings` 必须先校验有效配置再修改运行时 Bean 或写入数据库：启用真实采集时浏览器用户数据路径必须存在、可读且为目录，启用 BOSS 外部 worker 时 worker 命令必填，LLM Base URL 必须是合法 HTTP(S) 地址，修改 LLM 核心配置或清空密钥后必须形成可调用配置且云端协议需要 API Key；校验失败返回 `VALIDATION_FAILED`，不得留下半更新状态。

## 6. 公共响应

新增：

- `dto.ApiResponse<T>`
- `dto.PageResponse<T>`
- `handler.GlobalExceptionHandler`

`ApiResponse` 字段：

- `code`
- `message`
- `data`

成功固定：

```json
{
  "code": "SUCCESS",
  "message": "ok",
  "data": {}
}
```

## 7. Entity 和 Mapper

每张表对应一个 Entity 和 Mapper：

- `JobPlatformEntity` / `JobPlatformMapper`
- `JobDirectionEntity` / `JobDirectionMapper`
- `SearchConditionEntity` / `SearchConditionMapper`
- `CollectionTaskEntity` / `CollectionTaskMapper`
- `CollectionTaskRunEntity` / `CollectionTaskRunMapper`
- `JobPostingEntity` / `JobPostingMapper`
- `JobPostingSnapshotEntity` / `JobPostingSnapshotMapper`
- `SkillCatalogEntity` / `SkillCatalogMapper`
- `JobSkillEntity` / `JobSkillMapper`
- `SkillExtractionTaskEntity` / `SkillExtractionTaskMapper`
- `DailySkillStatEntity` / `DailySkillStatMapper`
- `PersonalSkillProfileEntity` / `PersonalSkillProfileMapper`
- `LearningRecommendationEntity` / `LearningRecommendationMapper`
- `LearningPlanItemEntity` / `LearningPlanItemMapper`

Mapper 均继承 `BaseMapper<Entity>`。

## 8. Repository

Repository 封装组合查询：

- `PlatformRepository`
- `DirectionRepository`
- `SearchConditionRepository`
- `CollectionTaskRepository`
- `JobPostingRepository`
- `SkillRepository`
- `DashboardRepository`
- `LearningRepository`

Controller 和 Service 不直接写复杂 MyBatis 查询条件。

## 9. Service 接口

必须实现以下接口：

| Service | 职责 |
| --- | --- |
| `PlatformService` | 查询平台列表 |
| `DirectionService` | 查询岗位方向 |
| `SearchConditionService` | 搜索条件增改查 |
| `CollectionTaskService` | 创建、查询、继续、取消采集任务，提供一键全范围采集和采集就绪诊断 |
| `JobQueryService` | 查询岗位列表和详情 |
| `SkillQueryService` | 查询技能排行和趋势 |
| `DashboardService` | 查询总览、平台对比、方向对比 |
| `PersonalSkillService` | 维护个人技能画像 |
| `LearningRecommendationService` | 生成和查询学习推荐 |
| `LearningPlanService` | 查询 3 个月学习路线 |

基础字典与搜索条件响应读取规则：

- `PlatformService` 查询平台时，缺少 `id` 的历史行必须跳过；`code`、`name`、`baseUrl` 缺失时返回空字符串；`enabled` 缺失时返回 `false`；`sortOrder` 缺失时返回 `0`。
- `DirectionService` 查询岗位方向时，缺少 `id` 的历史行必须跳过；`code`、`name`、`description` 缺失时返回空字符串；`enabled` 缺失时返回 `false`；`sortOrder` 缺失时返回 `0`。
- `SearchConditionService` 查询搜索条件时，缺少 `id`、`directionId`、非空 `keyword`、合法 `cityScope` 或 `updatedAt` 的历史行必须跳过；文本字段缺失时返回空字符串；`enabled` 缺失时返回 `false`；缺失方向名称时返回空字符串。
- 无效 `cityScope` 不能进入搜索条件响应，前端不需要兼容非法枚举值。

## 10. Controller

Controller 路径必须与 OpenAPI 一致：

- `PlatformController` -> `/api/platforms`
- `DirectionController` -> `/api/directions`
- `SearchConditionController` -> `/api/search-conditions`
- `CollectionTaskController` -> `/api/collection/tasks`
- `JobController` -> `/api/jobs`
- `SkillController` -> `/api/skills`
- `DashboardController` -> `/api/dashboard`
- `PersonalSkillController` -> `/api/personal-skills`
- `LearningController` -> `/api/learning`

## 11. 采集实现

### 11.1 核心接口

```java
public interface JobPlatformCollector {
    String platformCode();

    CollectionResult collect(CollectionContext context);
}
```

### 11.2 平台实现类

| 平台 | 实现类 |
| --- | --- |
| boss | `BossJobPlatformCollector` |
| zhaopin | `ZhaopinJobPlatformCollector` |
| job51 | `Job51JobPlatformCollector` |
| liepin | `LiepinJobPlatformCollector` |
| lagou | `LagouJobPlatformCollector` |
| maimai | `MaimaiJobPlatformCollector` |

真实平台采集必须通过 `AuthorizedBrowserCollectorSupport` 复用本地授权浏览器会话。默认 `app.collector.real-enabled=false`，采集器不访问外部平台并返回 `WAITING_MANUAL`。只有同时满足以下条件才允许打开真实招聘平台页面：

1. 运行时配置 `collectorRealEnabled=true`。
2. 运行时配置 `collectorUserDataDir` 指向用户本机已授权的浏览器 profile 目录。
3. 采集过程未遇到登录、验证码、安全验证或访问限制页面。

启动授权浏览器时，后端根据 profile 路径优先选择 Chrome 或 Edge，再尝试另一种已安装的系统浏览器，最后回退到 Playwright 自带 Chromium。所有通道失败时，任务失败原因必须包含各通道的精简诊断，不得只返回无法定位的通用错误。浏览器通道回退只解决本机浏览器可用性，不代表 profile 可跨浏览器兼容，也不改变登录态、验证码和风控边界。

采集器不得保存平台账号密码。遇到登录、验证码或风控时必须停止，按 `LOGIN_REQUIRED`、`CAPTCHA_REQUIRED` 或 `ACCESS_LIMITED` 返回人工处理结果。

授权浏览器采集不得只读取首屏。`AuthorizedBrowserCollectorSupport` 按平台语义化“下一页”选择器优先推进，没有分页按钮时使用一次受控滚动作为无限列表兜底；每次推进至少等待 800 毫秒，单个明细最多解析 100 轮，连续 2 轮没有新增岗位时停止。跨页结果按 `platformJobId`、详情 URL、内容哈希依次去重，最终唯一岗位数不得超过 `targetLimit`。

如果首个页面即遇到登录、验证码或风控，明细保持 `WAITING_MANUAL` 且不伪造数据；如果已经抓到岗位后才遇到阻断，采集器返回 `PARTIAL_SUCCESS`，后端必须先保存已抓到的岗位和快照，再记录阻断原因与人工处理提示。继续任务时允许重新执行该明细，数据库幂等规则负责去重。

授权浏览器通用适配器当前只使用搜索结果卡片可见文本作为 `rawDescription`，不会为每个岗位额外高频打开详情页。需要完整岗位描述的 BOSS 采集优先使用外部 worker；其它平台的详情页提取必须在真实登录环境下完成限速和选择器校准后再接入，不得以“更完整”为由扩大无控制请求量。

### 11.2.1 BOSS 外部采集适配器

如果当前 Playwright DOM 解析无法稳定采集 BOSS 直聘，可启用 BOSS 专用外部 worker 适配器，参考 `eatmoreduck/boss-zhipin-scraper` 的 Chrome DevTools Protocol 思路：

1. 不直接复制第三方代码到 Java 包内；如需引入第三方 Python 工具，必须保留 MIT License 说明，并作为独立 worker 或明确 vendor 目录管理。
2. 后端统一任务、运行明细、状态汇总、落库、技能提取和统计链路不变；`BossExternalWorkerAdapter` 只负责执行本地命令、读取 stdout JSON 并转换为 `CollectedJobItem`。
3. 外部 worker 通过 `bossExternalCollectorCommand` 配置，启用字段为 `bossExternalCollectorEnabled`，超时字段为 `bossExternalCollectorTimeoutMs`；环境变量也可用 `BOSS_EXTERNAL_COLLECTOR_ENABLED`、`BOSS_EXTERNAL_COLLECTOR_COMMAND`、`BOSS_EXTERNAL_COLLECTOR_TIMEOUT_MS` 设置启动默认值。
4. 后端会向 worker 传入 `BOSS_COLLECTOR_KEYWORD`、`BOSS_COLLECTOR_CITY_SCOPE`、`BOSS_COLLECTOR_CITY_NAME`、`BOSS_COLLECTOR_EXPERIENCE`、`BOSS_COLLECTOR_SALARY_RANGE`、`BOSS_COLLECTOR_TARGET_LIMIT`、`BOSS_COLLECTOR_TASK_ID`、`BOSS_COLLECTOR_TASK_RUN_ID` 和 `BOSS_COLLECTOR_OUTPUT_FORMAT=json`。
5. worker stdout 必须输出 JSON，支持 `{ "jobs": [...] }`、`{ "items": [...] }`、`{ "data": [...] }` 或直接输出岗位数组；岗位项至少要能映射出标题、公司和详情 URL，可选字段包括岗位 ID、城市、薪资、经验、学历、描述和发布时间。
6. 外部 worker 必须复用本机已登录浏览器会话，不保存平台账号密码，不绕过验证码或风控。
7. 外部 worker 失败时由 Java 适配器返回标准 `CollectionResult`，不要直接写库或绕开 `CollectedJobPersistenceService`。
8. 该方案只能增强 BOSS 平台，不代表智联、51job、猎聘、拉勾、脉脉自动可用；其它平台仍需各自适配器。
9. 仓库提供 `tools/boss-worker/boss_worker.py` 作为推荐包装脚本。用户可在系统设置中配置 `python tools\boss-worker\boss_worker.py --command-template "python G:\tools\boss-zhipin-scraper\scripts\boss_cdp_raw.py --keyword {keyword} --city {city} --pages {pages} --format json"`，包装脚本会把后端传入的环境变量转换为命令模板参数，并把第三方工具输出标准化为后端 stdout JSON 合约。
10. `GET /api/collection/tasks/readiness` 会对 BOSS worker 命令做静态诊断：检查命令入口是否可在本地 PATH 或显式路径中找到，并检查命令中的本地脚本路径是否存在且可读。该检查不执行 worker，也不代表登录态、验证码或第三方 CLI 参数一定可用。

### 11.3 采集任务执行

`CollectionTaskService.createTask()` 执行规则：

1. 查询启用平台和启用搜索条件。
2. 创建 `collection_task`。
3. 按平台和搜索条件创建 `collection_task_run`。
4. 异步或同步执行明细任务。
5. 每个明细调用对应 `JobPlatformCollector`。
6. 保存岗位和快照。
7. 汇总总任务状态。

V1 可以同步执行，前端通过任务状态查看进度。实现异步时必须保证同一任务不会并发执行同一个明细。

`POST /api/collection/tasks/quick-start` 是用户入口级的一键全范围采集接口：后端先按 `GET /api/collection/tasks/readiness` 的逐平台规则确认全部启用平台通过静态预检，再使用全部启用平台、全部启用方向和全部启用搜索条件创建手动任务；任一平台未通过时返回 `VALIDATION_FAILED` 且不写入任务。`targetLimit` 不传时使用系统设置默认值。前端不需要让普通用户先理解平台 ID、方向 ID 或空数组语义。

`GET /api/collection/tasks/readiness` 返回一键采集就绪诊断。`canCreateTask` 只表示平台、方向和搜索条件满足高级任务最低条件；`canStartTask` 和 `readyForRealCollection` 只表示全部启用平台通过采集器注册与本地配置静态预检。`platformReadiness` 对每个平台返回 `AUTHORIZED_BROWSER` 或 `EXTERNAL_WORKER` 模式、独立静态预检状态、原因和下一步动作；每个启用平台都必须存在与平台代码匹配的已注册 `JobPlatformCollector`，否则该平台 `ready=false`，并提示注册采集器或停用平台。BOSS 启用且通过外部 worker 静态检查时不要求授权浏览器采集全局开关和用户数据目录；其余授权浏览器平台仍必须满足该开关和目录检查。`realCollectionEnabled` 仅表示授权浏览器采集全局开关，因此仅启用 BOSS 外部 worker 时它可以为 `false`，同时 `canStartTask=true`。

readiness 不访问招聘平台，也不保证登录态、验证码、网络、页面结构或本次执行成功。`canStartTask`、`readyForRealCollection`、`platformReadiness[].ready` 即使为 `true`，任务仍可能进入 `WAITING_MANUAL` 或 `FAILED`。

采集任务列表和详情响应必须保持 OpenAPI 必填字段稳定。`totalFetched`、`totalSaved`、`pageCount`、`fetchedCount`、`savedCount` 在响应映射阶段遇到历史脏数据中的 `null` 或负数时统一返回 `0`；`taskNo`、`platformName`、`directionName`、`keyword`、`manualActionHint` 遇到 `null` 时返回空字符串，不向前端输出 `null`；任务和明细状态遇到历史 `null`、空白或非法枚举时统一按 `FAILED` 输出和汇总，避免非法状态破坏响应契约或误放行继续/取消操作；`triggerType` 遇到历史 `null`、空白或非法枚举时按 `MANUAL` 输出，避免非法触发类型破坏列表或详情响应。明细返回 `PARTIAL_SUCCESS` 时必须持久化其 `items`，设置完成时间，并使总任务汇总为 `PARTIAL_SUCCESS`。

看板 `latestTaskStatus` 在没有任何采集任务时返回 `PENDING`；存在最新任务但历史状态缺失、空白或非法时返回 `FAILED`，不得向前端输出 OpenAPI 未定义的状态值。

## 12. 岗位保存规则

保存采集结果时：

1. 根据 `platform_id + platform_job_id` 查找 `job_posting`。
2. 不存在则插入。
3. 存在则更新最新标题、公司、城市、薪资、`last_seen_at` 和 `content_hash`。
4. 根据 `job_id + snapshot_date + content_hash` 判断是否插入快照。
5. 快照插入后创建 AI 提取任务。

岗位查询响应规则：

- 岗位列表和详情响应必须保持 OpenAPI 必填字段稳定；岗位、平台、方向、快照中的必填字符串字段遇到历史 `null` 时返回空字符串。
- 列表中岗位缺少有效快照时，方向 ID 返回 `0`、方向名称返回空字符串，不生成示例方向。
- 详情只使用具备 `snapshot_date` 和 `created_at` 的有效快照；没有有效快照时返回 `NOT_FOUND`。
- 岗位技能响应跳过缺少技能名或分类枚举非法的历史脏数据行；`confidence` 在响应映射时限制在 0-1 区间。

薪资保存规则：

- `salary_text` 保存平台原始薪资文本。
- `salary_min` 和 `salary_max` 保存解析后的人民币月薪金额。
- 支持 `25-35K`、`20K-30K·13薪`、`1.5-2万/月`、`15千-20千/月`、`30-60万/年` 等常见格式。
- 年薪格式按 12 个月折算为月薪。
- 无法解析时 `salary_min` 和 `salary_max` 写入 `NULL`，不得伪造薪资金额。

## 13. AI 客户端

新增：

- `client.LlmClient`
- `client.OpenAiCompatibleLlmClient`
- `service.SkillExtractionService`

AI 调用要求：

- 请求超时时间 60 秒。
- 失败重试 1 次。
- 返回内容必须解析为 JSON。
- 解析失败记录 `LLM_CALL_FAILED`。
- 已成功处理的 `snapshot_id + model + prompt_version` 不重复调用。
- `llmProtocol=OPENAI_COMPATIBLE` 时调用 `{baseUrl}/chat/completions`，请求体使用 Chat Completions 消息格式，并要求配置 API Key。
- `llmProtocol=OLLAMA` 时调用 `{baseUrl}/api/chat`，请求体使用 Ollama 原生 `stream=false` 消息格式，不要求 API Key，响应从 `message.content` 读取。
- `llmProtocol=ANTHROPIC` 时调用 `{baseUrl}/v1/messages`，请求体使用 Anthropic Messages API，要求 API Key，响应从 `content[0].text` 读取。
- `llmProtocol=GEMINI` 时调用 `{baseUrl}/v1beta/models/{model}:generateContent`，请求体使用 Gemini generateContent，要求 API Key，响应从 `candidates[0].content.parts[0].text` 读取。

## 14. 统计任务

新增：

- `service.SkillStatisticService`
- `scheduler.SkillStatisticScheduler`

统计任务输入：

- `statDate`
- `directionId`
- `platformId`，0 表示全部平台

统计任务输出：

- 覆盖写入 `daily_skill_stat`。
- 先删除同一 `stat_date + direction_id + platform_id` 的旧统计，再插入新统计。

统计读取规则：

- 技能排行、技能趋势和看板 Top 技能读取 `daily_skill_stat` 时，必须跳过缺少 `stat_date`、`skill_name`、`normalized_name` 或分类枚举非法的历史脏数据行，不得编造技能名称或分类。
- `job_count`、`mention_count` 在响应聚合时按非负数处理；`avg_confidence` 在响应聚合时限制在 0-1 区间。

## 15. 学习推荐任务

新增：

- `service.LearningRecommendationService`
- `service.LearningPlanService`

生成推荐输入：

- `directionId`
- `startDate`
- `endDate`

生成推荐步骤：

1. 查询统计范围内技能数据。
2. 查询个人技能等级。
3. 计算五个子分。
4. 计算总分并排序。
5. 调用 AI 生成解释文案。
6. 写入 `learning_recommendation`。
7. 生成 12 周 `learning_plan_item`。

学习推荐和路线响应读取规则：

- 生成推荐前必须过滤缺少 `stat_date`、`skill_name`、`normalized_name` 或分类枚举非法的统计行，不得基于无效统计生成推荐。
- 查询 `learning_recommendation` 时，缺少推荐 ID、方向 ID、技能名称、规范化名称、合法分类、统计日期或生成时间的历史脏数据行必须跳过。
- 推荐分数字段在响应阶段限制在 0-100，个人等级和目标等级限制在 0-5，说明文本缺失时返回空字符串。
- 查询 `learning_plan_item` 时，缺少计划项 ID、方向 ID、1-12 周次、技能名称、规范化名称、合法状态或计划日期的历史脏数据行必须跳过。
- 学习路线中的等级限制在 0-5，学习目标、实践任务和验收标准缺失时返回空字符串。

个人技能画像保存规则：

- 创建或更新个人技能时，后端按技能名称规范化值和分类匹配启用的 `skill_catalog`。
- 命中时写入 `personal_skill_profile.skill_id`，未命中时写入 `null`。
- 更新技能名称或分类后必须重新计算 `skill_id`，不得保留旧目录关联。

个人技能画像响应读取规则：

- 查询个人技能时，缺少个人技能 ID、技能名称、规范化名称、合法分类或更新时间的历史脏数据行必须跳过。
- `currentLevel`、`targetLevel` 在响应阶段限制在 0-5；`priorityEnabled` 缺失时返回 `false`；`note` 缺失时返回空字符串。

## 16. 定时任务

新增：

- `CollectionScheduler`
- `SkillExtractionScheduler`
- `SkillStatisticScheduler`

默认调度：

| 任务 | 默认时间 | 行为 |
| --- | --- | --- |
| 每日采集 | 08:00 | 创建并执行采集任务 |
| 技能提取 | 每 10 分钟 | 处理待提取快照 |
| 每日统计 | 22:00 | 聚合当天技能统计 |

## 17. 校验规则

- 分页参数：`pageNo >= 1`，`pageSize` 在 1-100。
- 技能等级：0-5。
- 日期范围：`startDate <= endDate`。
- 学习计划周次：1-12。
- 搜索条件关键词不能为空。
- `city_scope = CITY` 时 `city_name` 必填。
- 请求体缺失或 JSON 格式错误统一返回 `VALIDATION_FAILED`，不得落入 `INTERNAL_ERROR`。
- 创建采集任务前必须存在至少一个启用平台和至少一个启用方向，否则返回 `VALIDATION_FAILED`，不得创建无明细任务。

## 18. 测试要求

后端至少实现：

- Controller 参数校验测试。
- 学习推荐评分单元测试。
- 采集任务状态汇总测试。
- 薪资解析测试。
- 技能统计聚合测试。
- OpenAPI 契约测试：后端 Controller 映射必须与 `docs/openapi.yaml` 路径和 HTTP 方法保持一致，每个 operation 必须提供 200 JSON schema。
- `BossApplicationTests.contextLoads()` 保持通过。

运行命令：

```bash
mvn test
```

## 19. 开发顺序

推荐顺序：

1. 添加 Flyway 和数据库初始化。已完成第一阶段。
2. 添加公共响应、异常处理、枚举。已完成第一阶段。
3. 添加 Entity、Mapper、Repository。已完成平台、方向、搜索条件。
4. 实现配置、平台、方向、搜索条件接口。已完成。
5. 实现采集任务接口和状态机。
6. 实现岗位查询接口。
7. 实现技能统计接口。
8. 实现个人技能接口。
9. 实现学习推荐和学习路线接口。
10. 接入真实平台采集器。
11. 接入 AI 技能提取。
12. 接入 OpenAPI 契约校验测试。已完成首版。
