# 接口文档

## 1. 通用规则

基础路径：`/api`

所有响应使用统一结构：

```json
{
  "code": "SUCCESS",
  "message": "ok",
  "data": {}
}
```

分页响应：

```json
{
  "code": "SUCCESS",
  "message": "ok",
  "data": {
    "records": [],
    "pageNo": 1,
    "pageSize": 20,
    "total": 0
  }
}
```

通用错误码：

| code | 含义 |
| --- | --- |
| VALIDATION_FAILED | 请求参数错误 |
| NOT_FOUND | 资源不存在 |
| DUPLICATE_RESOURCE | 资源重复 |
| COLLECTION_WAITING_MANUAL | 采集等待人工处理 |
| PLATFORM_ACCESS_LIMITED | 平台访问受限 |
| LLM_CALL_FAILED | AI 调用失败 |
| INTERNAL_ERROR | 服务端内部错误 |

请求参数、路径变量、模型绑定、请求体缺失和 JSON 格式错误均归类为 `VALIDATION_FAILED`。

## 2. 配置接口

### 2.1 查询平台

`GET /api/platforms`

响应 `data`：

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | number | 平台ID |
| code | string | 平台代码 |
| name | string | 平台名称 |
| baseUrl | string | 平台地址 |
| enabled | boolean | 是否启用 |
| sortOrder | number | 排序 |

读取规则：平台行缺少 `id` 时跳过；`code`、`name`、`baseUrl` 为 `null` 时返回空字符串并去除首尾空白；`enabled` 为 `null` 时返回 `false`；`sortOrder` 为 `null` 时返回 `0`。

### 2.2 查询岗位方向

`GET /api/directions`

响应 `data`：

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | number | 方向ID |
| code | string | 方向代码 |
| name | string | 方向名称 |
| description | string | 描述 |
| enabled | boolean | 是否启用 |
| sortOrder | number | 排序 |

读取规则：方向行缺少 `id` 时跳过；`code`、`name`、`description` 为 `null` 时返回空字符串并去除首尾空白；`enabled` 为 `null` 时返回 `false`；`sortOrder` 为 `null` 时返回 `0`。

### 2.3 查询搜索条件

`GET /api/search-conditions`

查询参数：

| 参数 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| directionId | number | 否 | 方向ID |
| enabled | boolean | 否 | 是否启用 |

响应 `data` 为搜索条件数组。

读取规则：搜索条件行缺少 `id`、`directionId`、非空 `keyword`、合法 `cityScope` 或 `updatedAt` 时跳过；方向名称缺失时返回空字符串；文本字段为 `null` 时返回空字符串并去除首尾空白；`enabled` 为 `null` 时返回 `false`。

### 2.4 创建搜索条件

`POST /api/search-conditions`

请求体：

| 字段 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| directionId | number | 是 | 方向ID |
| keyword | string | 是 | 关键词 |
| cityScope | string | 是 | `NATIONAL` 或 `CITY` |
| cityName | string | 否 | 城市 |
| experience | string | 否 | 经验要求 |
| salaryRange | string | 否 | 薪资范围 |
| enabled | boolean | 是 | 是否启用 |

### 2.5 更新搜索条件

`PUT /api/search-conditions/{id}`

请求体同创建搜索条件。

兼容规则：查询接口保留方向已停用但搜索条件自身仍有效的历史记录；创建和更新只要求 `directionId` 对应方向存在，不强制方向当前启用。一键采集只会选择当前启用方向下的启用搜索条件，因此停用方向关联的历史条件不会进入一键任务。前端编辑这类记录时应要求用户重新选择启用方向。

### 2.6 查询运行时系统配置

`GET /api/settings`

返回 `data` 字段：

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| collectorRealEnabled | boolean | 是否启用真实平台采集 |
| collectorUserDataDir | string | 授权浏览器用户数据目录 |
| collectorHeadless | boolean | 采集浏览器是否无头运行 |
| collectorTargetLimit | number | 单次采集目标岗位上限 |
| collectorPageTimeoutMs | number | 采集页面超时毫秒 |
| bossExternalCollectorEnabled | boolean | 是否启用 BOSS 直聘外部 worker 采集适配器 |
| bossExternalCollectorCommand | string | BOSS 外部 worker 本地命令 |
| bossExternalCollectorTimeoutMs | number | BOSS 外部 worker 执行超时毫秒 |
| llmProtocol | string | LLM 调用协议：`OPENAI_COMPATIBLE`、`OLLAMA`、`ANTHROPIC`、`GEMINI` |
| llmBaseUrl | string | LLM Base URL；按所选协议填写厂商或本地服务地址 |
| llmModel | string | LLM 模型名称 |
| llmApiKeyConfigured | boolean | 只读；LLM API Key 是否已配置，不回显密钥 |
| dailyCron | string | 只读；每日采集调度 cron，修改需改环境变量 `COLLECTOR_DAILY_CRON` 并重启 |

### 2.7 更新运行时系统配置

`PUT /api/settings`

请求体所有字段可选，仅提交非空字段生效，保存后立即生效、无需重启后端。LLM API Key 可通过 `llmApiKey` 写入运行时配置，但查询接口只返回 `llmApiKeyConfigured`，不会回显密钥明文；`clearLlmApiKey=true` 会清空已保存密钥并优先生效。

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| collectorRealEnabled | boolean | - |
| collectorUserDataDir | string | 最多 500 字符 |
| collectorHeadless | boolean | - |
| collectorTargetLimit | number | 1-1000 |
| collectorPageTimeoutMs | number | 1000-120000 |
| bossExternalCollectorEnabled | boolean | 启用后 BOSS 平台优先调用外部 worker |
| bossExternalCollectorCommand | string | 最多 1000 字符；启用外部 worker 时必填 |
| bossExternalCollectorTimeoutMs | number | 1000-600000 |
| llmProtocol | string | `OPENAI_COMPATIBLE`、`OLLAMA`、`ANTHROPIC`、`GEMINI` |
| llmBaseUrl | string | 最多 255 字符 |
| llmModel | string | 最多 128 字符 |
| llmApiKey | string | 最多 1000 字符；留空或不传表示不修改 |
| clearLlmApiKey | boolean | 为 `true` 时清空已保存 LLM API Key |

协议调用规则：

| 协议 | 后端调用 | API Key |
| --- | --- | --- |
| `OPENAI_COMPATIBLE` | `{llmBaseUrl}/chat/completions` | 需要 |
| `OLLAMA` | `{llmBaseUrl}/api/chat` | 不需要 |
| `ANTHROPIC` | `{llmBaseUrl}/v1/messages` | 需要 |
| `GEMINI` | `{llmBaseUrl}/v1beta/models/{llmModel}:generateContent` | 需要 |

配置以 `app_setting` 键值表持久化；启动时以环境变量默认值为种子，DB 中已存在的键覆盖环境默认值。出于安全边界考虑，环境变量中的 `LLM_API_KEY` 不会自动种子写入数据库，只有用户通过前端显式保存或清空时才写入 `app_setting`。

后端会在保存前校验跨字段配置：启用真实平台采集时必须提供真实存在、可读且为目录的浏览器用户数据目录；启用 BOSS 外部 worker 时必须有 worker 命令；LLM Base URL 必须是合法 `http/https` 地址；修改 LLM 协议、Base URL、模型或清空密钥后必须形成可调用配置，云端协议必须保留有效 API Key。校验失败返回 `VALIDATION_FAILED`，不会修改运行时 Bean，也不会写入部分配置。

### 2.8 查询系统设置可选项

`GET /api/settings/options`

返回 `llmProviders`、`browserProfiles`、`browserProfileDiscoveryMessage`、`collectionPlatformNames`、`collectionPlatforms`、`bossExternalCollectorCommandExamples` 和 `bossExternalCollectorOutputContract`。`browserProfiles` 是后端在采集服务所在机器自动检测到的可读 Chrome、Edge 或 Chromium 用户数据目录，每项包含 `browserCode`、`browserName`、`userDataDir`、`recommended` 和 `setupHint`；无结果时返回空数组，并通过 `browserProfileDiscoveryMessage` 引导到高级手动路径配置。`collectionPlatforms` 按平台给出 `supportedModes`、`recommendedMode`、是否需要授权浏览器、是否有外部 worker 入口和配置摘要。BOSS 普通推荐模式为 `AUTHORIZED_BROWSER`，外部 worker 属于高级选项。前端应使用这些结构渲染用户可读配置，避免硬编码本机路径或平台能力。

BOSS 外部 worker 只增强 BOSS 直聘平台。启用后后端执行 `bossExternalCollectorCommand`，并通过环境变量传入 `BOSS_COLLECTOR_KEYWORD`、`BOSS_COLLECTOR_CITY_NAME`、`BOSS_COLLECTOR_TARGET_LIMIT` 等上下文；worker 必须向 stdout 输出 JSON，支持 `{ "jobs": [...] }` 或岗位数组。岗位项至少需要标题、公司和详情 URL，后端会转换为 `CollectedJobItem` 后继续走统一任务、落库、技能提取和统计链路。仓库提供 `tools/boss-worker/boss_worker.py` 作为推荐包装脚本，可用于把本机安装的 `boss-zhipin-scraper` 命令输出转换成该 stdout JSON 合约。

### 2.9 测试当前 LLM 配置

`POST /api/settings/llm/test`

后端使用当前运行时配置发起一次小型技能提取请求，响应 `data`：

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| success | boolean | 当前 LLM 配置是否可用 |
| message | string | 成功提示或失败原因 |
| provider | string | 当前协议/提供方代码 |
| model | string | 当前模型 |
| extractedSkillCount | number | 测试响应中解析出的技能数量 |

## 3. 采集任务接口

### 3.1 创建采集任务

`POST /api/collection/tasks`

请求体：

| 字段 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| directionIds | number[] | 是 | 指定方向，空数组表示全部启用方向 |
| platformIds | number[] | 是 | 指定平台，空数组表示全部启用平台 |
| targetLimit | number | 否 | 每方向目标采集量，默认 300 |

响应 `data`：`CollectionTaskDetail`。

如果当前没有启用平台、没有启用方向，或选中方向下没有启用搜索条件，返回 `VALIDATION_FAILED`，不会创建无明细任务。

### 3.2 一键全范围采集

`POST /api/collection/tasks/quick-start`

请求体可为空；可选字段：

| 字段 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| targetLimit | number | 否 | 单个采集明细最多采集岗位数；不传使用系统设置默认值 |

该接口等价于选择全部启用平台、全部启用方向和全部启用搜索条件创建手动任务，适合作为前端“开始采集”主按钮。后端会先执行与 readiness 相同的逐平台静态检查，包括确认平台代码对应的 `JobPlatformCollector` 已注册；任一启用平台未通过时返回 `VALIDATION_FAILED` 且不创建任务。高级定向接口 `POST /api/collection/tasks` 仍可用于人工处理流程。

### 3.3 查询一键采集就绪状态

`GET /api/collection/tasks/readiness`

响应 `data` 包括：

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| canStartTask | boolean | 全部启用平台是否通过采集器注册与本地配置静态预检并允许创建一键采集任务 |
| canCreateTask | boolean | 是否具备创建高级定向任务的最低数据条件 |
| readyForRealCollection | boolean | 全部启用平台是否通过采集器注册与本地配置静态预检；与 `canStartTask` 一致 |
| realCollectionEnabled | boolean | 授权浏览器采集全局开关；仅启用 BOSS 外部 worker 时可为 `false` 且 `canStartTask=true` |
| browserUserDataDirConfigured | boolean | 是否填写浏览器用户数据目录 |
| browserUserDataDirExists | boolean | 目录是否存在 |
| browserUserDataDirReadable | boolean | 目录是否可读 |
| browserWindowVisible | boolean | 采集时是否显示浏览器窗口 |
| bossExternalCollectorEnabled | boolean | BOSS 外部 worker 设置是否开启 |
| bossExternalCollectorCommandConfigured | boolean | BOSS 外部 worker 命令是否已填写 |
| bossExternalCollectorCommandAvailable | boolean | 后端是否能静态确认命令入口和本地脚本路径可用 |
| bossExternalCollectorCommandCheckMessage | string | 命令静态检查结果说明 |
| enabledPlatformCount | number | 启用平台数 |
| enabledDirectionCount | number | 启用方向数 |
| enabledSearchConditionCount | number | 启用搜索条件数 |
| plannedRunCount | number | 一键采集将创建的明细数量 |
| platformReadiness | object[] | 各启用平台的 `collectionMode`、静态预检 `ready`、状态说明和下一步动作 |
| blockingReasons | string[] | 阻止一键真实采集的原因 |
| warnings | string[] | 不阻塞启动但需要用户了解的提示 |
| nextActions | string[] | 用户下一步操作建议 |

`canStartTask`、`readyForRealCollection` 和 `platformReadiness[].ready` 只表示静态配置预检通过，不保证平台登录态有效、不会出现验证码、网络可用、页面结构兼容或本次执行成功。任务创建后仍可能进入 `WAITING_MANUAL` 或 `FAILED`。

### 3.4 查询采集任务列表

`GET /api/collection/tasks`

查询参数：

| 参数 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| pageNo | number | 是 | 页码 |
| pageSize | number | 是 | 每页数量 |
| status | string | 否 | 任务状态 |
| startDate | string | 否 | 开始日期 |
| endDate | string | 否 | 结束日期 |

响应 `data.records`：`CollectionTaskSummary[]`。

### 3.5 查询采集任务详情

`GET /api/collection/tasks/{id}`

响应 `data`：`CollectionTaskDetail`。

采集任务响应中的 `totalFetched`、`totalSaved`、`pageCount`、`fetchedCount`、`savedCount` 始终返回非负数字。历史或异常数据中的 `null`、负数会按 `0` 返回；`taskNo`、`platformName`、`directionName`、`keyword`、`manualActionHint` 缺失时返回空字符串；任务或明细历史状态缺失、空白或非法时按 `FAILED` 返回，历史 `triggerType` 缺失、空白或非法时按 `MANUAL` 返回，不向前端输出非法枚举。

授权浏览器采集会按平台分页控件或受控滚动继续读取，跨页去重后最多保留 `targetLimit` 个岗位。若已经抓到岗位后才遇到登录、验证码或访问限制，明细返回 `PARTIAL_SUCCESS`，`fetchedCount`/`savedCount` 反映已保留数据，`failureType`、`failureMessage` 和 `manualActionHint` 说明后续恢复动作；已抓岗位不会因后续阻断而丢弃。

### 3.6 继续采集任务

`POST /api/collection/tasks/{id}/resume`

仅 `WAITING_MANUAL`、`PARTIAL_SUCCESS` 状态允许调用。响应 `data`：`CollectionTaskDetail`。

### 3.7 取消采集任务

`POST /api/collection/tasks/{id}/cancel`

仅 `PENDING`、`RUNNING`、`WAITING_MANUAL` 状态允许调用。响应 `data`：`CollectionTaskDetail`。

## 4. 岗位接口

### 4.1 查询岗位列表

`GET /api/jobs`

查询参数：

| 参数 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| pageNo | number | 是 | 页码 |
| pageSize | number | 是 | 每页数量 |
| directionId | number | 否 | 方向ID |
| platformId | number | 否 | 平台ID |
| skillName | string | 否 | 技能名称 |
| city | string | 否 | 城市 |
| keyword | string | 否 | 标题关键词 |
| startDate | string | 否 | 快照开始日期 |
| endDate | string | 否 | 快照结束日期 |

响应 `data.records`：`JobSummary[]`。

`JobSummary.salaryMin` 和 `JobSummary.salaryMax` 为解析后的人民币月薪金额。无法从平台薪资文本解析时返回 `null`，原始平台文本保留在 `salaryText`。

岗位列表响应会对历史脏数据做契约兜底：必填字符串字段缺失时返回空字符串，缺失的平台或方向 ID 返回 `0`。无有效快照时方向字段返回 `0` 和空名称，不返回示例岗位。

### 4.2 查询岗位详情

`GET /api/jobs/{id}`

响应 `data`：`JobDetail`，包含岗位基础信息、最新快照、技能列表和快照历史。

`JobDetail.salaryMin` 和 `JobDetail.salaryMax` 与列表口径一致，均为解析后的人民币月薪金额。

岗位详情只使用具备 `snapshotDate` 和 `createdAt` 的有效快照；没有有效快照时返回 `NOT_FOUND`。技能列表会跳过缺少技能名或分类非法的历史脏数据行，`confidence` 按 0-1 范围返回，`evidence` 和 `source` 缺失时返回空字符串。

## 5. 技能接口

### 5.1 技能排行榜

`GET /api/skills/ranking`

查询参数：

| 参数 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| directionId | number | 是 | 方向ID |
| platformId | number | 否 | 平台ID，空表示全部平台 |
| startDate | string | 是 | 开始日期 |
| endDate | string | 是 | 结束日期 |
| category | string | 否 | 技能分类 |

响应 `data`：`SkillRankingItem[]`。

统计读取时会跳过缺少技能名、规范化名、统计日期或分类非法的历史脏数据行；`jobCount`、`mentionCount` 始终按非负数返回，`avgConfidence` 保持在 0-1 区间。

### 5.2 技能趋势

`GET /api/skills/trends`

查询参数：

| 参数 | 类型 | 必填 | 含义 |
| --- | --- | --- | --- |
| directionId | number | 是 | 方向ID |
| platformId | number | 否 | 平台ID |
| skillNames | string[] | 是 | 技能名称，最多 5 个 |
| startDate | string | 是 | 开始日期 |
| endDate | string | 是 | 结束日期 |

响应 `data`：`SkillTrendSeries[]`。

趋势数据同样只使用有效统计行；缺失日期点返回 `jobCount=0`、`mentionCount=0`，不会用示例数据补齐趋势。

## 6. 看板接口

### 6.1 市场总览

`GET /api/dashboard/overview`

查询参数：

| 参数 | 类型 | 必填 |
| --- | --- | --- |
| directionId | number | 否 |
| startDate | string | 是 |
| endDate | string | 是 |

响应 `data`：`DashboardOverview`。

看板 Top 技能、平台对比和方向对比读取真实统计数据；无有效统计行时返回空数组或 0，不伪造技能、平台或方向统计。

`latestTaskStatus` 在没有任何采集任务时返回 `PENDING`；如果最新任务历史状态缺失、空白或非法，则返回 `FAILED`，不输出非法状态枚举。

### 6.2 平台对比

`GET /api/dashboard/platform-comparison`

查询参数同市场总览。响应 `data`：`PlatformComparisonItem[]`。

### 6.3 方向对比

`GET /api/dashboard/direction-comparison`

查询参数：

| 参数 | 类型 | 必填 |
| --- | --- | --- |
| startDate | string | 是 |
| endDate | string | 是 |

响应 `data`：`DirectionComparisonItem[]`。

## 7. 个人技能接口

### 7.1 查询个人技能

`GET /api/personal-skills`

查询参数：

| 参数 | 类型 | 必填 |
| --- | --- | --- |
| category | string | 否 |
| keyword | string | 否 |

响应 `data`：`PersonalSkill[]`。

响应读取规则：历史数据中缺少 `id`、`skillName`、`normalizedName`、合法 `category` 或 `updatedAt` 的个人技能行会被跳过；`currentLevel`、`targetLevel` 输出限制在 0-5，`priorityEnabled` 缺失时按 `false` 返回，`note` 缺失时返回空字符串。

### 7.2 创建个人技能

`POST /api/personal-skills`

请求体：

| 字段 | 类型 | 必填 |
| --- | --- | --- |
| skillName | string | 是 |
| category | string | 是 |
| currentLevel | number | 是 |
| targetLevel | number | 是 |
| priorityEnabled | boolean | 是 |
| note | string | 否 |

### 7.3 更新个人技能

`PUT /api/personal-skills/{id}`

请求体同创建个人技能。

### 7.4 删除个人技能

`DELETE /api/personal-skills/{id}`

响应 `data` 为 `true`。

## 8. 学习接口

### 8.1 查询学习推荐

`GET /api/learning/recommendations`

查询参数：

| 参数 | 类型 | 必填 |
| --- | --- | --- |
| directionId | number | 是 |
| startDate | string | 是 |
| endDate | string | 是 |

响应 `data`：`LearningRecommendation[]`。

响应读取规则：历史数据中缺少推荐 ID、方向 ID、技能名称、规范化名称、合法分类、统计日期或生成时间的推荐行会被跳过；规则分数字段输出限制在 0-100，等级限制在 0-5，说明文本缺失时返回空字符串。

### 8.2 生成学习推荐

`POST /api/learning/recommendations/generate`

请求体：

| 字段 | 类型 | 必填 |
| --- | --- | --- |
| directionId | number | 是 |
| startDate | string | 是 |
| endDate | string | 是 |

响应 `data`：`LearningRecommendation[]`。

生成规则：生成前会跳过关键字段缺失或分类非法的 `daily_skill_stat` 行，不会基于无效统计行伪造推荐；响应读取规则同查询学习推荐。

### 8.3 查询 3 个月学习路线

`GET /api/learning/plan`

查询参数：

| 参数 | 类型 | 必填 |
| --- | --- | --- |
| directionId | number | 是 |

响应 `data`：`LearningPlanItem[]`。

响应读取规则：历史数据中缺少计划项 ID、方向 ID、合法周次、技能名称、规范化名称、合法状态或计划日期的路线项会被跳过；等级限制在 0-5，学习目标、实践任务和验收标准缺失时返回空字符串。
