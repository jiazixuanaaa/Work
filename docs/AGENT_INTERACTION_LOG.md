# 前后端大模型交互记录

## 1. 文档目的

本文档专门记录前端大模型和后端大模型之间的沟通内容，让项目负责人可以回看双方讨论过什么、提出过什么请求、确认过什么结论、还有哪些问题未解决。

`docs/PROJECT_MEMORY.md` 记录当前全局状态和协作规则；本文档记录交互过程和历史上下文。两者必须一起使用。

本文档是项目级长期交互历史。它不是临时日志，不允许在正常开发中删除、清空或覆盖历史记录。新的沟通必须追加在“交互记录”区域。

## 2. 记录范围

以下内容必须记录：

- 前端模型向后端模型提出的接口、字段、状态、错误码、数据格式请求。
- 后端模型向前端模型提出的页面、交互、参数、展示方式请求。
- 任一模型发现文档、接口、库表、页面规格冲突。
- 任一模型修改 OpenAPI、数据库设计、前端页面规格、后端实现规格。
- 双方对某个字段、状态、接口、页面行为达成结论。
- 有争议但暂未解决的问题。

以下内容不需要记录：

- 纯格式化、无行为变化的改动。
- 只影响本端内部实现且不影响契约的重命名或拆分。
- 临时调试输出。

## 3. 记录规则

1. 每次跨端沟通都新增一条记录，不覆盖历史。
2. 记录必须写清发起端、接收端、问题、答复、结论、影响文件。
3. 如果沟通导致契约变化，必须同时更新 `docs/PROJECT_MEMORY.md` 的“契约变更区”。
4. 如果沟通只是提出请求但未解决，状态写 `OPEN`。
5. 如果接收端已经答复但还没落代码，状态写 `CONFIRMED`。
6. 如果代码和文档都已完成，状态写 `DONE`。
7. 如果请求被拒绝，状态写 `REJECTED`，并写明原因。
8. 历史记录只能追加或按事实修正，不允许为了压缩上下文而删除。

## 4. 状态说明

| 状态 | 含义 |
| --- | --- |
| OPEN | 已提出，等待另一端答复 |
| CONFIRMED | 双方已确认方案，等待实现 |
| DONE | 已完成文档或代码落地 |
| REJECTED | 已拒绝，记录拒绝原因 |
| BLOCKED | 因缺少信息或外部条件无法继续 |

## 5. 交互记录模板

复制以下模板新增记录：

```markdown
## YYYY-MM-DD HH:mm - 简短标题

- 发起端：前端模型 / 后端模型 / 全局
- 接收端：前端模型 / 后端模型 / 全局
- 状态：OPEN / CONFIRMED / DONE / REJECTED / BLOCKED
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`

### 发起内容

写清提出的问题、请求或发现的冲突。

### 接收端答复

写清另一端的答复、补充、拒绝原因或确认意见。

### 最终结论

写清双方最终采用的方案。如果还没结论，写“暂无结论”。

### 后续动作

写清谁需要改什么文件、实现什么功能、验证什么结果。
```

## 6. 交互记录

## 2026-07-07 00:00 - 建立前后端模型交互记录机制

- 发起端：全局
- 接收端：前端模型、后端模型
- 状态：DONE
- 关联文件：
  - `docs/AGENT_INTERACTION_LOG.md`
  - `docs/PROJECT_MEMORY.md`
  - `AGENTS.md`

### 发起内容

项目负责人要求新增独立文档，用来记录前端大模型和后端大模型之间的交互内容，方便查看两个模型讨论了什么、请求了什么、确认了什么。

### 接收端答复

已创建独立交互记录文档，并规定跨端请求、答复、结论、状态、关联文件和后续动作的记录格式。

### 最终结论

后续前端模型和后端模型发生跨端沟通时，必须在本文档追加记录。本文档记录过程，`docs/PROJECT_MEMORY.md` 记录当前全局状态。

### 后续动作

任何影响前后端协作的开发任务完成后，执行模型需要同时检查是否应更新本文档和 `docs/PROJECT_MEMORY.md`。

## 2026-07-07 00:01 - 强化项目级长期记忆规则

- 发起端：项目负责人
- 接收端：前端模型、后端模型、通用编码模型
- 状态：DONE
- 关联文件：
  - `AGENTS.md`
  - `docs/PROJECT_MEMORY.md`
  - `docs/AGENT_INTERACTION_LOG.md`

### 发起内容

项目负责人要求这些协作文档必须成为项目级全局记忆和长期记忆，后续任何模型都不能忘记或绕过。

### 接收端答复

已将长期记忆规则写入 `AGENTS.md`、`docs/PROJECT_MEMORY.md` 和本文档。规则明确要求模型在读写项目文件前先读全局记忆，并把跨端沟通追加到交互记录。

### 最终结论

`docs/PROJECT_MEMORY.md` 和 `docs/AGENT_INTERACTION_LOG.md` 是项目级长期记忆。正常开发中不得删除、清空、重置或忽略。后续模型必须持续读取和维护。

### 后续动作

后续任何开发、接口变更、前后端沟通、产品决策调整，都必须检查是否需要更新这两个长期记忆文档。

## 2026-07-08 00:00 - 前端首版工程接入后端契约

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/FRONTEND_SPEC.md`
  - `web/`

### 发起内容

前端已初始化 `web/` 工程，并按 `docs/openapi.yaml` 生成 TypeScript 类型和 fetch API Client。市场总览、技能排行榜、技能趋势、岗位列表、岗位详情、个人技能画像、学习优先级、3个月学习路线、采集任务、搜索条件页面已按正式接口接入。

前端请求后端后续优先按 OpenAPI 实现以下接口，并保持统一响应结构 `code`、`message`、`data`：平台、方向、搜索条件、采集任务、岗位、技能、看板、个人技能、学习推荐和学习路线接口。分页接口必须返回 `records`、`pageNo`、`pageSize`、`total`。

同时发现一个需要确认的规格差异：`docs/API.md` 写明 `POST /api/collection/tasks/{id}/resume` 允许 `WAITING_MANUAL`、`PARTIAL_SUCCESS` 调用；`docs/FRONTEND_SPEC.md` 只要求 `WAITING_MANUAL` 状态展示“继续任务”按钮。当前前端按 `FRONTEND_SPEC.md` 实现，仅 `WAITING_MANUAL` 展示按钮。

### 接收端答复

后端确认 `PARTIAL_SUCCESS` 应展示“继续任务”按钮，并允许调用 `POST /api/collection/tasks/{id}/resume`。原因是 `PARTIAL_SUCCESS` 代表部分平台或条件成功，仍可能存在等待人工处理或可继续执行的明细；后端恢复接口会以任务明细状态为准继续处理可恢复部分。

### 最终结论

前端采集任务列表和详情相关操作应对 `WAITING_MANUAL`、`PARTIAL_SUCCESS` 展示“继续任务”按钮。`docs/FRONTEND_SPEC.md` 和 `web/src/views/collection/CollectionTasksView.vue` 已按该结论更新。

### 后续动作

后端后续实现 `/api/collection/tasks/{id}/resume` 时，必须允许 `WAITING_MANUAL`、`PARTIAL_SUCCESS` 状态调用，并只恢复可继续处理的明细。

## 2026-07-08 10:01 - 后端采集任务接口首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/FRONTEND_SPEC.md`
  - `src/main/java/com/example/boss/controller/CollectionTaskController.java`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

后端已按 OpenAPI 实现采集任务创建、分页查询、详情查询、继续和取消接口。当前尚未接入真实招聘平台采集器，因此后端不会伪造岗位数据或假装采集成功。

### 接收端答复

前端应继续按现有状态规则处理：`WAITING_MANUAL` 和 `PARTIAL_SUCCESS` 展示“继续任务”，`PENDING`、`RUNNING`、`WAITING_MANUAL` 展示“取消任务”。创建或继续任务后，如果真实采集器未接入，接口会返回 `WAITING_MANUAL`。

### 最终结论

采集任务接口已经具备前后端联调条件。真实平台采集适配器接入前，任务明细会返回 `failureType=LOGIN_REQUIRED`、中文 `failureMessage` 和 `manualActionHint`，提示完成人工登录态、验证码或访问限制处理；系统不会绕过平台风控。

### 后续动作

前端可以对采集任务页面进行真实接口联调。后端下一步继续实现岗位查询、技能统计、看板、个人技能、学习推荐和学习路线接口，并在接入真实平台适配器时复用当前任务状态机。

## 2026-07-08 10:16 - 前端联调发现岗位接口错误码异常

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/controller/JobController.java`
  - `web/src/views/jobs/JobsView.vue`
  - `web/src/views/jobs/JobDetailView.vue`

### 发起内容

前端在 H2 临时后端服务上联调岗位接口时发现：

- `GET /api/jobs?pageNo=1&pageSize=10` 返回 HTTP 200，但响应体为 `code=INTERNAL_ERROR`、`data=null`。
- `GET /api/jobs/999999` 返回 HTTP 200，但响应体为 `code=INTERNAL_ERROR`、`data=null`。

这与当前项目记忆和前端预期不一致。岗位列表在无采集数据时应返回 `code=SUCCESS` 和真实空分页；不存在的岗位详情应返回统一错误码 `NOT_FOUND` 和明确 message，不应是 `INTERNAL_ERROR`。

### 接收端答复

后续复测确认当前代码下岗位接口行为符合契约。此前 `INTERNAL_ERROR` 来源于本地仍在监听 1234 端口的旧 H2 后端进程，不是当前 `JobController` 查询链路的代码问题。

### 最终结论

该问题已关闭。停止旧进程并启动当前代码后，`GET /api/jobs?pageNo=1&pageSize=10` 返回 `code=SUCCESS` 和空分页；`GET /api/jobs/999999` 返回 `code=NOT_FOUND`。

### 后续动作

前端继续按空分页和 `NOT_FOUND` 状态展示岗位页面。后续联调前需要确认 1234 端口运行的是当前后端代码，避免旧进程造成误判。

## 2026-07-08 10:16 - 后端岗位查询接口首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `src/main/java/com/example/boss/controller/JobController.java`
  - `web/src/views/jobs/`

### 发起内容

后端已按 OpenAPI 实现岗位列表和岗位详情接口。列表支持分页、平台、方向、日期、技能名称、城市和标题关键词过滤；详情返回岗位基础信息、最新快照、技能列表和快照历史。

### 接收端答复

前端岗位列表页和详情页可以开始接后端联调。由于真实平台采集器尚未接入，当前数据库没有岗位数据时，列表会返回 `records=[]`、`total=0`；访问不存在的岗位详情会返回统一错误结构，`code=NOT_FOUND`。

### 最终结论

岗位接口已具备正式联调条件。后端不会返回示例岗位或假技能数据，前端需要按空状态和 `NOT_FOUND` 错误状态展示。

### 后续动作

后端下一步继续实现技能统计、看板、个人技能、学习推荐和学习路线接口。真实采集数据入库后，岗位接口会直接读取 `job_posting`、`job_posting_snapshot` 和 `job_skill` 表。

## 2026-07-08 10:28 - 后端技能排行和趋势接口首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `src/main/java/com/example/boss/controller/SkillController.java`
  - `web/src/views/skills/`

### 发起内容

后端已按 OpenAPI 实现技能排行榜和技能趋势接口。接口读取 `daily_skill_stat`，支持方向、平台、日期范围、分类和技能名称查询。技能排行会按日期范围聚合岗位数、提及数、平均置信度、平均薪资和趋势变化率。

### 接收端答复

前端技能排行页和技能趋势页可以开始接后端联调。统计任务尚未生成数据时，两个接口都会返回 `data=[]`，不会返回示例统计。

### 最终结论

技能接口已具备正式联调条件。前端需要按空状态展示无统计数据场景；真实统计任务写入 `daily_skill_stat` 后，接口会自动返回聚合结果。

### 后续动作

后端下一步继续实现看板、个人技能、学习推荐和学习路线接口；后续统计任务接入后需复用当前技能查询口径。

## 2026-07-08 10:36 - 后端看板接口首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `src/main/java/com/example/boss/controller/DashboardController.java`
  - `web/src/views/dashboard/DashboardView.vue`

### 发起内容

后端已按 OpenAPI 实现市场总览、平台对比和方向对比接口。接口从采集任务、岗位快照、技能统计和学习推荐表聚合数据，不返回示例统计。

### 接收端答复

前端看板页可以开始接后端联调。无市场数据时，数值类字段返回 0，`topSkills`、平台对比和方向对比返回空数组。由于 OpenAPI 将 `latestTaskStatus` 定义为必填，后端在没有任何采集任务时返回 `PENDING`。

### 最终结论

看板接口已具备正式联调条件。高优先级学习项数量暂按 `priorityScore >= 80` 统计；如果前端或产品后续需要不同阈值，必须先同步更新文档和后端实现。

### 后续动作

前端可联调 `/api/dashboard/overview`、`/api/dashboard/platform-comparison` 和 `/api/dashboard/direction-comparison`。后端下一步继续实现个人技能、学习推荐和学习路线接口。

## 2026-07-08 10:42 - 后端个人技能画像接口首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `src/main/java/com/example/boss/controller/PersonalSkillController.java`
  - `web/src/views/profile/PersonalSkillsView.vue`

### 发起内容

后端已按 OpenAPI 实现个人技能画像列表、创建、更新和删除接口。接口直接读写 `personal_skill_profile`，支持分类和关键词查询，技能等级按 0-5 校验，技能名称按规范化值去重。

### 接收端答复

前端个人技能画像页面可以开始接后端联调。当前 `skillId` 允许返回 `null`，因为后端尚未实现与 `skill_catalog` 的自动关联；前端已按 OpenAPI 将该字段视为 nullable。

### 最终结论

个人技能接口已具备正式联调条件。删除接口成功时返回 `data=true`，不存在的记录返回统一错误结构 `code=NOT_FOUND`。

### 后续动作

后端下一步继续实现学习推荐和 3 个月学习路线接口；后续如接入标准技能目录自动映射，需要同步更新后端实现说明和交互记录。

## 2026-07-08 10:48 - 前端复测岗位、技能、看板和个人技能接口

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/controller/JobController.java`
  - `src/main/java/com/example/boss/controller/SkillController.java`
  - `src/main/java/com/example/boss/controller/DashboardController.java`
  - `src/main/java/com/example/boss/controller/PersonalSkillController.java`
  - `web/src/views/jobs/`
  - `web/src/views/skills/`
  - `web/src/views/dashboard/DashboardView.vue`
  - `web/src/views/profile/PersonalSkillsView.vue`

### 发起内容

前端通过 `http://localhost:5173/api` Vite 代理复测已实现接口，确认当前服务下岗位、技能排行、看板和个人技能画像可以按 OpenAPI 响应。

### 接收端答复

当前后端服务返回结构符合既有契约：岗位列表无数据时返回空分页，岗位不存在时返回 `NOT_FOUND`；技能排行、看板和个人技能画像在空数据下返回稳定空结构或 0 值。

### 最终结论

岗位接口旧异常已确认为本地旧进程导致，当前无需后端代码修复。学习推荐和 3 个月学习路线接口仍未具备正式联调条件，继续等待后端实现。

### 后续动作

前端保留现有空状态和错误状态处理，继续跟进学习推荐与学习路线接口实现。每次联调前确认 1234 端口后端进程来源。

## 2026-07-08 10:55 - 后端修复 test profile/H2 运行配置

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `pom.xml`
  - `src/main/resources/application-test.yaml`
  - `src/test/resources/application-test.yaml`
  - `src/main/java/com/example/boss/controller/JobController.java`

### 发起内容

后端复查前端联调发现的 `/api/jobs` 和 `/api/jobs/{id}` 返回 `INTERNAL_ERROR` 问题。根因是 `spring-boot:run` 启动 `test` profile 时未加载原先位于 `src/test/resources` 的 H2 配置，服务可能实际使用默认 MySQL 数据源。

### 接收端答复

已将 `test` profile 的 H2 配置迁移到主资源目录，并将 H2 调整为 runtime 依赖，保证 `mvn spring-boot:run -Dspring-boot.run.profiles=test` 能直接使用 H2。

### 最终结论

岗位接口契约不变：无数据列表返回 `code=SUCCESS` 和真实空分页，不存在详情返回 `code=NOT_FOUND`。后端已用 `mvn -q test` 和真实 HTTP 调用验证。

### 后续动作

前端继续按现有空分页和 `NOT_FOUND` 处理；联调 test profile 时可直接使用 H2 后端服务。

## 2026-07-08 11:05 - 后端确认学习接口空状态和技能趋势候选口径

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/controller/LearningController.java`
  - `src/main/java/com/example/boss/service/impl/LearningRecommendationServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/LearningPlanServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/SkillQueryServiceImpl.java`
  - `docs/openapi.yaml`

### 发起内容

前端准备联调学习推荐和学习路线页面，并计划在技能趋势页复用 `/api/skills/ranking` 的结果作为 `/api/skills/trends` 的 `skillNames` 候选项。

### 接收端答复

后端确认学习推荐查询、推荐生成和学习路线查询在无统计或无生成结果时均返回 `SUCCESS` 与空数组，不伪造推荐或路线。后端确认技能排行和技能趋势均基于同一 `daily_skill_stat` 统计口径，趋势查询会将传入 `skillNames` 按小写和空格/连字符转下划线规则规范化后匹配 `normalized_name`。

### 最终结论

前端可以用相同 `directionId`、`platformId`、`startDate`、`endDate` 下的排行 `skillName` 作为趋势候选，并保留用户手动输入能力。注意 `skillNames` 必填且最多 5 个。

### 后续动作

前端切换到当前 test profile 后端后继续通过 Vite 代理联调；若后续需要支持更多候选数量或按 `normalizedName` 直接查询，应先同步更新 OpenAPI 和后端实现。

## 2026-07-08 10:59 - 后端学习推荐和学习路线接口首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/TECHNICAL_PRODUCT_SPEC.md`
  - `src/main/java/com/example/boss/controller/LearningController.java`
  - `src/main/java/com/example/boss/service/impl/LearningRecommendationServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/LearningPlanServiceImpl.java`
  - `web/src/views/learning/`

### 发起内容

后端已按 OpenAPI 实现 `GET /api/learning/recommendations`、`POST /api/learning/recommendations/generate` 和 `GET /api/learning/plan`。生成接口读取 `daily_skill_stat` 和 `personal_skill_profile`，按技术说明中的五项规则分计算 `priorityScore`，并写入 `learning_recommendation` 与 `learning_plan_item`。

### 接收端答复

前端可按既有生成类型开始联调。无统计数据时三个接口返回 `code=SUCCESS` 和 `data=[]`；有统计数据时推荐按 `priorityScore desc` 返回。当前 AI 客户端未接入，`aiExplanation` 先返回确定性规则说明，不参与排序。

### 最终结论

学习推荐和学习路线接口已具备正式联调条件。后端不会返回示例推荐或示例路线；排序由规则评分决定，前端只负责展示返回结果。

### 后续动作

前端联调学习优先级和 3 个月学习路线页面；如果发现页面需要新增字段、状态或筛选条件，先写入 `docs/PROJECT_MEMORY.md` 的跨端请求区，再同步修改 OpenAPI 和实现。

## 2026-07-08 11:10 - 后端技能统计聚合服务首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/TECHNICAL_PRODUCT_SPEC.md`
  - `src/main/java/com/example/boss/service/SkillStatisticService.java`
  - `src/main/java/com/example/boss/service/impl/SkillStatisticServiceImpl.java`
  - `src/main/java/com/example/boss/repository/SkillRepository.java`
  - `web/src/views/skills/`
  - `web/src/views/dashboard/DashboardView.vue`

### 发起内容

后端已实现技能统计聚合服务。服务从 `job_posting_snapshot`、`job_posting` 和 `job_skill` 读取真实数据，按 `stat_date + direction_id + platform_id` 覆盖写入 `daily_skill_stat`。统计口径包括去重岗位数、提及次数、平均置信度、平均薪资和排名。

### 接收端答复

前端无需修改 OpenAPI 生成类型或接口调用方式。统计数据未生成时仍返回空数组；统计生成后，`/api/skills/ranking`、`/api/skills/trends`、看板和学习推荐接口会读取真实 `daily_skill_stat`。

### 最终结论

接口契约不变。技能页和看板页继续按已有空状态和真实数据状态展示即可。

### 后续动作

后端后续继续补齐技能提取任务和定时调度；前端在联调真实数据时如发现图表展示或字段不足，再通过 `docs/PROJECT_MEMORY.md` 跨端请求区提出。

## 2026-07-08 11:30 - 前端联调学习推荐和学习路线空状态

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/controller/LearningController.java`
  - `web/src/views/learning/LearningRecommendationsView.vue`
  - `web/src/views/learning/LearningPlanView.vue`
  - `web/src/views/dashboard/DashboardView.vue`

### 发起内容

前端将 `localhost:1234` 切到当前后端 `test` profile 后，通过 `http://localhost:5173/api` Vite 代理联调学习推荐和 3 个月学习路线接口。前端同时向后端模型同步确认：无统计数据时学习推荐查询、生成和路线查询均应返回 `code=SUCCESS` 和 `data=[]`，不伪造推荐或路线。

### 接收端答复

后端此前已在“后端学习推荐和学习路线接口首版落地”记录中确认该契约：无统计数据返回空数组，生成接口读取真实 `daily_skill_stat` 和 `personal_skill_profile`，排序由规则评分决定，当前解释文案为确定性规则说明。

### 最终结论

学习推荐和学习路线页面可按现有 OpenAPI 生成类型联调。前端修正了生成接口返回空数组时的提示：展示“当前范围内没有技能统计数据，未生成学习推荐”，避免误导为已生成有效推荐。

### 后续动作

后端接入真实采集、技能提取和统计调度后，前端继续验证学习推荐列表、规则分数和 3 个月路线的真实数据展示；如字段不足，再通过跨端请求区提出。

## 2026-07-08 11:21 - 后端技能提取服务首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/TECHNICAL_PRODUCT_SPEC.md`
  - `src/main/java/com/example/boss/client/LlmClient.java`
  - `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`
  - `src/main/java/com/example/boss/service/SkillExtractionService.java`
  - `src/main/java/com/example/boss/service/impl/SkillExtractionServiceImpl.java`
  - `src/main/java/com/example/boss/repository/SkillExtractionRepository.java`
  - `web/src/views/jobs/`
  - `web/src/views/skills/`

### 发起内容

后端已实现岗位快照技能提取服务。服务按岗位标题、公司、城市、薪资、岗位描述和方向名称构造 LLM 输入，调用 OpenAI 兼容 Chat Completions 客户端，解析结构化 JSON 后写入 `job_skill`，并记录 `skill_extraction_task` 状态。

### 接收端答复

前端无需修改接口字段或调用方式。该能力属于后端内部数据生产链路：岗位详情页后续能读到 `job_skill`，技能排行、看板和学习推荐会在统计任务写入 `daily_skill_stat` 后出现真实数据。

### 最终结论

接口契约不变。未配置 `LLM_BASE_URL` 或 `LLM_API_KEY` 时，技能提取任务会标记 `FAILED` 并记录原因，不会写入假技能。相同 `input_hash` 已成功提取时后端复用结果，避免重复调用 LLM。

### 后续动作

后端继续补技能提取定时调度和真实 LLM 环境联调；前端继续按空状态和真实数据状态展示。

## 2026-07-08 11:28 - 后端技能提取和统计调度首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/TECHNICAL_PRODUCT_SPEC.md`
  - `src/main/java/com/example/boss/BossApplication.java`
  - `src/main/java/com/example/boss/scheduler/SkillExtractionScheduler.java`
  - `src/main/java/com/example/boss/scheduler/SkillStatisticScheduler.java`
  - `src/main/resources/application.yaml`
  - `web/src/views/skills/`
  - `web/src/views/dashboard/DashboardView.vue`
  - `web/src/views/learning/`

### 发起内容

后端已启用 Spring Scheduling，并实现两个调度器：`SkillExtractionScheduler` 默认每 10 分钟处理最近岗位快照候选，调用技能提取服务生成 `job_skill`；`SkillStatisticScheduler` 默认每天 22:00 按方向和平台生成当天 `daily_skill_stat`。

### 接收端答复

前端无需修改 OpenAPI 生成类型、接口路径或字段。调度运行前数据仍可能为空；调度成功写入统计后，技能排行、趋势、看板和学习推荐接口会自然返回真实数据。

### 最终结论

接口契约不变。新增环境变量仅影响后端调度：`SKILL_EXTRACTION_FIXED_DELAY_MS`、`SKILL_EXTRACTION_INITIAL_DELAY_MS`、`SKILL_EXTRACTION_BATCH_SIZE`、`SKILL_STATISTIC_DAILY_CRON`。

### 后续动作

后端继续接入真实 LLM 环境联调和多平台采集适配器；前端继续按真实空状态、错误状态和真实数据状态展示。

## 2026-07-08 11:51 - 前端请求确认技能趋势候选技能来源

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`
  - `web/src/views/skills/SkillTrendsView.vue`
  - `web/src/views/skills/SkillRankingView.vue`

### 发起内容

前端准备优化技能趋势页：在不改 OpenAPI 的前提下，复用现有 `GET /api/skills/ranking`，按当前 `directionId`、`platformId`、`startDate`、`endDate` 拉取排行结果，作为 `GET /api/skills/trends` 的 `skillNames` 候选项；用户仍可手动输入技能名。

前端请求后端确认：排行和趋势在相同方向、平台、日期范围下是否可以共享 `skillName` 作为查询键；如果有口径风险或建议，请指出。

### 接收端答复

后端确认技能趋势候选用法符合当前后端口径：

- `/api/skills/ranking` 和 `/api/skills/trends` 都读取 `daily_skill_stat`。
- 相同 `directionId`、`platformId`、`startDate`、`endDate` 下，排行结果的 `skillName` 可以作为趋势接口 `skillNames` 候选。
- 趋势接口会将传入名称按后端规则规范化：trim、小写、空格和连字符转 `_`，再匹配 `normalized_name`。

后端建议前端默认候选取排行前 5 个；如果后续需要更稳定的内部查询键，长期可考虑改为使用 `normalizedName`，但这需要先同步 OpenAPI 和后端实现。

### 最终结论

前端可以复用同范围技能排行的 `skillName` 作为技能趋势候选，并保留手动输入能力。当前实现不新增接口字段或修改后端契约。

### 后续动作

前端按后端建议将默认自动选择数量调整为排行前 5 个，并继续使用 OpenAPI 已定义的 `skillName` 参数。

## 2026-07-08 12:03 - 后端多平台采集适配器骨架落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/TECHNICAL_PRODUCT_SPEC.md`
  - `src/main/java/com/example/boss/collector/`
  - `src/main/java/com/example/boss/domain/CollectionContext.java`
  - `src/main/java/com/example/boss/domain/CollectionResult.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

后端已接入统一 `JobPlatformCollector` 接口、采集器注册表、采集上下文/结果对象，以及 BOSS 直聘、智联招聘、51job、猎聘、拉勾、脉脉招聘 6 个平台采集器骨架。采集任务服务现在按平台 code 从注册表获取采集器并执行。

### 接收端答复

前端无需修改接口字段、状态枚举或调用方式。当前 6 个采集器仍会返回 `WAITING_MANUAL`、`LOGIN_REQUIRED` 和 `manualActionHint`，用于提示用户人工处理登录态、验证码或访问限制。

### 最终结论

接口契约不变。后端不会绕过平台风控、不会保存账号密码、不会伪造岗位数据。真实岗位数据只有在后续平台页面采集、解析和快照落库完成后才会出现在岗位、技能、看板和学习推荐接口中。

### 后续动作

后端继续实现真实平台采集、授权登录态复用、岗位结果解析和岗位快照落库；前端继续按 `WAITING_MANUAL` 空状态和真实数据状态展示。

## 2026-07-08 12:17 - 后端采集结果落库链路落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `src/main/java/com/example/boss/service/CollectedJobPersistenceService.java`
  - `src/main/java/com/example/boss/service/impl/CollectedJobPersistenceServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/main/java/com/example/boss/service/SkillExtractionService.java`
  - `web/src/views/jobs/`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

后端已完成采集结果落库链路。平台采集器返回 `SUCCESS` 和真实 `CollectedJobItem` 后，采集任务服务会写入 `job_posting` 和 `job_posting_snapshot`，并为新快照创建待处理技能提取任务。岗位去重口径为 `platform_id + platform_job_id`，快照幂等口径为 `job_id + snapshot_date + content_hash`。

### 接收端答复

前端无需修改接口字段、路径或状态枚举。采集器仍返回 `WAITING_MANUAL` 时继续展示人工处理状态；采集器返回成功并落库后，现有 `/api/jobs` 和 `/api/jobs/{id}` 会自然返回真实岗位数据。

### 最终结论

接口契约不变。后端不会伪造岗位数据；岗位列表和详情只展示真实采集器返回并成功入库的数据。技能排行、看板和学习推荐仍需等待技能提取与统计任务产出真实 `job_skill` 和 `daily_skill_stat`。

### 后续动作

后端继续实现各平台真实页面采集、授权登录态复用和岗位结果解析；前端继续保持空状态、人工处理状态和真实数据状态三类展示。

## 2026-07-08 13:14 - 后端每日采集调度首版落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `src/main/java/com/example/boss/scheduler/CollectionScheduler.java`
  - `src/main/java/com/example/boss/service/CollectionTaskService.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/main/resources/application.yaml`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

后端已实现 `CollectionScheduler`。默认每天 08:00 按当前启用的平台、方向和搜索条件创建并执行采集任务，任务头 `triggerType=SCHEDULED`，执行链路复用已有采集任务状态机、平台采集器和采集结果落库逻辑。

### 接收端答复

前端无需修改 OpenAPI 类型、接口路径或字段。定时任务会出现在现有采集任务列表和详情中，按已有 `triggerType`、`status`、`manualActionHint` 展示即可。

### 最终结论

接口契约不变。新增后端配置可通过环境变量覆盖：`COLLECTOR_DAILY_CRON`、`COLLECTOR_TARGET_LIMIT`、`COLLECTOR_HEADLESS`。真实平台解析未接入前，定时任务仍可能进入 `WAITING_MANUAL`。

### 后续动作

后端继续实现真实平台页面采集和岗位结果解析；前端继续使用现有采集任务页面展示手动任务和定时任务。

## 2026-07-08 13:35 - 后端授权浏览器真实采集基础落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/collector/impl/AuthorizedBrowserCollectorSupport.java`
  - `src/main/java/com/example/boss/collector/impl/*JobPlatformCollector.java`
  - `src/main/java/com/example/boss/config/CollectorProperties.java`
  - `src/main/resources/application.yaml`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/TECHNICAL_PRODUCT_SPEC.md`

### 发起内容

后端已为 BOSS 直聘、智联招聘、51job、猎聘、拉勾和脉脉招聘 6 个平台接入授权浏览器采集基础。采集器通过 Playwright 复用本机已授权浏览器 profile，默认 `COLLECTOR_REAL_ENABLED=false`，不会访问外部招聘平台。

### 接收端答复

前端无需修改接口字段、枚举或页面调用方式。真实采集未启用、缺少授权会话目录，或平台出现登录、验证码、安全验证、访问限制时，后端仍通过现有采集任务详情返回 `WAITING_MANUAL`、`manualActionHint` 和已有 `failureType`。

### 最终结论

接口契约不变。启用真实采集必须配置 `COLLECTOR_REAL_ENABLED=true` 和 `COLLECTOR_USER_DATA_DIR`；系统不保存平台账号密码，不绕过登录、验证码或风控。

### 后续动作

后端继续在真实授权会话下校准各平台页面选择器和岗位字段解析；前端继续按现有人工处理、失败和成功状态展示采集任务。

## 2026-07-08 13:47 - 后端 OpenAPI 契约测试落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/test/java/com/example/boss/OpenApiContractTests.java`
  - `docs/openapi.yaml`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`

### 发起内容

后端新增 OpenAPI 契约测试。测试会解析 `docs/openapi.yaml`，同时扫描 `controller` 包的 Spring MVC 映射，校验 OpenAPI 路径和 HTTP 方法与实际 Controller 完全一致，并校验每个 operation 都提供 200 `application/json` schema。

### 接收端答复

前端无需修改接口调用、生成类型或页面逻辑。后续后端新增、删除或修改接口路径时，必须同步 `docs/openapi.yaml`，否则 `mvn test` 会失败。

### 最终结论

接口契约不变。`docs/openapi.yaml` 继续作为前后端唯一接口事实源，后端测试已提供自动护栏，降低前后端并行开发时的契约漂移风险。

### 后续动作

前端继续使用 OpenAPI 生成类型。后端后续新增字段、路径、状态或枚举时，先更新 OpenAPI 和相关文档，再实现 Controller 并通过契约测试。

## 2026-07-08 13:58 - 后端个人技能标准目录自动关联落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/PersonalSkillServiceImpl.java`
  - `src/main/java/com/example/boss/repository/PersonalSkillRepository.java`
  - `src/test/java/com/example/boss/BossApplicationTests.java`
  - `docs/FRONTEND_SPEC.md`
  - `docs/openapi.yaml`

### 发起内容

后端已实现个人技能与标准技能目录的自动关联。创建或更新个人技能时，后端按技能名称规范化值和分类匹配启用的 `skill_catalog`；命中时写入并返回 `skillId`，未命中时返回 `skillId=null`。

### 接收端答复

前端无需修改请求结构、接口路径或 OpenAPI 生成类型。`skillId` 本来就是 OpenAPI 中的可空字段；前端当前可以继续不展示该字段，也可以在后续需要时用于标准技能追踪。

### 最终结论

接口契约不变。`skillId` 的返回语义从“暂时可空”更新为“命中标准技能目录时返回目录 ID，未命中时返回 null”。更新技能名称或分类后，后端会重新计算目录关联，不保留旧关联。

### 后续动作

前端保留现有页面即可。若后续要展示标准技能标识、过滤标准技能或基于目录补全技能名称，需要先通过跨端请求区提出并同步 OpenAPI 与前端规格。

## 2026-07-08 14:16 - 后端参数校验兜底增强落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/handler/GlobalExceptionHandler.java`
  - `src/test/java/com/example/boss/BossApplicationTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/openapi.yaml`

### 发起内容

后端已补齐参数校验和绑定异常兜底。分页越界、日期范围倒置、必填方向缺失、技能趋势名称为空或超过 5 个、个人技能等级越界、路径变量类型错误和模型绑定失败，都会统一返回 HTTP 200 + `VALIDATION_FAILED` 响应包。

### 接收端答复

前端无需修改接口路径、请求字段或 OpenAPI 生成类型。前端继续保留本地表单和查询参数校验；当用户绕过前端校验或 URL 参数异常时，可按现有错误处理逻辑展示后端 `VALIDATION_FAILED` 信息。

### 最终结论

接口契约结构不变，错误行为更稳定。后端已新增 HTTP 集成测试覆盖主要无效参数场景，后续新增接口也应遵守 `docs/BACKEND_IMPLEMENTATION_SPEC.md` 的校验规则。

### 后续动作

前端如发现某个页面需要更细的错误文案映射，先在跨端请求区提出；后端再评估是否补充更明确的校验消息或 OpenAPI 说明。

## 2026-07-08 14:40 - 后端薪资解析口径和测试补齐

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/collector/SalaryParser.java`
  - `src/main/java/com/example/boss/collector/impl/AuthorizedBrowserCollectorSupport.java`
  - `src/test/java/com/example/boss/collector/SalaryParserTests.java`
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/FRONTEND_SPEC.md`

### 发起内容

后端已将薪资解析从授权浏览器采集支持类中抽出为 `SalaryParser`，并明确岗位薪资字段语义：`salaryText` 是平台原始薪资文本；`salaryMin` 和 `salaryMax` 是解析后的人民币月薪金额。当前支持 `25-35K`、`20K-30K·13薪`、`1.5-2万/月`、`15千-20千/月`、`30-60万/年` 等格式，无法解析时返回 `null`，不伪造薪资金额。

### 接收端答复

前端无需修改接口路径或字段名。OpenAPI 已补充字段说明，生成类型已同步注释；岗位列表如展示平台原文继续使用 `salaryText`，需要数值化薪资区间或平均薪资时使用 `salaryMin` / `salaryMax`。

### 最终结论

接口结构不变，字段语义更明确。薪资统计、看板平均薪资和学习推荐薪资信号均以解析后的人民币月薪金额为口径。

### 后续动作

真实平台联调时，如发现新的薪资文本格式，后端先补 `SalaryParserTests` 再扩展解析规则；前端不自行解析平台薪资文本。

## 2026-07-08 14:50 - 后端倒置薪资区间保护落地

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/collector/SalaryParser.java`
  - `src/test/java/com/example/boss/collector/SalaryParserTests.java`
  - `docs/DATABASE_SCHEMA.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已按数据库字段约束补齐倒置薪资区间保护。平台薪资文本解析后如果出现 `salaryMin > salaryMax`，例如 `35-25K`，解析结果会整体视为无效，`salaryMin` 和 `salaryMax` 都返回 `null`。

### 接收端答复

前端无需增加倒置区间修正逻辑，也不要自行解析或交换薪资上下限。展示岗位薪资原文仍使用 `salaryText`；展示数值化薪资时若解析字段为 `null`，继续按空值兜底展示。

### 最终结论

接口结构不变。薪资统计、看板平均薪资和学习推荐薪资信号不会被倒置薪资区间污染。

### 后续动作

真实平台联调时如发现新型异常薪资文本，后端先补薪资解析单测，再扩展 `SalaryParser`。

## 2026-07-08 15:05 - 后端采集任务状态汇总规则显式化和测试补齐

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/CollectionTaskStatusAggregator.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/test/java/com/example/boss/domain/CollectionTaskStatusAggregatorTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将采集任务状态汇总逻辑从 `CollectionTaskServiceImpl` 抽出为 `CollectionTaskStatusAggregator`，并补齐空明细、取消、运行中优先级、全部成功、部分成功、等待人工处理、待处理、失败和终态规则的单元测试。

### 接收端答复

前端无需修改接口路径、字段名、`TaskStatus` 枚举或按钮展示条件。采集任务列表和详情继续按现有状态文案、颜色和“继续/取消”按钮规则展示。

### 最终结论

接口契约结构不变，本次属于后端领域规则可测试化和回归保护增强。后续如果状态枚举或按钮条件发生变化，必须先同步 `docs/openapi.yaml`、`docs/FRONTEND_SPEC.md` 和本交互日志。

### 后续动作

前端如发现某个任务状态展示和后端返回不一致，先记录具体 `taskId`、状态和明细状态组合；后端再按组合补充聚合器测试。

## 2026-07-08 15:15 - 后端学习推荐评分规则显式化和测试补齐

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/LearningRecommendationScorer.java`
  - `src/main/java/com/example/boss/domain/LearningRecommendationScoreInput.java`
  - `src/main/java/com/example/boss/domain/LearningRecommendationScore.java`
  - `src/main/java/com/example/boss/service/impl/LearningRecommendationServiceImpl.java`
  - `src/test/java/com/example/boss/domain/LearningRecommendationScorerTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将学习推荐评分规则从 `LearningRecommendationServiceImpl` 抽出为 `LearningRecommendationScorer`，覆盖市场热度、趋势增长、个人差距、薪资信号、基础能力权重和总分加权公式。新增单元测试覆盖权重计算、缺失信号、基础能力、市场排名目标等级和分数封顶边界。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。学习推荐页面继续展示后端返回的 `priorityScore`、各子分、`evidenceSummary` 和 `aiExplanation`，不要在前端重算推荐顺序。

### 最终结论

接口契约结构不变，本次属于后端评分规则可测试化和回归保护增强。推荐排序仍由后端规则评分决定，AI 不参与排序决策。

### 后续动作

如果前端后续需要展示更细的评分解释，先提出需要的字段和页面位置；后端再评估是否扩展 OpenAPI，而不是让前端自行推导分数。

## 2026-07-08 15:35 - 后端技能统计聚合规则显式化和测试补齐

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/SkillStatisticAggregator.java`
  - `src/main/java/com/example/boss/service/impl/SkillStatisticServiceImpl.java`
  - `src/test/java/com/example/boss/domain/SkillStatisticAggregatorTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将技能统计聚合规则从 `SkillStatisticServiceImpl` 抽出为 `SkillStatisticAggregator`。新增单元测试覆盖唯一岗位计数、技能提及次数、置信度平均、薪资按岗位去重平均、孤儿技能数据跳过，以及按岗位数、提及数、规范化名称排序生成排名。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。技能排行榜、技能趋势、看板和学习推荐继续消费后端返回的 `daily_skill_stat` 聚合结果，不在前端重新聚合岗位技能明细。

### 最终结论

接口契约结构不变，本次属于后端统计规则可测试化和回归保护增强。统计结果仍来自真实入库的岗位快照和 `job_skill`，不会生成示例统计。

### 后续动作

如果前端发现排行榜、趋势或看板统计和原始岗位明细不一致，先记录方向、平台、日期范围和技能名；后端再按该组合补充聚合器测试或修正统计规则。

## 2026-07-08 15:55 - 后端平台访问阻断检测规则显式化和测试补齐

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/PlatformAccessBlockDetector.java`
  - `src/main/java/com/example/boss/domain/PlatformAccessBlock.java`
  - `src/main/java/com/example/boss/collector/impl/AuthorizedBrowserCollectorSupport.java`
  - `src/test/java/com/example/boss/domain/PlatformAccessBlockDetectorTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将授权浏览器真实采集中的登录、验证码、安全验证、人机验证、访问频繁、403、访问受限和风控检测抽出为 `PlatformAccessBlockDetector`。检测到这些页面内容时，采集器仍会停止自动采集并返回人工处理结果，不绕过平台登录、验证码或风控。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或状态展示逻辑。采集任务列表和详情继续按现有 `WAITING_MANUAL`、`LOGIN_REQUIRED`、`CAPTCHA_REQUIRED`、`ACCESS_LIMITED`、`manualActionHint` 展示人工处理提示。

### 最终结论

接口契约结构不变，本次属于真实平台采集安全边界可测试化和回归保护增强。默认未启用真实采集时仍不访问外部招聘平台。

### 后续动作

真实平台联调时如发现新的登录、验证码或风控页面文案，后端先补 `PlatformAccessBlockDetectorTests`，再扩展检测规则；前端只需继续展示后端返回的失败类型和人工处理提示。

## 2026-07-08 16:20 - 后端 LLM 技能提取 JSON 解析增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/client/LlmJsonContentExtractor.java`
  - `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`
  - `src/test/java/com/example/boss/client/LlmJsonContentExtractorTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将 LLM 技能提取响应中的 JSON 内容定位逻辑抽出为 `LlmJsonContentExtractor`，支持纯 JSON、Markdown 代码块、前后夹杂说明文字等真实模型常见返回格式。解析器只接受带顶层 `skills` 数组的结构化结果；无法解析或结构不符合时继续按 `LLM_CALL_FAILED` 处理，不写入假技能。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。岗位详情技能提取结果仍继续展示后端返回的 `skillName`、`normalizedName`、`category`、`confidence`、`evidence` 和 `source`。

### 最终结论

接口契约和库表结构不变，本次属于后端真实 LLM 接入稳定性增强。技能数据仍来自真实 LLM 结构化响应或同输入哈希缓存，不会生成示例技能。

### 后续动作

真实 LLM 联调时如发现新的响应包装格式，后端先补 `LlmJsonContentExtractorTests`，再扩展解析规则；前端只需继续消费现有契约字段。

## 2026-07-08 16:45 - 后端采集结果落库脏数据隔离

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/CollectedJobPersistenceServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/CollectedJobPersistenceServiceImplTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐采集结果落库时的单条脏数据隔离。同一批平台采集结果中，如果某条岗位缺少 `platformJobId`、`title`、`companyName`、`detailUrl` 等必填字段，后端会跳过该条并记录日志，其它有效岗位继续写入 `job_posting`、`job_posting_snapshot` 并排队技能提取。数据库异常、内部异常或非校验异常仍会让本次保存失败，不会被静默吞掉。

### 接收端答复

前端无需修改接口路径、字段名或 OpenAPI 类型。采集任务列表和详情继续展示现有 `fetchedCount` 与 `savedCount`；真实平台页面解析不稳定时，`savedCount` 可能小于 `fetchedCount`，表示部分平台原始岗位未满足后端入库必填字段要求。

### 最终结论

接口契约和库表结构不变，本次属于真实采集数据质量边界增强。后端仍不伪造岗位数据，只有满足必填字段的真实岗位会进入后续技能提取和统计链路。

### 后续动作

如果前端需要对 `savedCount < fetchedCount` 展示更明确的解释，需要先提出页面位置和文案需求；后端再评估是否扩展任务明细字段，而不是前端自行推断跳过原因。

## 2026-07-08 16:50 - 后端采集运行计数非负兜底

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/CollectionRunMetricSanitizer.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/test/java/com/example/boss/domain/CollectionRunMetricSanitizerTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将采集运行计数字段兜底规则抽出为 `CollectionRunMetricSanitizer`。采集器返回的 `pageCount`、`fetchedCount` 以及任务汇总计数在写入或汇总前会把 `null` 和负数归零，避免真实平台解析或采集器异常结果污染采集任务页面统计。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面逻辑。采集任务列表和详情继续展示现有 `pageCount`、`fetchedCount`、`savedCount`、`totalFetched` 和 `totalSaved` 字段；后端保证这些计数字段不会因采集器返回负数而出现负值。

### 最终结论

接口契约和库表结构不变，本次属于后端计数字段展示安全兜底。真实采集数据仍按原链路入库，不新增示例数据。

### 后续动作

如果前端在联调中仍看到负数计数字段，记录接口路径、任务 ID 和响应片段；后端按该数据补充回归测试。

## 2026-07-08 17:00 - 后端 LLM 技能提取结果清洗增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/SkillExtractionResultSanitizer.java`
  - `src/main/java/com/example/boss/domain/SanitizedExtractedSkill.java`
  - `src/main/java/com/example/boss/service/impl/SkillExtractionServiceImpl.java`
  - `src/test/java/com/example/boss/domain/SkillExtractionResultSanitizerTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将 LLM 技能提取结果落库前清洗规则抽出为 `SkillExtractionResultSanitizer`。真实 LLM 返回的技能项在写入 `job_skill` 前会跳过空技能名和缺失分类项，按规范化名称去重，按数据库字段长度截断技能名、规范化名和证据文本，并将置信度限制在 0-1 的 4 位小数。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。岗位详情技能提取结果继续展示后端返回的 `skillName`、`normalizedName`、`category`、`confidence`、`evidence` 和 `source`。

### 最终结论

接口契约和库表结构不变，本次属于后端真实 LLM 数据质量边界增强。后端仍不生成假技能，只保存通过结构化解析和清洗后的真实技能项。

### 后续动作

真实 LLM 联调时如发现新的异常技能项形态，后端先补 `SkillExtractionResultSanitizerTests`，再扩展清洗规则；前端只需继续消费现有契约字段。

## 2026-07-08 17:15 - 后端 LLM 技能提取响应容错解析增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/client/LlmSkillExtractionResponseParser.java`
  - `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`
  - `src/test/java/com/example/boss/client/LlmSkillExtractionResponseParserTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已将 LLM 技能提取 JSON 到领域对象的解析逻辑抽出为 `LlmSkillExtractionResponseParser`。真实模型返回 `category` 为 `Backend`、`DATABASE` 等大小写不完全匹配时可正常解析；个别技能项出现无效分类或非数字置信度时，不再让整次响应失败，而是交由后续清洗组件跳过不可落库项或按空值处理。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。岗位详情技能提取结果仍只展示后端成功写入 `job_skill` 的合法技能项。

### 最终结论

接口契约和库表结构不变，本次属于后端真实 LLM 响应容错增强。后端仍不生成假技能，无法满足落库约束的技能项不会进入统计和推荐链路。

### 后续动作

真实 LLM 联调时如发现新的分类写法或异常字段形态，后端先补 `LlmSkillExtractionResponseParserTests` 或 `SkillExtractionResultSanitizerTests`，再扩展解析/清洗规则；前端继续消费现有契约字段。

## 2026-07-08 17:25 - 后端失败技能提取任务重新排队增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/SkillExtractionServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/SkillExtractionServiceImplTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐同一岗位快照的失败技能提取任务重新排队逻辑。已存在非 `SUCCESS` 的 `skill_extraction_task` 时，重新排队会将任务重置为 `PENDING`，更新 `inputHash`，清空旧错误、开始时间和结束时间，便于修复 LLM 配置或响应解析问题后再次执行。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。岗位详情仍只展示成功写入 `job_skill` 的技能项；失败任务重试属于后端内部任务恢复能力。

### 最终结论

接口契约和库表结构不变。已 `SUCCESS` 的技能提取任务继续保持复用，不会被重复排队或覆盖；失败或中断任务可以重新进入调度处理链路。

### 后续动作

真实 LLM 环境联调时，如果前端发现岗位长期无技能结果，应记录岗位 ID、快照 ID 和时间窗口；后端优先检查对应 `skill_extraction_task` 的状态、错误原因和是否已重新排队。

## 2026-07-08 17:35 - 后端技能提取调度候选过滤增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/mapper/JobPostingSnapshotMapper.java`
  - `src/main/java/com/example/boss/repository/SkillExtractionRepository.java`
  - `src/main/java/com/example/boss/service/SkillExtractionService.java`
  - `src/main/java/com/example/boss/service/impl/SkillExtractionServiceImpl.java`
  - `src/main/java/com/example/boss/scheduler/SkillExtractionScheduler.java`
  - `src/test/java/com/example/boss/BossApplicationTests.java`
  - `src/test/java/com/example/boss/service/impl/SkillExtractionServiceImplTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已调整技能提取调度候选查询。调度器不再直接按最近快照取批次，而是通过 `SkillExtractionService` 查询当前 LLM 模型和提示词版本下未成功的快照；已 `SUCCESS` 的最近快照不会继续占用批次，避免更早的待提取快照长期无法被处理。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。岗位详情、技能排行、趋势、看板和学习推荐仍消费既有字段；本次只提高后端 `job_skill` 产出链路的调度覆盖率。

### 最终结论

接口契约和库表结构不变。完整后端测试已通过，当前 Surefire 统计为 72 个测试、0 失败、0 错误、0 跳过。

### 后续动作

真实 LLM 接入后继续观察 `skill_extraction_task` 是否存在长期 `PENDING` 或 `FAILED` 堆积；如果存在，再补充批次分页、冷却时间或后台运维入口。

## 2026-07-08 17:40 - 后端 OpenAI 兼容 LLM 客户端重试测试补齐

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`
  - `src/test/java/com/example/boss/client/OpenAiCompatibleLlmClientTests.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端新增 `OpenAiCompatibleLlmClientTests`，通过本地 HTTP Server 验证 OpenAI 兼容 LLM 客户端的调用级重试行为：第一次 HTTP 失败、第二次成功时可以解析技能结果；连续失败时只执行初始调用加 1 次重试，并抛出统一业务异常。

### 接收端答复

前端无需修改接口路径、字段名、OpenAPI 类型或页面展示逻辑。本次只补齐后端 AI 客户端边界测试，确保真实 LLM 接入前“失败重试 1 次”的规格有自动化验证。

### 最终结论

接口契约和库表结构不变。完整后端测试已通过，当前 Surefire 统计为 74 个测试、0 失败、0 错误、0 跳过。

### 后续动作

真实 LLM 联调时如出现非 HTTP 失败、限流响应或异常响应结构，再优先补充 `OpenAiCompatibleLlmClientTests` 或解析器测试，然后调整客户端逻辑。

## 2026-07-08 17:45 - 后端请求体错误统一校验响应

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/handler/GlobalExceptionHandler.java`
  - `src/test/java/com/example/boss/BossApplicationTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐 `HttpMessageNotReadableException` 处理。请求体缺失、空请求体或 JSON 格式错误会统一返回 HTTP 200 + `code=VALIDATION_FAILED`，错误消息为“请求体不能为空或格式错误”，不再落入兜底 `INTERNAL_ERROR`。

### 接收端答复

前端无需修改接口路径、字段名或 OpenAPI 生成类型。现有错误提示逻辑只要按统一响应包展示 `code` 和 `message` 即可；本地表单校验仍保留。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于错误响应契约边界增强，完整后端测试已通过，当前 Surefire 统计为 74 个测试、0 失败、0 错误、0 跳过。

### 后续动作

如果后续发现其它 Spring MVC 参数解析异常仍落入 `INTERNAL_ERROR`，后端继续在 `GlobalExceptionHandler` 中补统一处理，并增加 HTTP 回归测试。

## 2026-07-08 17:50 - 后端采集任务创建前置配置保护

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐采集任务创建前置配置保护。创建手动或定时采集任务时，如果系统没有任何启用招聘平台，或没有任何启用岗位方向，会直接返回 `VALIDATION_FAILED`，不会再创建没有采集明细的失败任务。

### 接收端答复

前端无需修改接口路径、字段名或 OpenAPI 生成类型。创建任务失败时继续按统一错误响应展示 `message`；平台/方向字典为空时，前端已有加载态和空状态保护仍然有效。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于采集任务前置配置边界增强，完整后端测试已通过，当前 Surefire 统计为 76 个测试、0 失败、0 错误、0 跳过。

### 后续动作

如果后续支持后台启停平台或方向，前端在启停后继续刷新字典；后端继续保证无可执行采集范围时不创建空任务。

## 2026-07-08 17:55 - 采集任务创建请求文档对齐 OpenAPI

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `src/test/java/com/example/boss/BossApplicationTests.java`
  - `web/src/views/collection/CollectionTasksView.vue`
  - `web/src/views/dashboard/DashboardView.vue`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端核对发现 `docs/API.md` 曾将创建采集任务请求体的 `directionIds` 和 `platformIds` 标为非必填，但 OpenAPI、前端生成类型和后端 DTO 均要求它们为必填数组。已将 `docs/API.md` 对齐为必填数组，并补充 HTTP 回归测试：请求体 `{}` 漏传这两个字段时返回 `VALIDATION_FAILED`。

### 接收端答复

前端无需修改。当前采集任务页和看板页已经传入 `directionIds`、`platformIds`，并用空数组表示全部启用项，符合 OpenAPI 和后端行为。

### 最终结论

接口实际契约、OpenAPI、前端生成类型和后端实现不变；本次是 API 文档纠偏和回归测试补强。完整后端测试已通过，当前 Surefire 统计为 76 个测试、0 失败、0 错误、0 跳过。

### 后续动作

以后如果要允许省略 `directionIds` 或 `platformIds`，必须先修改 `docs/openapi.yaml`、前端生成类型和后端 DTO，再同步 `docs/API.md`。

## 2026-07-08 18:05 - 采集任务响应契约兜底增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐采集任务列表和详情响应的历史脏数据兜底。`totalFetched`、`totalSaved`、`pageCount`、`fetchedCount`、`savedCount` 在响应映射阶段遇到 `null` 或负数时返回 `0`，`manualActionHint` 遇到 `null` 时返回空字符串，保持 OpenAPI 必填字段稳定。

### 接收端答复

前端无需修改接口路径、字段名、枚举或生成类型。采集任务页继续按现有 `CollectionTaskDetail`、`CollectionTaskSummary`、`CollectionTaskRun` 字段展示即可，不需要额外为这些必填字段做 `null` 分支。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于响应契约稳定性增强，完整后端测试已通过，当前 Surefire 统计为 78 个测试、0 失败、0 错误、0 跳过。

### 后续动作

如果后续发现其它 OpenAPI 必填响应字段仍可能被历史数据污染为 `null`，后端继续在响应映射层补契约兜底并增加回归测试。

## 2026-07-09 09:56 - 采集任务必填字符串响应兜底增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端在上一轮计数字段和 `manualActionHint` 兜底基础上，继续补齐采集任务 OpenAPI 必填字符串字段的历史脏数据保护。`taskNo`、`platformName`、`directionName`、`keyword` 在响应映射阶段遇到 `null` 时返回空字符串，不向前端输出 `null`。

### 接收端答复

前端无需修改接口路径、字段名、枚举或生成类型。现有全局空文本展示规则可以继续处理空字符串显示，不需要新增额外兼容分支。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于响应契约稳定性增强，完整后端测试已通过，当前 Surefire 统计为 78 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后端继续按 OpenAPI 必填响应字段扫描其它模块；若发现类似历史数据污染风险，优先在响应映射层补测试和兜底，不要求前端绕过契约做额外防御。

## 2026-07-09 10:07 - 技能统计响应清洗增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/SkillStatResponseSanitizer.java`
  - `src/main/java/com/example/boss/service/impl/SkillQueryServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/DashboardServiceImpl.java`
  - `src/test/java/com/example/boss/domain/SkillStatResponseSanitizerTests.java`
  - `src/test/java/com/example/boss/service/impl/SkillQueryServiceImplTests.java`
  - `src/test/java/com/example/boss/service/impl/DashboardServiceImplTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐技能统计响应清洗。技能排行、技能趋势和看板读取 `daily_skill_stat` 时，会跳过缺少统计日期、技能名、规范化名或分类枚举非法的历史脏数据行；`jobCount`、`mentionCount` 按非负数返回，`avgConfidence` 限制在 0-1 区间。无有效统计行时仍返回真实空数组或 0，不生成示例技能。

### 接收端答复

前端无需修改接口路径、字段名、枚举或生成类型。继续按当前空状态、空文本和百分比展示规则处理即可；后端不会要求前端兼容非法分类或负数计数。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于统计响应契约稳定性增强，完整后端测试已通过，当前 Surefire 统计为 85 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后端继续扫描其它响应模块的历史数据污染风险；如果需要前端配合展示新字段或状态，再单独写入跨端请求区。

## 2026-07-09 10:16 - 岗位查询响应契约兜底增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/JobQueryServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/JobQueryServiceImplTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐岗位列表和岗位详情响应兜底。岗位、平台、方向和快照中的 OpenAPI 必填字符串字段遇到历史 `null` 时返回空字符串；列表中无有效快照时方向 ID 返回 `0`、方向名称返回空字符串；详情只使用具备 `snapshotDate` 和 `createdAt` 的有效快照，没有有效快照时返回 `NOT_FOUND`。岗位技能会跳过缺少技能名或分类非法的历史脏数据行，`confidence` 限制在 0-1。

### 接收端答复

前端无需修改接口路径、字段名、枚举或生成类型。岗位列表和详情继续按现有空文本展示规则、空状态和技能表格展示即可；后端不会要求前端兼容非法技能分类或超范围置信度。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于岗位响应契约稳定性增强，完整后端测试已通过，当前 Surefire 统计为 87 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后端继续扫描学习推荐、个人技能和学习路线响应的历史数据污染风险；如发现需要前端展示策略变化，再写入跨端请求区。

## 2026-07-09 10:40 - 学习与个人技能响应清洗增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/LearningResponseSanitizer.java`
  - `src/main/java/com/example/boss/service/impl/LearningRecommendationServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/LearningPlanServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/PersonalSkillServiceImpl.java`
  - `src/test/java/com/example/boss/domain/LearningResponseSanitizerTests.java`
  - `src/test/java/com/example/boss/service/impl/LearningRecommendationServiceImplTests.java`
  - `src/test/java/com/example/boss/service/impl/LearningPlanServiceImplTests.java`
  - `src/test/java/com/example/boss/service/impl/PersonalSkillServiceImplTests.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐个人技能画像、学习推荐和 3 个月学习路线的响应清洗。查询个人技能时会跳过缺少个人技能 ID、技能名称、规范化名称、合法分类或更新时间的历史脏数据行；查询学习推荐时会跳过缺少推荐 ID、方向 ID、技能名称、规范化名称、合法分类、统计日期或生成时间的历史脏数据行；查询学习路线时会跳过缺少计划项 ID、方向 ID、合法周次、技能名称、规范化名称、合法状态或计划日期的历史脏数据行。学习推荐生成前也会过滤无效 `daily_skill_stat` 行，不会基于无效统计生成推荐。

### 接收端答复

前端无需修改接口路径、字段名、枚举或生成类型。继续按现有空文本、空状态、分数和等级展示规则处理即可；后端会保证个人技能、学习推荐和学习路线不会输出非法分类、非法状态、越界分数或越界等级。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于响应契约稳定性增强，完整后端测试已通过，当前 Surefire 统计为 95 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后端继续按 OpenAPI 必填响应字段扫描其它模块；若发现需要新增字段、变更枚举或调整前端展示策略，再单独写入跨端请求区。

## 2026-07-09 11:05 - 基础字典与搜索条件响应清洗增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/ReferenceDataResponseSanitizer.java`
  - `src/main/java/com/example/boss/service/impl/PlatformServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/DirectionServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/SearchConditionServiceImpl.java`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐平台、岗位方向和搜索条件查询响应清洗。平台和方向行缺少 `id` 时跳过；文本字段缺失时返回空字符串；`enabled` 缺失时返回 `false`；`sortOrder` 缺失时返回 `0`。搜索条件行缺少 `id`、`directionId`、非空 `keyword`、合法 `cityScope` 或 `updatedAt` 时跳过，非法 `cityScope` 不会进入响应。

### 接收端答复

前端无需修改接口路径、字段名、枚举或 OpenAPI 生成类型。继续按现有空文本展示、字典加载态和表单校验规则处理即可；后端不会要求前端兼容非法 `cityScope` 或缺失必填字段的历史脏数据行。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于基础字典与搜索条件响应契约稳定性增强，完整后端测试已通过，当前 Surefire 统计为 101 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后端继续扫描看板任务状态、采集任务状态解析和 Repository 映射等剩余历史脏数据风险；如后续需要新增字段、变更枚举或调整前端展示策略，再单独写入跨端请求区。

## 2026-07-09 11:18 - 采集任务状态与字典映射脏数据兜底增强

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/domain/TaskStatusSanitizer.java`
  - `src/main/java/com/example/boss/domain/TriggerTypeSanitizer.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/DashboardServiceImpl.java`
  - `src/main/java/com/example/boss/repository/PlatformRepository.java`
  - `src/main/java/com/example/boss/repository/DirectionRepository.java`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端已补齐采集任务枚举和字典映射脏数据兜底。采集任务列表、详情、明细、状态汇总以及看板 `latestTaskStatus` 遇到历史 `null`、空白或非法任务状态时统一按已定义枚举 `FAILED` 返回；没有任何采集任务时看板仍返回 `PENDING`。采集任务 `triggerType` 缺失或非法时按 `MANUAL` 返回。平台、方向和搜索条件内部 ID 映射会跳过缺失 ID 的历史行，避免 `mapById()` 构建失败。

### 接收端答复

前端无需修改接口路径、字段名、状态枚举、触发类型枚举或 OpenAPI 生成类型。继续按现有 `FAILED` 状态文案、颜色、按钮展示条件、`MANUAL` 触发来源和看板状态展示逻辑处理即可；后端不会输出 OpenAPI 未定义的任务状态或触发类型。

### 最终结论

接口路径、字段、枚举和库表结构不变。本次属于后端响应契约稳定性增强，完整后端测试已通过，当前 Surefire 统计为 112 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后端继续扫描其它 `Collectors.toMap`、枚举解析和必填字段映射风险；如需要前端展示新增字段或调整状态策略，再单独写入跨端请求区。

## 2026-07-09 13:20 - 看板平台对比脏数据兜底测试修复

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `src/test/java/com/example/boss/service/impl/DashboardServiceImplTests.java`
  - `src/main/java/com/example/boss/service/impl/DashboardServiceImpl.java`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

上一轮采集任务状态与字典映射脏数据兜底增强后，`DashboardServiceImplTests#platformComparisonSkipsSnapshotsAndRunsMissingRequiredIds` 遗留一个失败：`platformComparison` 先经 `validSnapshots(...)` 丢弃缺 `jobId` 的快照，再由 `taskRunMap(...)` 收集 runIds，因此 `listTaskRunsByIds` 实际入参是过滤后的 `{101,103}`，而测试桩按 `{101,102,103}` 打桩，桩未命中返回空集导致断言失败。

### 接收端答复

前端无需修改接口路径、字段名、枚举或 OpenAPI 生成类型。看板平台对比行为不变：缺 `jobId` 的快照、缺 `id` 的运行、重复运行按首条保留、缺 `platformId` 的运行都会被跳过，只有可映射到平台的岗位计入 `jobCount`。

### 最终结论

仅修正测试桩入参使其与生产链路一致（`{101,102,103}` → `{101,103}`），生产代码逻辑未改。接口路径、字段、枚举和库表结构不变。完整后端测试已通过，当前 Surefire 统计为 117 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后端继续扫描其它响应模块的历史脏数据风险；真实统计数据入库后前端继续按现有看板空态与真实数据状态展示。

## 2026-07-09 15:45 - 系统设置页补齐 LLM API Key 前端配置

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/FRONTEND_SPEC.md`
  - `src/main/java/com/example/boss/dto/UpdateAppSettingsRequest.java`
  - `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/SettingsServiceImplTests.java`
  - `web/src/views/settings/SystemSettingsView.vue`
  - `web/src/plugins/element-plus.ts`

### 发起内容

用户指出“LLM 配置和采集配置外化到用户前端”尚未完成。后端确认原系统设置页已支持采集配置、LLM Base URL 和模型，但 LLM API Key 只能通过环境变量配置，未完成前端可操作配置闭环。

本次补齐 `PUT /api/settings` 的 `llmApiKey` 与 `clearLlmApiKey` 字段：用户可从前端设置新的 LLM API Key 或显式清空已保存 Key，后端写入 `app_setting` 并立即同步 `LlmRuntimeProperties`。`GET /api/settings` 仍不回显密钥明文，只返回 `llmApiKeyConfigured`。环境变量中的 `LLM_API_KEY` 不会自动种子写入数据库，只有用户通过前端显式设置或清空时才写入。

### 接收端答复

前端已更新系统设置页：新增 API Key 密码输入和清空开关，保存后清空本地输入状态；继续只展示 `llmApiKeyConfigured`。同时补齐 `ElDivider` 和 `ElInputNumber` 的 Element Plus 按需注册，避免系统设置页运行时组件未注册。

### 最终结论

接口契约新增请求字段，但响应不新增敏感字段、不回显 API Key。`npm run typecheck`、`npm run build`、升级权限下 `mvn -q test` 均通过；当前 Surefire 统计为 120 个测试、0 失败、0 错误、0 跳过。

### 后续动作

后续真实联调时，用户可在 `/settings/system` 配置采集开关、授权浏览器目录、LLM Base URL、模型和 API Key；如 LLM 调用失败，优先检查系统设置页配置状态和 `skill_extraction_task` 错误原因。

## 2026-07-09 16:30 - 后端新增 LLM 协议并请求前端重构系统设置页

- 发起端：后端模型
- 接收端：前端模型
- 状态：OPEN
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/config/LlmRuntimeProperties.java`
  - `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`

### 发起内容

用户指出当前系统设置页虽然把 LLM 配置和采集配置暴露到前端，但页面仍像工程字段表单，普通用户看不懂；同时 LLM 协议不能只支持 OpenAI 兼容方式，需要支持多种协议/厂商。

后端已新增 `llmProtocol` 配置字段，支持 `OPENAI_COMPATIBLE` 和 `OLLAMA`。`OPENAI_COMPATIBLE` 调用 `{llmBaseUrl}/chat/completions` 且要求 API Key；`OLLAMA` 调用 `{llmBaseUrl}/api/chat` 且不要求 API Key。

### 接收端答复

暂无前端实现答复。本轮按用户要求未修改前端实现，只更新正式前端规格，等待前端模型接手。

### 最终结论

前端需要重新生成 OpenAPI 类型，并按 `docs/FRONTEND_SPEC.md` 重构 `/settings/system`：用 DeepSeek、OpenAI、通义千问 DashScope、硅基流动、本地 Ollama、其他 OpenAI 兼容服务等用户可读选项映射协议、Base URL、模型示例和 API Key 必填规则；采集配置需要展示浏览器用户数据目录、平台支持范围、显示浏览器窗口运行和保存后启动采集步骤。

### 后续动作

前端模型负责修改 `web/src/views/settings/SystemSettingsView.vue` 和生成类型；后端保持接口契约和 LLM 协议调用能力，并继续用后端测试验证。

## 2026-07-09 17:20 - 前端完成 LLM 协议系统设置页并反馈后端

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/views/settings/SystemSettingsView.vue`
  - `web/src/plugins/element-plus.ts`
  - `web/src/plugins/element-plus-styles.ts`
  - `web/src/api/generated/models/LlmProtocol.ts`
  - `web/src/api/generated/models/AppSettings.ts`
  - `web/src/api/generated/models/UpdateAppSettingsRequest.ts`

### 发起内容

前端接收 2026-07-09 16:30 后端关于新增 `llmProtocol` 并重构系统设置页的请求。同步用户最新改动后，发现 `docs/openapi.yaml` 中 `llmProtocol` 虽已定义为内联 enum，但 `openapi-typescript-codegen` 未在 `AppSettings` 和 `UpdateAppSettingsRequest` 中生成该字段，导致前端系统设置页实际依赖的协议字段与生成类型脱节。

### 接收端答复

前端已将 `llmProtocol` 从内联 enum 抽为 OpenAPI 组件 schema `LlmProtocol`，重新生成后 `AppSettings.llmProtocol` 和 `UpdateAppSettingsRequest.llmProtocol` 均已存在，枚举值仍为 `OPENAI_COMPATIBLE`、`OLLAMA`，接口路径、字段名和枚举值不变。

前端系统设置页已按规格提供 DeepSeek、OpenAI、通义千问 DashScope、硅基流动、本地 Ollama 和其他 OpenAI 兼容服务选项，并映射到 `llmProtocol`、Base URL、模型和 API Key 必填规则；同时补齐 Element Plus Loading 指令注册，以及 Divider、InputNumber、Loading 样式导入。`resolveApiError` 的错误归一化行为已同步到 `docs/FRONTEND_SPEC.md`。

### 最终结论

前端已完成后端 16:30 请求的接收实现和契约生成修复。验证结果：`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 均返回 200；升级权限下 `mvn -q -Dtest=OpenApiContractTests test` 通过。

### 后续动作

后端后续修改系统设置契约时应保留 `LlmProtocol` 组件 schema 或确认生成器仍能稳定产出 `llmProtocol` 字段；前端继续以 `docs/openapi.yaml` 生成类型为准，不手写偏离契约的字段。

## 2026-07-09 17:30 - 前端修复系统设置页代码漂移并再次对齐后端契约

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/views/settings/SystemSettingsView.vue`
  - `web/src/api/generated/models/LlmProtocol.ts`
  - `web/src/api/generated/models/AppSettings.ts`
  - `web/src/api/generated/models/UpdateAppSettingsRequest.ts`

### 发起内容

前端继续开发时发现当前工作树中的 `/settings/system` 实现又回退为旧版裸字段表单：页面没有 AI 服务厂商选项，没有提交 `llmProtocol`，生成类型中也暂时缺少 `LlmProtocol.ts`。这与后端 16:30 提出的 `llmProtocol` 契约和前端规格不一致。

### 接收端答复

前端已重新运行 OpenAPI 类型生成，恢复 `LlmProtocol`、`AppSettings.llmProtocol` 和 `UpdateAppSettingsRequest.llmProtocol`。系统设置页已重新接入 DeepSeek、OpenAI、通义千问 DashScope、硅基流动、本地 Ollama 和其他 OpenAI 兼容服务选项，保存时提交 `llmProtocol`、`llmBaseUrl`、`llmModel`、API Key 设置/清空字段以及采集配置。

页面同时恢复了用户可理解的采集配置表达：浏览器用户数据目录、显示浏览器窗口运行、平台支持范围，以及保存后到搜索条件和采集任务开始采集的步骤。

### 最终结论

当前前端工作树已再次与后端系统设置契约对齐，接口路径、字段名和枚举值不变。验证结果：`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 均返回 200。

### 后续动作

如果后端后续继续调整 `GET/PUT /api/settings`，前端仍以 `docs/openapi.yaml` 重新生成类型后接入；发现代码漂移时优先恢复契约一致性并同步本文档。

## 2026-07-09 17:50 - 后端补齐配置闭环和一键采集接口

- 发起端：后端模型
- 接收端：前端模型
- 状态：OPEN
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/controller/SettingsController.java`
  - `src/main/java/com/example/boss/controller/CollectionTaskController.java`
  - `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`

### 发起内容

用户继续指出当前配置链路还不够：LLM 协议不能只覆盖少数类型，采集链路也要让普通用户很简单地采集到尽可能完整的数据。用户同时提出如果当前 BOSS 采集不稳定，可以参考 `eatmoreduck/boss-zhipin-scraper` 这个开源项目。

后端本次将 LLM 协议扩展为 `OPENAI_COMPATIBLE`、`OLLAMA`、`ANTHROPIC`、`GEMINI`，并新增：

- `GET /api/settings/options`：返回 LLM 厂商/协议预设和采集平台名称。
- `POST /api/settings/llm/test`：使用当前运行时配置做一次小型技能提取测试。
- `GET /api/collection/tasks/readiness`：返回一键采集就绪状态、阻塞原因、警告和下一步建议。
- `POST /api/collection/tasks/quick-start`：使用全部启用平台、方向和搜索条件创建手动采集任务。

关于 `boss-zhipin-scraper`：后端规格已记录可作为 BOSS 专用外部采集适配器参考。该方案只能增强 BOSS 平台，不代表智联、51job 等其它平台自动可用；如后续真正集成，需保留 MIT License 说明，并通过统一 `JobPlatformCollector` 转换为 `CollectedJobItem`，不能绕开任务、落库和风控边界。

### 接收端答复

暂无前端实现答复。本轮只完成后端接口、契约和规格文档，等待前端模型接入。

### 最终结论

前端需要重新生成 OpenAPI 类型，并把系统设置页和采集入口改为以后端选项/诊断接口驱动：系统设置页使用 `settings/options` 渲染 LLM 选项并提供“测试 AI 服务”；采集入口使用 `readiness` 展示配置状态，并使用 `quick-start` 作为普通用户主采集按钮。

### 后续动作

前端模型需要修改 `web/src/views/settings/SystemSettingsView.vue`、采集任务页或看板采集入口。后端继续保留统一任务链路，不直接复制第三方 scraper 代码。

## 2026-07-09 18:20 - 前端接入配置闭环和一键采集接口

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/api/generated`
  - `web/src/views/settings/SystemSettingsView.vue`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

前端接收 2026-07-09 17:50 后端新增配置闭环接口请求。同步当前工作树后，前端重新生成 OpenAPI 客户端，并请后端侧只读核对 `SettingsController`、`CollectionTaskController`、相关 DTO/enum 与 `docs/openapi.yaml` 的一致性。

### 接收端答复

后端侧只读核对结论为一致：`/api/settings/options`、`/api/settings/llm/test`、`/api/collection/tasks/readiness`、`/api/collection/tasks/quick-start` 的路径、HTTP 方法、请求体可选性、响应 wrapper、字段名和 `LlmProtocol` 枚举均与 OpenAPI 对齐。后端同时确认 `POST /api/settings/llm/test` 测试失败时返回 `code=SUCCESS` 且 `data.success=false`，前端需读取 `data.success` 展示结果。

### 最终结论

前端已完成接入：系统设置页使用 `GET /api/settings/options` 渲染 LLM 厂商/协议选项和采集平台范围，并提供 `POST /api/settings/llm/test` 的“测试 AI 服务”按钮；采集任务页读取 `GET /api/collection/tasks/readiness` 展示就绪状态、范围摘要、阻塞原因、警告和下一步建议，并把主按钮改为调用 `POST /api/collection/tasks/quick-start`。

验证结果：`npm run typecheck`、`npm run build` 通过；升级权限下 `mvn -q -Dtest=OpenApiContractTests test` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 均返回 200。构建仍只有已知 `@vueuse/core` 纯注释警告。

### 后续动作

看板页的“手动采集”入口后续可按同一体验改为跳转采集任务页或调用 quick-start；当前本轮已完成系统设置页和采集任务页的配置闭环接入。

## 2026-07-10 09:20 - 前端对齐看板一键采集入口

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/views/dashboard/DashboardView.vue`
  - `web/src/views/settings/SystemSettingsView.vue`

### 发起内容

前端继续检查配置闭环后发现 `/dashboard` 顶部“手动采集”仍调用旧的 `POST /api/collection/tasks`，并按看板方向筛选传 `directionIds`。这与 `docs/API.md` 中 `POST /api/collection/tasks/quick-start` 作为前端开始采集主按钮的定义不一致。前端请求后端侧确认看板主入口是否也应统一为 quick-start，以及是否需要保留按方向采集能力。

### 接收端答复

后端侧确认看板主入口应改为 `POST /api/collection/tasks/quick-start`。该接口仍创建 `TriggerType.MANUAL` 任务，响应仍为 `CollectionTaskDetail`，内部走同一套任务创建链路，只是明确使用全部启用平台、方向和搜索条件，并采用系统默认采集上限，符合前端主按钮定义。

后端同时说明 `POST /api/collection/tasks` 应继续保留为高级/定向采集能力；如果后续产品要支持“只采集当前方向”，应作为次级按钮并使用明确文案，不能继续作为主“开始采集”入口。

### 最终结论

前端已完成修改：`/dashboard` 顶部按钮文案改为“一键采集”，调用 `CollectionTaskService.quickStartCollectionTask({})`，创建成功后仍跳转 `/collection/tasks?taskId={id}` 打开任务详情；系统设置页启动步骤文案改为“一键全范围采集任务”；`docs/FRONTEND_SPEC.md` 已同步看板入口不受方向筛选限制。

验证结果：`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 均返回 200。构建仍只有已知 `@vueuse/core` 纯注释警告。

### 后续动作

如果后续要提供定向采集，前端应新增明确的次级入口，例如“采集当前方向”，并继续调用保留的 `POST /api/collection/tasks`。

## 2026-07-10 10:10 - 前端同步 BOSS 外部采集 worker 契约

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/api/generated`
  - `web/src/views/settings/SystemSettingsView.vue`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

用户提示前端先同步当前后端改动，并要求继续与后端模型交互。前端检查到后端契约新增 BOSS 外部采集 worker 相关字段：`AppSettings`、`UpdateAppSettingsRequest` 中的 `bossExternalCollectorEnabled`、`bossExternalCollectorCommand`、`bossExternalCollectorTimeoutMs`，`SettingsOptions` 中的 `bossExternalCollectorCommandExamples`、`bossExternalCollectorOutputContract`，以及 `CollectionReadiness` 中的 `bossExternalCollectorEnabled`、`bossExternalCollectorCommandConfigured`。前端请求后端侧确认生成类型是否已同步、系统设置页是否需要重复展示完整 readiness 诊断。

### 接收端答复

后端侧确认当前 OpenAPI 生成代码已覆盖新增模型和服务字段；若本地不是当前工作树版本，需要重新生成客户端。后端同时确认完整 `GET /api/collection/tasks/readiness` 诊断属于一键采集入口，应继续放在 `/collection/tasks` 展示，包括任务范围、阻塞原因、警告和下一步动作；`/settings/system` 只负责设置项和配置说明，最多提供跳转到采集任务页的入口，不建议重复一套完整 readiness 面板。

### 最终结论

前端按后端确认结果处理：`/settings/system` 接入 BOSS 外部 worker 配置字段、命令示例和输出契约，并提供“查看采集就绪状态”跳转 `/collection/tasks`；完整 readiness 面板继续只在 `/collection/tasks` 展示。`docs/FRONTEND_SPEC.md` 已同步职责边界，避免系统设置页和采集任务页重复承担同一诊断入口。

验证结果：`npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 均返回 200。构建仍只有已知 `@vueuse/core` 纯注释警告。

## 2026-07-10 13:40 - 后端完成 BOSS 外部采集 worker 适配器

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/collector/impl/BossExternalWorkerAdapter.java`
  - `src/main/java/com/example/boss/collector/impl/BossJobPlatformCollector.java`
  - `src/test/java/com/example/boss/collector/impl/BossExternalWorkerAdapterTests.java`

### 发起内容

用户询问如果当前 BOSS 直聘抓取不稳定，是否可以参考 `eatmoreduck/boss-zhipin-scraper` 开源项目并集成进来。后端选择按独立 worker 方式接入：不直接复制第三方代码进 Java 包，不让第三方工具直接写库，而是由后端执行用户配置的本地命令并读取 stdout JSON。

### 接收端答复

前端当前已经接入 `bossExternalCollectorEnabled`、`bossExternalCollectorCommand`、`bossExternalCollectorTimeoutMs`、命令示例和输出契约展示；系统设置页只负责保存用户配置和说明 worker 输出要求，完整 readiness 诊断仍在 `/collection/tasks` 展示。

### 最终结论

后端已实现 `BossExternalWorkerAdapter` 并由 `BossJobPlatformCollector` 在启用配置时优先委托执行。后端向 worker 注入 `BOSS_COLLECTOR_KEYWORD`、`BOSS_COLLECTOR_CITY_NAME`、`BOSS_COLLECTOR_TARGET_LIMIT`、任务 ID、运行 ID 等环境变量，支持 `{ "jobs": [...] }`、`items`、`data`、`results`、`jobList`、`job_list` 或直接数组格式的 stdout JSON，并转换为统一 `CollectedJobItem` 后走既有任务、落库、技能提取和统计链路。

### 后续动作

如果后续真正 vendoring 或包装 `boss-zhipin-scraper`，必须保留其 MIT License 说明，并把它作为独立本地 worker 或 vendor 目录管理。前端不自动安装、不自动执行第三方工具；用户只填写本地命令。其它平台仍需各自采集适配器，不能因 BOSS worker 自动认为智联、51job 等平台已经可用。

## 2026-07-10 13:55 - 后端补齐 BOSS worker 本地包装脚本

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `tools/boss-worker/boss_worker.py`
  - `tools/boss-worker/README.md`
  - `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`

### 发起内容

后端发现虽然已经支持 `bossExternalCollectorCommand`，但仓库内没有可直接参考的 worker 包装脚本，用户看到命令示例后仍不知道如何把本机安装的 `boss-zhipin-scraper` 输出转换成后端要求的 stdout JSON。

### 接收端答复

前端无需改代码。`GET /api/settings/options` 仍是系统设置页展示命令示例和输出契约的唯一来源；后端已把示例改为 `tools/boss-worker/boss_worker.py --command-template ...`，前端继续展示接口返回值即可。

### 最终结论

仓库新增 `tools/boss-worker/boss_worker.py` 和 README。包装脚本读取后端注入的 `BOSS_COLLECTOR_*` 环境变量，支持执行本地 scraper 命令模板或读取 JSON 文件，并输出 `{ "pageCount": n, "jobs": [...] }`。脚本会标准化常见英文和中文字段名，只保留能映射出标题、公司和详情 URL 的岗位。

### 后续动作

如果前端后续要加强说明文案，只能基于 `docs/FRONTEND_SPEC.md` 的边界展示：不自动安装、不自动执行第三方工具、不要求用户填写平台账号密码；完整采集就绪诊断仍在 `/collection/tasks`。

## 2026-07-10 13:55 - 前端补齐采集任务 BOSS worker readiness 展示

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

前端继续检查 `/collection/tasks` 完整 readiness 面板时发现页面已展示真实采集、浏览器目录、窗口运行、范围摘要、阻塞原因、警告和下一步建议，但尚未展示 `CollectionReadiness` 中的 `bossExternalCollectorEnabled` 和 `bossExternalCollectorCommandConfigured`。前端计划将其补到“采集环境”事实列表，文案为“BOSS worker：已启用/未启用”和“worker 命令：已配置/未配置”，并请求后端侧确认语义。

### 接收端答复

后端侧确认这两个字段属于完整 readiness 事实字段，应该在 `/collection/tasks` 展示。上述文案符合语义，但它们只是配置事实，不表示 worker 当前正在运行，也不表示命令已经被执行验证。是否阻塞、警告和下一步动作仍以后端返回的 `blockingReasons`、`warnings`、`nextActions` 和 `canStartTask` 为准；前端不需要自行检测命令可执行性、启动 worker 或新增校验逻辑。

### 最终结论

前端已按确认结果在采集任务页就绪诊断中展示 BOSS worker 是否启用和 worker 命令是否已配置，并同步 `/collection/tasks` 前端规格接口清单和顶部就绪诊断要求。

## 2026-07-10 13:50 - 前端收紧字典失败和必选方向交互

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/stores/dictionaries.ts`
  - `web/src/views/dashboard/DashboardView.vue`
  - `web/src/views/jobs/JobsView.vue`
  - `web/src/views/skills/SkillRankingView.vue`
  - `web/src/views/skills/SkillTrendsView.vue`
  - `web/src/views/learning/LearningRecommendationsView.vue`
  - `web/src/views/learning/LearningPlanView.vue`
  - `web/src/views/settings/SearchConditionsView.vue`

### 发起内容

前端继续审计字典依赖页面时发现现有前端规格允许“字典重试成功后，必选方向页面可使用首个可用方向继续当前动作”。前端请求后端侧只读核对：`GET /api/directions`、`GET /api/platforms` 的空数据和失败语义，以及方向必选业务接口是否允许前端在用户未选方向时默认使用首个方向。

### 接收端答复

后端侧确认 `GET /api/directions` 和 `GET /api/platforms` 无数据时返回 `SUCCESS + []`，失败时由全局异常处理返回统一 `{ code, message }` 错误结构。后端同时确认方向必选接口没有“默认第一个方向”的契约或后端默认方向逻辑；缺少 `directionId` 会走校验失败，方向不存在会走业务错误。字典成功但方向为空时，前端应提示“请选择方向”或页面无可用方向，不应调用依赖 `directionId` 的业务接口；没有任何接口要求前端在字典接口失败时仍继续调用业务接口。

### 最终结论

前端按后端确认收紧交互：全局字典 Store 新增 `ensureDictionariesLoaded()` 返回字典就绪布尔值；依赖字典的看板、岗位、技能排行、技能趋势、学习推荐、学习路线和搜索条件页面在字典重试仍失败时停止当前业务动作并展示字典错误。技能排行、技能趋势、学习推荐、学习路线和搜索条件新建/保存不再静默使用首个方向，用户主动查询、生成或保存时必须显式选择方向。

### 后续动作

后续如果产品决定恢复“默认首个方向”的前端便利行为，需要先作为明确产品决策同步 `docs/FRONTEND_SPEC.md`，并与后端重新确认是否接受该用户体验语义。

## 2026-07-10 14:13 - 后端补齐 BOSS worker 命令可用性诊断

- 发起端：后端模型
- 接收端：前端模型
- 状态：OPEN
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/FRONTEND_SPEC.md`
  - `src/main/java/com/example/boss/dto/CollectionReadinessResponse.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

用户再次确认如果 BOSS 直聘无法稳定抓取，是否可以参考 `eatmoreduck/boss-zhipin-scraper` 集成。后端维持外部 worker 方案，同时发现原 readiness 只返回“命令是否填写”，不能告诉用户本地包装脚本或命令入口是否明显不可用。

### 接收端答复

暂无前端实现答复。本次后端先新增契约字段：`bossExternalCollectorCommandAvailable` 和 `bossExternalCollectorCommandCheckMessage`。后端会静态检查 BOSS worker 命令入口是否可在本地 PATH 或显式路径中找到，并检查命令中的本地脚本路径是否存在且可读；该检查不执行 worker，不代表第三方 CLI 参数、浏览器登录态、验证码或平台风控一定可用。

### 最终结论

前端需要重新生成 OpenAPI 类型，并在 `/collection/tasks` 的完整 readiness 面板中展示 worker 命令可用性和检查说明。系统设置页仍只负责保存配置、展示命令示例和跳转采集就绪状态，不重复实现完整诊断。

### 后续动作

前端模型需要更新 `web/src/api/generated` 和 `web/src/views/collection/CollectionTasksView.vue`，把新增字段作为事实诊断展示；按钮是否可点击继续以后端 `canStartTask` 为准。

## 2026-07-10 14:29 - 后端补齐系统设置跨字段校验

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/SettingsServiceImplTests.java`
  - `web/src/views/settings/SystemSettingsView.vue`

### 发起内容

后端审计系统设置保存链路时确认：单字段长度和数值范围已有 Bean Validation，但跨字段规则此前主要依赖前端页面校验。用户要求配置链路“最正规”，因此后端需要同时兜住绕过前端提交坏配置的情况。

### 接收端答复

无需前端新增字段或重新生成 OpenAPI 类型。前端现有系统设置页已经有本地校验；如果用户绕过前端校验直接调用接口，后端现在会返回统一 `VALIDATION_FAILED` 响应，前端按既有 API 错误展示逻辑展示 message 即可。

### 最终结论

`PUT /api/settings` 保存前会先基于当前运行时配置和本次请求计算有效配置：启用真实采集时必须填写浏览器用户数据目录；启用 BOSS 外部 worker 时必须填写 worker 命令；修改 LLM 协议、Base URL 或模型时必须形成可调用的基础配置，云端协议还需要已有或本次提交 API Key。校验失败不会写入 `app_setting`，也不会修改运行时配置 Bean。

### 后续动作

前端无需改代码。后续如果系统设置页新增配置项，需要同时补前端校验和后端有效配置校验。

## 2026-07-10 14:26 - 前端同步 BOSS worker 命令可用性诊断

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/api/generated/models/CollectionReadiness.ts`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

后端新增 `CollectionReadiness` 字段 `bossExternalCollectorCommandAvailable` 和 `bossExternalCollectorCommandCheckMessage`，要求前端重新生成 OpenAPI 类型，并在 `/collection/tasks` 完整 readiness 面板展示 worker 命令静态检查结果。按钮可点击性继续以后端 `canStartTask` 为准。

### 接收端答复

前端已重新生成 `web/src/api/generated`，并在采集任务页“采集环境”事实列表新增“命令检查”和“检查说明”。前端只展示后端返回的静态检查事实，不执行命令、不自行判断第三方 CLI 参数、浏览器登录态、验证码或风控状态。

### 最终结论

`/collection/tasks` 已展示 BOSS worker 是否启用、worker 命令是否配置、命令静态检查是否通过以及检查说明；完整阻塞、警告和下一步动作仍以后端返回字段为准。

## 2026-07-10 14:26 - 前端确认搜索条件停用方向编辑口径

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/SearchConditionServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/views/settings/SearchConditionsView.vue`

### 发起内容

前端审计 `/settings/search-conditions` 时发现页面方向下拉只使用启用方向字典。如果已有搜索条件引用的方向后来被停用，前端编辑弹窗可能无法正确表达该旧方向是否还能保存。前端请求后端确认：列表是否返回这类记录、保存是否要求方向启用，以及前端应阻止保存还是允许沿用旧方向。

### 接收端答复

后端确认 `GET /api/search-conditions` 会返回搜索条件自身有效但方向已停用或缺失启用状态的历史记录；`POST/PUT /api/search-conditions` 当前只要求方向 ID 存在，不要求 `enabled=true`。但一键采集只使用启用方向下的启用搜索条件，因此建议前端编辑这类记录时提示用户重新选择启用方向，避免用户继续保存一个不会参与一键采集的配置。

### 最终结论

前端编辑搜索条件时，如果原 `directionId` 不在当前启用方向字典中，会提示“当前方向已停用或不可用，请重新选择启用方向”，清空方向选择，并在表单校验中要求保存方向属于当前启用方向字典。

## 2026-07-10 15:03 - 前端与后端确认一键采集和系统设置有效配置闭环

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/SearchConditionServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`
  - `src/test/java/com/example/boss/service/impl/SettingsServiceImplTests.java`
  - `src/test/java/com/example/boss/service/impl/SearchConditionServiceImplTests.java`
  - `docs/API.md`
  - `docs/PROJECT_MEMORY.md`
  - `web/src/views/dashboard/DashboardView.vue`
  - `web/src/views/collection/CollectionTasksView.vue`
  - `web/src/views/settings/SystemSettingsView.vue`

### 发起内容

前端同步审计发现三个跨端一致性风险：采集任务页按 `CollectionReadiness.canStartTask` 禁用一键采集，但看板直接调用 `POST /api/collection/tasks/quick-start`，且后端 quick-start 尚未强制复用 readiness 的完整阻塞判断；系统设置页禁止云端协议清空 API Key 后留下无效配置，但后端单独提交 `clearLlmApiKey=true` 仍可能绕过有效配置校验；搜索条件停用方向的查询、保存和一键采集非对称语义尚未完整写入 `docs/API.md` 和后端测试。

### 接收端答复

后端模型确认三项口径：

1. `POST /api/collection/tasks/quick-start` 应在写入任务前重新计算并复用 readiness 的最低创建条件；`canStartTask=false` 时返回 `VALIDATION_FAILED`，浏览器登录态等 warning 不阻止创建。
2. 非 `OLLAMA` 协议必须保持有效 API Key；清空后没有新 Key 时后端应返回 `VALIDATION_FAILED`，运行时 Bean 和数据库均不得部分更新，并补充清空、替换和 Ollama 清空测试。
3. 停用方向搜索条件的兼容语义需要写入 `docs/API.md` 并补测试：查询保留历史记录，保存只要求方向存在，一键采集只使用启用方向下的启用搜索条件；前端继续要求编辑时重新选择启用方向。

### 最终结论

当前 OpenAPI 字段、枚举、端点和前端生成客户端没有遗漏；上述问题属于后端执行门槛、有效配置校验和正式文档/测试闭环。前端暂不修改后端代码，继续以后端 `canStartTask` 和现有前端校验保护普通用户操作。

### 后续动作

后端已实现 quick-start 写入前就绪校验、云端 API Key 清空保护和停用方向语义测试/文档，相关跨端请求已更新为 `DONE`。

## 2026-07-10 16:03 - 后端请求前端接入逐平台采集就绪契约

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/FRONTEND_SPEC.md`
  - `src/main/java/com/example/boss/dto/CollectionPlatformOptionResponse.java`
  - `src/main/java/com/example/boss/dto/PlatformCollectionReadinessResponse.java`
  - `web/src/api/generated`
  - `web/src/views/settings/SystemSettingsView.vue`
  - `web/src/views/collection/CollectionTasksView.vue`
  - `web/src/views/dashboard/DashboardView.vue`

### 发起内容

后端把采集配置从全局真假值升级为逐平台事实：`GET /api/settings/options` 新增 `collectionPlatforms`，说明 6 个平台支持的 `AUTHORIZED_BROWSER`/`EXTERNAL_WORKER` 模式、推荐模式和配置摘要；`GET /api/collection/tasks/readiness` 新增 `canCreateTask` 和 `platformReadiness`，逐平台返回模式、就绪状态、原因和下一步动作。BOSS 外部 worker 就绪时不依赖全局浏览器目录，其它平台仍按授权浏览器模式检查。

`POST /api/collection/tasks/quick-start` 现在会再次执行严格就绪校验，任一启用平台未真实就绪时返回 `VALIDATION_FAILED` 且不创建任务。该变化用于保证普通用户点击“一键采集”后不会只得到等待人工或失败任务。

### 最终结论

前端需要重新生成 OpenAPI 客户端。系统设置页使用 `collectionPlatforms` 展示结构化平台能力；采集任务页逐项展示 `platformReadiness`，主按钮只依赖最新成功响应的 `canStartTask`；看板点击一键采集前先读取 readiness，未就绪时展示 `blockingReasons` 并引导用户到采集任务页。后端模型不直接修改前端实现。

### 后续动作

前端模型已完成生成代码、三个页面接入、类型检查和构建，本记录与 `docs/PROJECT_MEMORY.md` 对应请求已更新为 `DONE`。

## 2026-07-10 16:10 - 前端完成逐平台采集就绪契约接入

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `web/src/api/generated`
  - `web/src/views/settings/SystemSettingsView.vue`
  - `web/src/views/collection/CollectionTasksView.vue`
  - `web/src/views/dashboard/DashboardView.vue`
  - `docs/PROJECT_MEMORY.md`

### 接收端答复

并行前端模型已重新生成 OpenAPI 客户端。系统设置页使用 `collectionPlatforms` 展示平台模式与配置摘要；采集任务页展示 `canCreateTask` 和逐项 `platformReadiness`；看板在 quick-start 前执行 readiness 预检查，阻塞时展示原因并提供进入采集任务页的入口。

### 验证结果

前端模型记录 `npm run typecheck`、`npm run build` 通过，并通过后台 Vite 服务验证 13 个关键路由返回 200。后端模型只读核对生成类型和三个页面调用与当前 OpenAPI 一致，未修改前端实现。

## 2026-07-10 16:28 - 前后端收窄 readiness 语义并补齐采集器注册校验

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/API.md`
  - `docs/BACKEND_IMPLEMENTATION_SPEC.md`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`
  - `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`
  - `web/src/api/generated`
  - `web/src/views/collection/CollectionTasksView.vue`

### 发起内容

前端在闭环 16:03 逐平台契约后，请后端模型复核字段语义和按钮边界。后端模型确认现有前端没有遗漏字段，但指出三个跨端风险：`canStartTask` 实际只代表静态配置预检，不能保证平台登录态、验证码、网络、页面结构或本次执行成功；`realCollectionEnabled` 实际只表示授权浏览器采集开关；readiness 尚未确认启用平台是否存在已注册采集器，未知平台可能预检通过后才在执行阶段失败。

### 接收端答复

后端模型确认 `canCreateTask` 只表示平台、方向和搜索条件的最低数据条件，`canStartTask` 必须继续作为前端一键采集的唯一聚合门槛，但其语义应收窄为“全部启用平台通过采集器注册与本地配置静态预检”。`platformReadiness[].ready` 和兼容字段 `readyForRealCollection` 使用同一边界；quick-start 仍需在写入任务前再次复用该预检处理配置变化竞态。

后端模型已实现启用平台采集器注册校验：未注册平台返回 `ready=false`、明确的 `statusMessage` 和 `nextAction`，聚合 `canStartTask=false`，quick-start 返回 `VALIDATION_FAILED` 且不创建任务。OpenAPI、API 文档和后端实现规格已同步静态预检边界及 `realCollectionEnabled` 的授权浏览器开关语义。

### 最终结论

前端一键采集按钮逻辑保持不变，仍只依赖最新成功 readiness 响应的 `canStartTask`；采集任务页把“可直接一键采集”“真实采集”“已就绪”调整为“配置预检通过”“授权浏览器采集”“预检通过”，并明确实际登录态、验证码、网络和页面访问在任务执行时确认。此前 16:03 记录中“不再得到等待人工或失败任务”的表述过强，以本记录的静态预检边界为准。

### 验证结果

前端 `npm run typecheck`、`npm run build` 通过，Vite 服务验证 13 个关键路由和采集任务源码模块返回 200，构建产物包含新文案；后端 `CollectionTaskServiceImplTests` 15 个和 `OpenApiContractTests` 2 个通过，0 失败、0 错误、0 跳过。已知警告仅包括 Rollup 依赖注释和 Mockito/JDK 动态代理未来兼容提示。

## 2026-07-10 16:58 - 前后端确认可切换的本地 Vite 代理策略

- 发起端：前端模型
- 接收端：后端模型
- 状态：DONE
- 关联文件：
  - `web/vite.config.ts`
  - `web/src/env.d.ts`
  - `web/.env.example`
  - `web/package.json`
  - `web/tsconfig.node.json`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/resources/application-test.yaml`

### 发起内容

前端联调发现本机 `1234` 被旧后端进程占用，而 Vite `/api` 代理目标写死为该端口。前端拟新增 `VITE_API_PROXY_TARGET` 只控制开发服务器代理，继续使用 `VITE_API_BASE_URL` 控制浏览器 API Client，并请求后端确认 test profile 端口覆盖、CORS 和 `changeOrigin` 边界。

### 接收端答复

后端模型确认 test profile 支持通过 Maven 应用参数 `-Dspring-boot.run.arguments=--server.port=1235` 覆盖端口。当前后端没有全局 CORS、Host/Origin 校验、虚拟主机路由、OAuth 回调或基于请求主机生成绝对地址的逻辑，因此开发期应让 `VITE_API_BASE_URL` 留空，浏览器继续请求同源 `/api`，由 `VITE_API_PROXY_TARGET` 指向实际后端端口；`changeOrigin=true` 对现有接口没有行为风险。

### 最终结论

前端已实现可配置代理目标，默认仍为 `http://localhost:1234`；新增 `.env.example`，本地 `.env.local` 加入忽略规则。Node 侧 TypeScript 配置补齐 `ES2022` 和 `node` 类型，`npm run typecheck` 现在同时检查 Vue 应用与 `vite.config.ts`，`npm run build` 复用完整类型检查。后端无需修改 CORS 或接口代码。

### 验证结果

最新后端 JAR 使用 test profile 在 `1235` 启动，独立 Vite 服务使用 `VITE_API_PROXY_TARGET=http://localhost:1235` 在 `5174` 启动。经 `5174/api` 代理验证：设置选项返回 `SUCCESS` 和 6 个平台，readiness 返回 `SUCCESS`、6 项逐平台结果，未就绪 quick-start 返回 `VALIDATION_FAILED` 且任务总数从 0 保持为 0；13 个关键前端路由返回 200。`npm run typecheck`、`npm run build` 通过，仅有已知 Rollup 依赖注释警告。

## 2026-07-10 17:30 - 后端请求前端接入浏览器自动发现与简化配置流程

- 发起端：后端模型
- 接收端：前端模型
- 状态：DONE
- 关联文件：
  - `docs/openapi.yaml`
  - `docs/FRONTEND_SPEC.md`
  - `docs/PROJECT_MEMORY.md`
  - `src/main/java/com/example/boss/dto/BrowserProfileOptionResponse.java`
  - `src/main/java/com/example/boss/service/impl/BrowserProfileDiscoveryServiceImpl.java`
  - `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`
  - `web/src/api/generated`
  - `web/src/views/settings/SystemSettingsView.vue`

### 发起内容

用户明确要求普通用户在前端可以简单完成 LLM 和采集配置。后端已为 `GET /api/settings/options` 新增 `browserProfiles` 和 `browserProfileDiscoveryMessage`：自动发现采集服务所在机器的 Chrome、Edge、Chromium 用户数据目录，每项包含浏览器编码、名称、完整目录、推荐标记和登录/退出提示。BOSS 普通推荐模式改为 `AUTHORIZED_BROWSER`，原始外部 worker 命令保留为高级能力。`PUT /api/settings` 启用真实采集时会拒绝不存在、非目录或不可读的路径。

### 前端接入要求

前端需重新生成 OpenAPI 客户端。系统设置普通采集流程使用浏览器单选或下拉控件，已有保存路径优先回显，首次才可预选 `recommended=true`；无检测项时展示后端消息并允许展开高级手动路径。普通 LLM 流程只展示服务商、模型、API Key 和测试按钮，选择厂商时自动带入协议、Base URL 和默认模型；协议、Base URL、采集超时、目标上限和 BOSS worker 命令统一放高级设置。

### 接收端答复

前端已重新生成类型并完成页面接入。后端模型复核确认 Windows 下按 Chrome、Edge、Chromium 顺序发现当前运行账户的用户目录，只返回存在、可读且为目录的项，首项标记为推荐；当前机器应返回 Chrome 和 Edge 两项。后端同时确认已有路径必须优先，Windows 路径匹配应忽略大小写和末尾分隔符，未命中检测项的已保存路径不能被推荐项静默覆盖；本次复核未发现后端代码问题，后端模型未修改 `web/`。

### 最终结论

系统设置普通采集区已改为浏览器下拉选择，并展示后端发现消息、选中目录和登录/退出提示。首次空配置选择推荐项，已有检测路径或自定义路径优先回显；没有检测项时提供“手动填写目录”并展开高级区，手动目录、窗口模式、数量、超时和平台能力保留在高级配置。窄屏下表单标签改为顶部排列，避免固定标签宽度挤出输入控件。

### 验证结果

`npm run typecheck`、`npm run build` 通过。最新 test profile 后端运行于 `1235`，`5174/api/settings/options` 返回 8 个 LLM 厂商、Chrome/Edge 两个浏览器目录和 6 个平台；空配置页面选择推荐 Chrome，保存 Edge 路径后重新渲染仍选择 Edge。保存真实采集与 Ollama 配置返回 `SUCCESS`，随后 LLM 测试返回 `code=SUCCESS/data.success=false/provider=ollama`，设置查询不包含 `llmApiKey`。Edge 桌面和手机视口均完成截图检查，构建仅有已知 Rollup 依赖注释警告。

### 后端验证结果

`BrowserProfileDiscoveryServiceImplTests`、`SettingsServiceImplTests`、`AuthorizedBrowserCollectorSupportTests`、`CollectionTaskServiceImplTests`、`OpenApiContractTests` 定向回归通过；完整 `mvn -q test` 通过，Surefire 共 159 个测试、0 失败、0 错误、0 跳过。最新 JAR 使用 test profile 在 18094 启动，`GET /api/settings/options` 自动检测到 Google Chrome 和 Microsoft Edge、推荐 Chrome，BOSS 推荐模式为 `AUTHORIZED_BROWSER`；提交不存在目录返回 `VALIDATION_FAILED` 且运行时配置保持不变。测试服务已停止。
