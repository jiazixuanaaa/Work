# 前端开发规格

## 1. 开发目标

前端必须按本文档和 `docs/openapi.yaml` 直接开发 V1。页面字段、接口路径、请求参数、响应字段、枚举值和状态展示不得自行改名。接口示例只用于说明正式字段含义，不作为临时数据方案。

## 2. 技术栈

- Vue 3
- TypeScript
- Vite
- Vue Router
- Pinia
- Element Plus
- ECharts
- OpenAPI TypeScript 生成工具

## 3. 工程结构

前端项目放在仓库根目录 `web/`。

```text
web
  src
    api
    assets
    components
    router
    stores
    views
    types
    utils
```

`src/api` 中的请求类型必须来自 `docs/openapi.yaml` 生成结果。

### 3.1 本地接口配置

- `VITE_API_BASE_URL` 控制浏览器 API Client 的请求基地址。开发期默认留空，使浏览器请求同源 `/api`；部署到独立 API 域名时才配置完整基地址，并由部署环境保证 CORS。
- `VITE_API_PROXY_TARGET` 只控制 Vite 开发服务器的 `/api` 代理目标，默认值为 `http://localhost:1234`。本机默认端口被其它后端进程占用时，可指向通过 `--server.port` 启动的新后端端口，无需修改源码。
- 本地后端未配置 CORS 时，不应把 `VITE_API_BASE_URL` 直接设置为另一个端口；应保持同源 `/api` 并通过 `VITE_API_PROXY_TARGET` 转发。
- 可复制 `web/.env.example` 为 `web/.env.local` 并按实际端口调整；本地环境文件已加入忽略规则，不得包含密钥或招聘平台账号信息。

## 4. 全局布局

使用后台管理布局：

- 左侧菜单宽度：220px。
- 顶部栏高度：56px。
- 顶部栏展示当前页面标题和 API 目标；API 目标应与前端实际请求基地址一致，配置 `VITE_API_BASE_URL` 时展示该值，未配置时展示同源 `/api` 口径，不写死后端地址；API 目标过长时应在顶部栏内省略并通过标题提示保留完整值。
- 主内容区 padding：20px。
- 页面背景色：`#f5f7fa`。
- 内容容器使用白色背景、1px 边框、8px 圆角。
- 表格、筛选区、图表区保持清晰分区，不使用装饰性渐变。
- 页面不使用固定全局最小宽度；窄屏下后台侧栏折叠为顶部横向可滚动菜单，顶部栏、页面标题和动作按钮允许换行，主内容区 padding 收缩为 12px。
- 筛选项、指标卡片、两列内容区和详情描述列表应具备响应式兜底；窄屏下筛选控件占满行宽，两列内容改为单列，描述列表改为上下排列，避免文本或按钮互相挤压。
- 表单弹窗宽度应受视口约束，窄屏下不超过 `100vw - 24px`；弹窗内表单标签改为顶部排列，采集任务详情抽屉在窄屏下使用全宽，避免固定弹层宽度导致横向溢出。
- 表格整体宽度不应撑破内容容器；含固定操作列的宽表在窄屏下应降级为普通横向滚动表格，避免固定列遮挡正文内容。
- 分页控件不应撑破内容容器；窄屏下页码、每页数量和跳转输入允许换行并左对齐，避免固定右对齐导致横向溢出。
- ECharts 图表组件应监听自身容器尺寸变化和窗口 resize；布局折叠、窄屏切换或图表配置更新后应主动重排，避免图表画布停留在旧宽度；方向、平台和技能名称较长时，图表应通过图例、类目轴标签倾斜或可滚动图例降低重叠风险。

## 5. 菜单

| 菜单 | 路由 |
| --- | --- |
| 市场总览 | `/dashboard` |
| 技能排行榜 | `/skills/ranking` |
| 技能趋势 | `/skills/trends` |
| 岗位列表 | `/jobs` |
| 个人技能画像 | `/profile/skills` |
| 学习优先级 | `/learning/recommendations` |
| 3个月学习路线 | `/learning/plan` |
| 采集任务 | `/collection/tasks` |
| 搜索条件 | `/settings/search-conditions` |
| 系统设置 | `/settings/system` |

浏览器标签页标题应随当前路由 `meta.title` 更新为“页面标题 - Boss Radar”；详情页等非菜单路由应在路由元信息中指定所属菜单，保证左侧菜单高亮落在对应业务入口。

未匹配的前端路径应在后台布局内展示“页面不存在”兜底页，提供返回 `/dashboard` 的操作，不应渲染为空白页面。

## 6. 全局格式

| 类型 | 展示规则 |
| --- | --- |
| 日期 | `YYYY-MM-DD`；OpenAPI `format: date` 的纯日期字符串按原值展示，不按浏览器时区转换 |
| 日期时间 | `YYYY-MM-DD HH:mm:ss` |
| 金额 | `¥12,000` |
| 薪资区间 | `¥12,000 - ¥20,000`，仅用于后端已解析的人民币月薪数值 |
| 百分比 | `12.34%`，非有限数字显示 `-` |
| 分数 | 保留 2 位小数，非有限数字显示 `-` |
| 技能等级 | `0 不会`、`1 了解概念`、`2 能按教程使用`、`3 能在项目中熟练使用`、`4 有完整项目经验`、`5 能独立设计、排障和优化` |
| 规范化技能名 | 当接口返回 `normalizedName` 且与 `skillName` 不同时，在技能名下方以 `规范：{normalizedName}` 辅助展示 |
| 空文本 | `-`，包括 `null`、`undefined`、空字符串和全空白字符串 |
| 平台聚合 | `全部平台` |

表格中可能较长的真实文本字段应设置稳定列宽并使用表格溢出提示展示完整内容，避免真实后端数据撑乱横向布局。适用字段包括采集失败原因、人工处理提示、岗位技能证据句、岗位快照原始标题/描述、学习目标、实践任务、验收方式、个人技能备注和搜索条件自由文本。

日期范围筛选默认近 30 天；如果用户清空日期范围，或日期范围控件处于不完整/非 `YYYY-MM-DD` 值状态，下一次查询或生成操作应恢复近 30 天后再请求接口。技能趋势页清空日期范围时不得由候选技能刷新逻辑立即恢复日期并自动请求。

当页面存在必选筛选项时，用户主动点击查询或生成操作但未选择必选项，前端应提示缺失字段并阻止请求；页面初始化阶段可保持静默空态，避免字典为空或加载失败时误报为后端无数据。

文本类必填表单项应按去除首尾空白后的内容判断是否为空；提交创建或更新请求前，文本字段应去除首尾空白，避免前端放行后端 `NotBlank` 会拒绝的空白输入。

岗位接口中的 `salaryText` 是平台原始薪资文本；`salaryMin` 和 `salaryMax` 是后端解析后的人民币月薪金额，无法解析时为 `null`。岗位列表和详情的薪资字段优先展示原始平台文本，并在存在解析值时追加解析后的月薪区间；展示数值化薪资区间或平均月薪时使用解析后的数值字段。若前端收到异常的 `salaryMin > salaryMax`，应按无解析薪资处理，不展示倒置区间。

自由文本筛选项在请求前应去除首尾空白；如果去除后为空，则不作为查询参数提交。多值文本筛选应去除首尾空白、过滤空值，并按页面限制去重和截断。

表单文本长度校验应与 `docs/openapi.yaml` 的 `maxLength` 保持一致，并按提交前去除首尾空白后的文本长度判断。

分页接口列表页切换每页数量时应回到第 1 页；如果后端返回 `total > 0` 但当前页 `records` 为空，前端应按 `total` 和 `pageSize` 回退到最后一页重新请求，避免真实数据变化后停留在空页。

## 7. 全局状态

### 7.1 Loading

接口请求中展示 Element Plus `ElSkeleton` 或表格 `loading`。按钮请求中禁用按钮并展示加载状态。

同一页面中存在多个互不依赖的按钮操作时，loading 应按具体动作区分，避免一个动作让其他动作按钮进入加载态。

创建、更新、删除、取消、继续、生成等有副作用的按钮动作，除展示 loading 外，函数入口也应检查对应 loading 状态并直接返回，避免极快重复触发造成重复请求。

同一列表中存在多条记录级操作时，按钮 loading 应绑定到具体动作和记录，避免一个记录的操作让其他记录按钮进入加载态。

同一数据区域存在多个可能并发的接口请求时，前端应忽略已过期响应，只允许最新请求写入页面数据和错误状态；分页接口的空页回退重试也应基于发起请求时的参数快照判断。

查询型页面在用户修改筛选条件后，应立即清空当前筛选结果、清理旧查询错误并废弃对应数据区域的在途旧查询响应，避免旧结果继续以新筛选条件的上下文展示。除技能趋势候选刷新等页面规格明确要求的行为外，筛选变化本身不自动重新请求，下一次主动查询或生成时再按新条件请求接口。

表单保存按钮应在校验阶段到接口返回期间保持互斥，避免快速重复点击发出重复创建或更新请求；保存中应禁用弹窗取消、右上角关闭、遮罩关闭和 Esc 关闭，避免旧保存响应影响用户重新打开的表单。

平台和方向字典由全局 Store 统一加载；同一时刻的重复加载应复用进行中的请求，成功返回后即使可用字典为空数组也视为已加载，失败时保留错误状态并允许后续页面通过 Store 的统一重试入口再次加载。

依赖平台或方向字典的页面，在字典加载中应禁用对应下拉控件和依赖字典的查询、生成、创建、保存等动作入口，并在按钮上合并展示加载状态，避免字典未返回时误触发空方向、空平台或误提示；页面顶部 actions 和弹窗 footer 中的依赖字典按钮同样适用。

如果平台或方向字典曾加载失败且尚未成功加载，依赖字典的页面在用户再次触发查询、生成、创建、保存等动作时应先重试加载字典；重试仍失败时停止当前业务动作并继续展示字典错误，不应继续调用依赖字典的业务接口。重试成功后，如果当前动作依赖必选方向但用户仍未选择方向，应提示“请选择方向”并阻止请求，不得静默使用第一个可用方向替用户继续当前动作。

### 7.2 Empty

接口成功但列表为空时展示空状态文案：

- 岗位为空：`当前筛选条件下没有岗位数据`
- 技能为空：`当前范围内没有技能统计数据`
- 推荐为空：`暂无学习推荐，请先生成推荐`
- 学习路线为空：`暂无学习路线，请先生成学习推荐`
- 采集任务为空：`当前筛选条件下没有采集任务`
- 采集明细为空：`暂无采集明细`
- 个人技能为空：`暂无个人技能，请先添加技能`
- 搜索条件为空：`暂无搜索条件，请先新建搜索条件`
- 岗位技能提取为空：`暂无技能提取结果`
- 岗位快照为空：`暂无岗位快照`
- 看板方向对比为空：`当前范围内没有方向对比数据`
- 看板平台对比为空：`当前范围内没有平台对比数据`

### 7.3 Error

接口失败时展示 `ElAlert`，内容格式：

```text
请求失败：{message}（{code}）
```

前端 API Client 应将后端错误包、生成客户端抛出的 `body` 错误、普通 `code/message` 对象、字符串错误和非对象异常统一归一化为 `{ code, message }` 后交给页面展示。无法识别的错误使用 `INTERNAL_ERROR` 和 `请求失败` 兜底，错误处理本身不得再次抛出异常。

### 7.4 采集状态标签

| 状态 | 颜色 | 文案 |
| --- | --- | --- |
| PENDING | info | 待执行 |
| RUNNING | primary | 执行中 |
| WAITING_MANUAL | warning | 等待人工处理 |
| SUCCESS | success | 成功 |
| PARTIAL_SUCCESS | warning | 部分成功 |
| FAILED | danger | 失败 |
| CANCELED | info | 已取消 |

### 7.5 采集失败类型

| 类型 | 文案 |
| --- | --- |
| LOGIN_REQUIRED | 需要登录 |
| CAPTCHA_REQUIRED | 需要验证码 |
| ACCESS_LIMITED | 访问受限 |
| PAGE_STRUCTURE_CHANGED | 页面结构变化 |
| NETWORK_ERROR | 网络错误 |
| UNKNOWN | 未知错误 |

## 8. 页面规格

### 8.1 `/dashboard` 市场总览

接口：

- `GET /api/dashboard/overview`
- `GET /api/dashboard/platform-comparison`
- `GET /api/dashboard/direction-comparison`

筛选：

- 日期范围，默认近 30 天。
- 方向，下拉数据来自 `GET /api/directions`。

展示：

- 今日采集岗位数：`todayJobCount`
- 今日新增快照数：`todaySnapshotCount`
- 技能总数：`skillCount`
- 高优先级学习项数量：`highPriorityRecommendationCount`
- 最近一次采集状态：`latestTaskStatus`
- 技能热度 Top 10：使用 `topSkills`，展示 `rankNo`、`skillName`、`category`、`jobCount`、`mentionCount`、`avgConfidence`、`avgSalaryMin`/`avgSalaryMax` 和 `trendChangeRate`；技能列在有差异时辅助展示 `normalizedName`
- 方向对比：使用 `direction-comparison` 展示带图例的柱状图和明细表，方向名称较长时类目轴标签倾斜显示；明细包含 `directionId`、`directionName`、`jobCount`、`skillCount`、`avgSalaryMax` 和 `topSkillNames`。
- 平台对比：使用 `platform-comparison` 展示带图例的柱状图和明细表，平台名称较长时类目轴标签倾斜显示；明细包含 `platformId`、`platformName`、`jobCount`、`skillCount` 和 `avgSalaryMax`。

操作：

- 点击“生成学习推荐”调用 `POST /api/learning/recommendations/generate`；由于生成接口要求明确方向，未选择方向时提示“请选择方向”并阻止请求，不使用方向字典首项兜底。
- 点击“一键采集”前先调用 `GET /api/collection/tasks/readiness`；仅当前响应 `canStartTask=true` 时调用 `POST /api/collection/tasks/quick-start`，否则展示后端 `blockingReasons` 并引导到 `/collection/tasks`。创建成功后跳转 `/collection/tasks?taskId={id}` 并打开新任务详情。该入口覆盖全部启用平台、方向和搜索条件，不受看板方向筛选限制；后端仍会再次校验，前端不能把预检查当作唯一保护。
- “生成学习推荐”和“一键采集”使用独立 loading 状态，任一操作失败时清理旧错误后展示当前错误；生成学习推荐返回时如果方向或日期范围已不同于发起请求时的范围，应忽略该响应，不再弹出旧筛选条件下的成功/空结果提示或触发看板刷新；一键采集创建任务返回前如果用户已离开看板页面，应忽略该响应，不再弹出成功提示、跳转采集任务页或写入错误状态。
- 总览查询存在并发请求时，只允许最新一次查询响应更新总览、方向对比和平台对比数据；如果请求返回时方向或日期范围已不同于发起请求时的范围，也应忽略该响应，避免旧看板数据覆盖用户刚切换筛选后的结果。

### 8.2 `/skills/ranking` 技能排行榜

接口：

- `GET /api/skills/ranking`

筛选：

- 方向：必选。
- 平台：可选，空值表示全部平台。
- 日期范围：默认近 30 天。
- 分类：可选。

表格列：

| 列 | 字段 |
| --- | --- |
| 排名 | `rankNo` |
| 技能 | `skillName`，并在有差异时辅助展示 `normalizedName` |
| 分类 | `category` |
| 岗位数 | `jobCount` |
| 提及次数 | `mentionCount` |
| 平均置信度 | `avgConfidence`，按百分比展示 |
| 平均月薪 | `avgSalaryMin` + `avgSalaryMax` |
| 趋势变化 | `trendChangeRate` |

技能排行页面初始化只加载字典并保持静默空态，不自动选择第一个方向，也不自动查询排行。用户主动查询时必须先选择方向，否则提示“请选择方向”并阻止请求。技能排行查询存在并发请求时，只允许最新一次请求更新列表和错误状态；如果请求返回时方向、平台、分类或日期范围已不同于发起请求时的范围，也应忽略该响应，避免旧排行覆盖用户刚切换筛选后的结果；页面卸载后返回的排行响应不再写入列表、错误状态或 loading 状态。

### 8.3 `/skills/trends` 技能趋势

接口：

- `GET /api/skills/trends`

筛选：

- 方向：必选。
- 技能：最多选择 5 个；候选项优先使用同方向、平台和日期范围下 `GET /api/skills/ranking` 返回的技能。页面不自动选择第一个方向；用户选择方向并刷新候选后，如当前技能为空且有排行数据，可默认选取前 5 个候选技能。候选项在有差异时辅助展示 `normalizedName`，仍允许手动输入。
- 平台：可选。
- 日期范围：默认近 30 天；清空后不自动刷新候选技能，下一次查询时恢复近 30 天后再刷新候选和趋势。
- 候选技能请求和趋势查询请求分别只接受最新响应；候选技能响应返回时，如果方向、平台或日期范围已不同于发起请求时的范围，应忽略该响应；趋势响应返回时，如果方向、平台、技能名列表或日期范围已不同于发起请求时的范围，应忽略该响应。筛选条件变化时应清空当前趋势图并让旧趋势响应失效；技能选择变化时即使尚未点击查询，也应立即清空旧趋势图，避免旧图表被误读为新技能列表的结果；页面卸载后返回的候选技能或趋势响应不再写入候选项、趋势图、明细、错误状态或 loading 状态。

图表：

- ECharts 折线图。
- X 轴：`statDate`。
- Y 轴：`jobCount`。
- Series：每个 `skillName` 一条线；当 `normalizedName` 与 `skillName` 不同时，图例辅助展示规范化名称；图例使用可滚动模式，避免多个长技能名互相重叠。

趋势明细表：

| 列 | 字段 |
| --- | --- |
| 日期 | `statDate` |
| 技能 | `skillName`，并在有差异时辅助展示 `normalizedName` |
| 分类 | `category` |
| 岗位数 | `jobCount` |
| 提及次数 | `mentionCount` |

### 8.4 `/jobs` 岗位列表

接口：

- `GET /api/jobs`

筛选：

- 方向、平台、技能、城市、关键词、日期范围。

表格列：

| 列 | 字段 |
| --- | --- |
| ID | `id` |
| 岗位名称 | `title` |
| 公司 | `companyName` |
| 平台 | `platformName` + `platformId` |
| 方向 | `directionName` + `directionId` |
| 城市 | `city` |
| 薪资 | `salaryText` + `salaryMin` + `salaryMax` |
| 经验 | `experienceRequirement` |
| 学历 | `educationRequirement` |
| 最近采集 | `lastSeenAt` |

操作：

- 点击岗位名称进入 `/jobs/:id`。
- 点击详情链接打开 `detailUrl`；`detailUrl` 去除首尾空白后为空时显示 `-`，不渲染外链。
- 岗位分页查询存在并发请求时，只允许最新一次请求更新列表、总数和错误状态；如果请求返回时分页、方向、平台、技能、城市、关键词或日期范围已不同于发起请求时的范围，也应忽略该响应；空页回退按发起请求时的分页参数判断；页面卸载后返回的岗位分页响应不再写入列表、总数、错误状态或 loading 状态。

### 8.5 `/jobs/:id` 岗位详情

接口：

- `GET /api/jobs/{id}`

路由参数：

- `id` 必须是正整数；无效时前端展示本地校验错误，不请求后端。
- 同一页面实例中 `id` 变化时应重新加载岗位详情。
- 同一页面实例中快速切换 `id` 时，只允许最新详情请求写入页面数据和错误状态；页面卸载后返回的详情响应不再写入详情、错误状态或 loading 状态。
- 岗位详情加载失败时只展示统一 API 错误提示，不再额外叠加空状态；仅在无错误且无详情数据时展示“暂无岗位详情”。

展示：

- 岗位基础信息，包含岗位 `id`。
- 岗位基础信息中的平台和方向展示名称，并辅助展示 `platformId` 和 `directionId`。
- 原始描述 `latestSnapshot.rawDescription`。
- 技能提取结果表格。
- 快照历史列表，展示 `id`、`snapshotDate`、`rawTitle`、`rawDescription` 和 `createdAt`。

技能表格列：

| 列 | 字段 |
| --- | --- |
| ID | `id` |
| 技能 | `skillName`，并在有差异时辅助展示 `normalizedName` |
| 分类 | `category` |
| 置信度 | `confidence`，按百分比展示 |
| 证据句 | `evidence` |
| 来源 | `source` |

### 8.6 `/profile/skills` 个人技能画像

接口：

- `GET /api/personal-skills`
- `POST /api/personal-skills`
- `PUT /api/personal-skills/{id}`
- `DELETE /api/personal-skills/{id}`

表格列：

| 列 | 字段 |
| --- | --- |
| ID | `id` |
| 标准技能 ID | `skillId` |
| 技能 | `skillName`，并在有差异时辅助展示 `normalizedName` |
| 分类 | `category` |
| 当前等级 | `currentLevel` |
| 目标等级 | `targetLevel` |
| 是否参与推荐 | `priorityEnabled` |
| 备注 | `note` |
| 更新时间 | `updatedAt` |

数据规则：

- `skillId` 为可空字段。后端会在技能名称规范化值和分类同时命中启用的 `skill_catalog` 时返回标准技能 ID；未命中时返回 `null`。前端在表格中展示该字段，未关联时按全局空文本规则显示 `-`。

操作：

- 点击“添加技能”打开新建弹窗。
- 点击“编辑”打开编辑弹窗。
- 点击“删除”二次确认后调用 `DELETE /api/personal-skills/{id}`，删除按钮 loading 按技能 ID 绑定，删除确认弹窗打开期间和删除请求中均按当前技能 ID 锁定删除动作，禁用同一行编辑和其他行删除按钮。

表单校验：

- 技能名称必填，最多 100 字。
- 当前等级和目标等级必须是 0-5 之间的整数，前端保存前按 OpenAPI 范围约束校验。
- 备注最多 1000 字。
- 查询个人技能存在并发请求时，只允许最新一次请求更新列表和错误状态；如果请求返回时分类或关键词已不同于发起请求时的筛选条件，也应忽略该响应；保存按钮从表单校验阶段开始互斥，保存中禁用弹窗关闭入口；页面卸载后返回的列表、保存或删除响应不再写入列表、错误、loading、弹窗状态，也不再弹出成功提示。

### 8.7 `/learning/recommendations` 学习优先级

接口：

- `GET /api/learning/recommendations`
- `POST /api/learning/recommendations/generate`

筛选：

- 方向：必选。
- 日期范围：默认近 30 天。

表格列：

| 列 | 字段 |
| --- | --- |
| 排名 | 前端按 `priorityScore` 倒序显示序号 |
| 推荐 ID | `id` |
| 方向 | `directionName` + `directionId` |
| 技能 | `skillName`，并在有差异时辅助展示 `normalizedName` |
| 分类 | `category` |
| 优先级分 | `priorityScore` |
| 市场热度 | `marketHeatScore` |
| 趋势增长 | `trendGrowthScore` |
| 个人差距 | `personalGapScore` |
| 薪资信号 | `salarySignalScore` |
| 基础权重 | `foundationWeightScore` |
| 当前等级 | `currentLevel` |
| 目标等级 | `targetLevel` |
| 统计区间 | `statStartDate` + `statEndDate` |
| 生成时间 | `generatedAt` |
| 市场证据 | `evidenceSummary` |
| 解释 | `aiExplanation` |

学习优先级页面初始化只加载字典并保持静默空态，不自动选择第一个方向，也不自动查询推荐。用户主动查询或生成时必须先选择方向，否则提示“请选择方向”并阻止请求。查询和生成学习推荐可能并发时，只允许最新一次查询或生成结果更新推荐表格和错误状态；如果请求返回时方向或日期范围已不同于发起请求时的范围，也应忽略该响应，避免旧响应覆盖用户刚生成、刚查询或刚切换筛选后的结果；页面卸载后返回的查询或生成响应不再写入表格、错误状态或弹出成功/空结果提示。

### 8.8 `/learning/plan` 3个月学习路线

接口：

- `GET /api/learning/plan`

筛选：

- 方向：必选。

展示：

- 按 `weekNo` 分组。
- 每周展示计划 ID、技能、来源方向、方向 ID、推荐 ID、当前等级、目标等级、学习目标、实践任务、验收方式和状态；技能名在有差异时辅助展示 `normalizedName`，来源列使用 `directionName`、`directionId` 和 `recommendationId`。

操作：

- V1 只展示计划，不提供状态修改接口。
- 3 个月学习路线页面初始化只加载字典并保持静默空态，不自动选择第一个方向，也不自动查询路线。用户主动查询时必须先选择方向，否则提示“请选择方向”并阻止请求。学习路线查询存在并发请求时，只允许最新一次请求更新路线和错误状态；如果请求返回时方向已不同于发起请求时的方向，也应忽略该响应，避免旧路线覆盖用户刚切换方向后的结果；页面卸载后返回的路线响应不再写入路线、错误状态或 loading 状态。

### 8.9 `/collection/tasks` 采集任务

接口：

- `POST /api/collection/tasks`
- `POST /api/collection/tasks/quick-start`
- `GET /api/collection/tasks/readiness`
- `GET /api/collection/tasks`
- `GET /api/collection/tasks/{id}`
- `POST /api/collection/tasks/{id}/resume`
- `POST /api/collection/tasks/{id}/cancel`

顶部就绪诊断：

- 页面进入时调用 `GET /api/collection/tasks/readiness`。`canCreateTask` 只表示高级定向任务具备平台/方向/条件数据，`canStartTask` 才控制普通用户一键采集。`canStartTask` 和 `platformReadiness.ready` 只表示后端静态配置预检通过，不保证招聘平台登录态、验证码、网络、页面结构或本次执行成功；任务执行后仍可能进入 `WAITING_MANUAL` 或 `FAILED`。页面除全局计数、授权浏览器采集开关、浏览器目录、BOSS worker 检查、阻塞原因和下一步建议外，必须逐项展示 `platformReadiness`：平台名称、`AUTHORIZED_BROWSER`/`EXTERNAL_WORKER` 模式、`ready`、`statusMessage` 和 `nextAction`。
- readiness 重新加载时应立即废弃上一次成功结果；请求失败时展示明确的“就绪检查失败”状态和统一 API 错误，不继续展示旧诊断。只有当前最新 readiness 请求成功且 `canStartTask=true` 时才允许点击一键采集；加载中、请求失败、尚无结果或 `canStartTask=false` 时均禁用主按钮。
- 主按钮调用 `POST /api/collection/tasks/quick-start` 创建一键全范围采集任务；创建成功后跳转 `/collection/tasks?taskId={id}` 并打开任务详情。
- 旧 `POST /api/collection/tasks` 保留为后续高级/定向采集能力，不作为普通用户主入口。

列表列：

| 列 | 字段 |
| --- | --- |
| ID | `id` |
| 任务号 | `taskNo` |
| 触发方式 | `triggerType` |
| 日期 | `taskDate` |
| 状态 | `status` |
| 抓取数 | `totalFetched` |
| 保存数 | `totalSaved` |
| 失败原因 | `failureMessage` |
| 开始时间 | `startedAt` |
| 结束时间 | `finishedAt` |

详情页展示明细：

- 任务基础信息展示任务 ID、任务号、触发方式、任务日期、状态、开始时间、结束时间、抓取数、保存数、失败原因、创建时间和更新时间。
- 采集明细展示运行 ID、平台、平台 ID、方向、方向 ID、关键词、搜索条件 ID、状态、页数、抓取数、保存数、失败类型、失败原因、人工处理提示、开始时间和结束时间。
- 支持通过 `taskId` 查询参数自动打开指定任务详情，例如 `/collection/tasks?taskId=1`。
- `taskId` 查询参数必须是正整数；无效时前端展示本地校验错误，不请求任务详情接口。
- 当路由中的 `taskId` 查询参数被移除时，应关闭当前任务详情抽屉并废弃已发出的详情请求，保持浏览器前进/后退与页面状态一致。
- 创建、打开、切换或关闭任务详情时，应忽略已过期的详情请求响应，避免旧响应覆盖当前抽屉状态或重新写入已关闭详情；页面卸载后，未完成的列表查询、一键全范围采集创建和详情请求响应不得再写入页面状态或改写当前路由。

操作规则：

- 列表和详情抽屉中，`WAITING_MANUAL`、`PARTIAL_SUCCESS` 状态展示“继续任务”按钮。
- 列表和详情抽屉中，`PENDING`、`RUNNING`、`WAITING_MANUAL` 展示“取消任务”按钮。
- 继续和取消任务的 loading 状态按任务 ID 区分，即使多个不同任务并发操作也不能互相覆盖 loading 状态；同一任务正在继续时禁用取消按钮，同一任务正在取消或等待取消确认时禁用继续按钮；一键全范围采集按钮只展示创建任务自身的 loading。
- 继续和取消任务接口返回的任务详情只应更新当前已打开且同 ID 的详情抽屉；列表行操作不得隐式切换详情抽屉选中任务，列表状态通过重新加载列表更新；页面卸载后返回的继续/取消响应不再弹出成功提示、写入错误状态或触发列表刷新。
- 采集任务分页查询存在并发请求时，只允许最新一次请求更新列表、总数和错误状态；如果请求返回时分页、状态或日期范围已不同于发起请求时的范围，也应忽略该响应；空页回退按发起请求时的分页参数判断。

### 8.10 `/settings/search-conditions` 搜索条件

接口：

- `GET /api/search-conditions`
- `POST /api/search-conditions`
- `PUT /api/search-conditions/{id}`

表格列：

| 列 | 字段 |
| --- | --- |
| ID | `id` |
| 方向 ID | `directionId` |
| 方向 | `directionName` |
| 关键词 | `keyword` |
| 城市范围 | `cityScope` |
| 城市 | `cityName` |
| 经验 | `experience` |
| 薪资 | `salaryRange` |
| 启用 | `enabled` |
| 更新时间 | `updatedAt` |

搜索条件查询存在并发请求时，只允许最新一次请求更新列表和错误状态；如果请求返回时方向或启用状态已不同于发起请求时的筛选条件，也应忽略该响应；保存按钮从表单校验阶段开始互斥，保存中禁用弹窗关闭入口；页面卸载后返回的列表或保存响应不再写入列表、错误、loading、弹窗状态，也不再弹出成功提示。
新建搜索条件依赖方向字典；如果方向字典重试后仍未加载成功，不打开新建弹窗并继续展示字典错误；如果方向字典加载成功但没有可用方向，提示“暂无可用方向，无法新建搜索条件”；如果有可用方向，新建表单仍不默认选择第一个方向，用户保存前必须显式选择方向；页面卸载后完成的字典重试不再打开新建弹窗或弹出无可用方向提示。
编辑搜索条件同样依赖当前启用方向字典；如果原记录 `directionId` 不在当前启用方向字典中，弹窗应提示“当前方向已停用或不可用，请重新选择启用方向”，清空方向选择并要求用户重新选择启用方向后才能保存，不应静默继续保存旧停用方向。

表单校验：

- 方向必选，且必须属于当前启用方向字典。
- 关键词必填，最多 100 字。
- `cityScope = CITY` 时城市必填，城市最多 64 字。
- 经验和薪资最多 64 字。
- `cityScope = NATIONAL` 时城市字段应清空后提交。

### 8.11 `/settings/system` 系统设置

接口：

- `GET /api/settings`
- `GET /api/settings/options`
- `PUT /api/settings`
- `POST /api/settings/llm/test`

页面应重构为面向普通使用者的配置中心，不直接把工程字段堆给用户。推荐分为三组：

1. `AI 技能提取服务`：用于配置岗位技能提取模型。
2. `招聘平台采集`：用于配置真实平台采集运行方式。
3. `保存后如何开始`：说明保存后应到“搜索条件”和“采集任务/市场总览”启动采集。

LLM 配置字段包括 `llmProtocol`、`llmBaseUrl`、`llmModel`、`llmApiKey` 和 `clearLlmApiKey`。前端必须从 `docs/openapi.yaml` 重新生成类型后开发。`llmProtocol` 枚举：

| 值 | 后端调用方式 | API Key |
| --- | --- | --- |
| `OPENAI_COMPATIBLE` | `POST {llmBaseUrl}/chat/completions` | 必填 |
| `OLLAMA` | `POST {llmBaseUrl}/api/chat` | 不需要 |
| `ANTHROPIC` | `POST {llmBaseUrl}/v1/messages` | 必填 |
| `GEMINI` | `POST {llmBaseUrl}/v1beta/models/{llmModel}:generateContent` | 必填 |

AI 服务选择应优先读取 `GET /api/settings/options` 的 `llmProviders` 渲染，避免前端硬编码厂商配置。后端当前返回的典型选项包括：

| 页面选项 | llmProtocol | 默认 Base URL | 示例模型 |
| --- | --- | --- | --- |
| DeepSeek | `OPENAI_COMPATIBLE` | `https://api.deepseek.com/v1` | `deepseek-chat` |
| OpenAI | `OPENAI_COMPATIBLE` | `https://api.openai.com/v1` | `gpt-4.1-mini` |
| 通义千问 DashScope | `OPENAI_COMPATIBLE` | `https://dashscope.aliyuncs.com/compatible-mode/v1` | `qwen-plus` |
| 硅基流动 | `OPENAI_COMPATIBLE` | `https://api.siliconflow.cn/v1` | 按控制台模型 ID |
| 本地 Ollama | `OLLAMA` | `http://localhost:11434` | `qwen2.5:7b` |
| Anthropic Claude | `ANTHROPIC` | `https://api.anthropic.com` | `claude-3-5-haiku-latest` |
| Google Gemini | `GEMINI` | `https://generativelanguage.googleapis.com` | `gemini-1.5-flash` |
| 其他 OpenAI 兼容服务 | `OPENAI_COMPATIBLE` | 用户填写 | 按厂商模型 ID |

普通用户配置区默认展示厂商、模型、API Key 状态和云端厂商的 API Key 输入。厂商预设已提供 Base URL 时将 Base URL、协议详情、模型示例和清空密钥放入“高级连接设置”；“其他 OpenAI 兼容服务”的 Base URL 必须直接展示并要求用户填写。切换到不同云端厂商后不得默认沿用旧厂商密钥，页面应提示并要求重新填写 API Key；切回原厂商时可继续保留后端已保存密钥。

页面必须提供“保存并测试 AI”操作：先调用 `PUT /api/settings` 保存当前表单，成功后再调用 `POST /api/settings/llm/test`。测试接口没有请求体，只测试后端当前已保存配置，不得让用户误以为未保存输入已参与测试。测试成功时展示 provider、model 和解析出的技能数量；失败时展示后端返回的失败原因，避免用户只能等技能提取任务失败才知道配置问题。

采集配置字段包括 `collectorRealEnabled`、`collectorUserDataDir`、`collectorHeadless`、`collectorTargetLimit`、`collectorPageTimeoutMs`、`bossExternalCollectorEnabled`、`bossExternalCollectorCommand`、`bossExternalCollectorTimeoutMs`。普通模式必须读取 `GET /api/settings/options` 的 `browserProfiles`，把自动发现的 Chrome、Edge、Chromium 用户目录展示为“采集浏览器”选择控件，并展示 `browserProfileDiscoveryMessage` 和选中项的 `setupHint`。已有保存路径优先；没有保存路径时才选择 `recommended=true`，再兜底首项。路径匹配在 Windows 下忽略大小写和末尾分隔符；已保存路径未命中检测项时仍需保留为当前自定义路径，不能静默切换到推荐项。

手动编辑 `collectorUserDataDir` 只放入“采集参数与平台能力”高级区，并给出示例：

- Chrome：`C:\Users\你的用户名\AppData\Local\Google\Chrome\User Data`
- Edge：`C:\Users\你的用户名\AppData\Local\Microsoft\Edge\User Data`

页面应使用 `GET /api/settings/options` 的结构化 `collectionPlatforms` 展示平台支持范围、支持模式、推荐模式和 `setupSummary`；旧 `collectionPlatformNames` 只做兼容，不作为能力判断。无头模式不要直接展示为“无头运行”，应展示为用户可理解的“显示浏览器窗口运行”，并在提交时反向映射到 `collectorHeadless`。

普通用户采集配置默认只展示真实采集开关和采集浏览器选择。没有自动发现项时展示后端发现消息和“手动填写目录”操作，展开高级区完成兜底配置，不得自动开启真实采集。显示浏览器窗口、手动浏览器目录、目标岗位上限、页面超时和平台能力表放入“采集参数与平台能力”高级区；这些字段从 `GET /api/settings` 读取后原样提交，目录或高级参数校验失败时必须自动展开对应高级区。

系统设置页需要新增“BOSS 外部采集 worker”高级配置区。该区域默认折叠，不影响普通用户完成浏览器授权采集配置；已启用或校验失败时应展开，关闭后保留已保存命令和超时，便于后续重新启用。字段含义：

- `bossExternalCollectorEnabled`：是否让 BOSS 直聘优先调用本地外部 worker。
- `bossExternalCollectorCommand`：本地 worker 命令，最多 1000 字；启用后必填。页面应展示 `GET /api/settings/options` 返回的 `bossExternalCollectorCommandExamples`，但不要自动安装或执行第三方工具。
- `bossExternalCollectorTimeoutMs`：worker 执行超时，范围 1000-600000 毫秒。

页面必须展示 `bossExternalCollectorOutputContract`，说明 worker stdout 需要输出 JSON，支持 `{ "jobs": [...] }` 或岗位数组，岗位项至少包含标题、公司和详情 URL。后端当前推荐命令示例会指向仓库内 `tools/boss-worker/boss_worker.py` 包装脚本，用于适配用户本机安装的 `boss-zhipin-scraper` 等工具。页面文案必须说明该能力只增强 BOSS 直聘，不代表智联、51job 等平台自动可用；账号密码不能填写到系统里，worker 仍需复用本机已登录浏览器会话，不能绕过验证码或风控。

完整一键采集就绪诊断由 `/collection/tasks` 调用 `GET /api/collection/tasks/readiness` 展示，其中 `platformReadiness` 是平台能力事实源。BOSS 使用已就绪外部 worker 时不依赖全局浏览器配置；智联、51job、猎聘、拉勾、脉脉及未启用 worker 的 BOSS 使用授权浏览器模式。系统设置页只负责配置和模式说明，可以提供“查看采集就绪状态”入口。普通用户主按钮调用 `POST /api/collection/tasks/quick-start`；接口在任一启用平台未就绪时返回 `VALIDATION_FAILED` 且不会创建任务。

表单校验：

- 启用真实采集时，授权浏览器用户数据目录必填。
- 浏览器用户数据目录最多 500 字。
- 单次采集目标岗位上限为 1-1000，且必须为整数。
- 采集页面超时为 1000-120000 毫秒，且必须为整数。
- 启用 BOSS 外部 worker 时，`bossExternalCollectorCommand` 必填且最多 1000 字。
- BOSS 外部 worker 超时为 1000-600000 毫秒，且必须为整数。
- `llmProtocol` 必须为 `OPENAI_COMPATIBLE`、`OLLAMA`、`ANTHROPIC` 或 `GEMINI`。
- LLM Base URL 最多 255 字，且必须是带 `http://` 或 `https://` 的合法绝对地址。
- LLM 模型名称最多 128 字。
- LLM API Key 最多 1000 字；除 `OLLAMA` 外都必填，已有 Key 时留空表示不修改；`OLLAMA` 协议不需要 Key。
- 开启清空开关后保存会清空已保存密钥；如果当前选择非 `OLLAMA` 协议，清空前必须输入新 Key 或阻止保存。

安全展示规则：

- `GET /api/settings` 不回显 LLM API Key 明文，只展示 `llmApiKeyConfigured`。
- 保存成功后应清空本地 API Key 输入框和清空开关，避免密钥残留在页面状态中。
- 真实平台账号密码不得在页面中填写或保存；授权浏览器目录只用于复用本机已登录会话。
- 页面必须明确说明系统不会绕过登录、验证码或平台风控；遇到人工处理任务时按采集任务详情继续。

交互稳定性：

- 系统设置页的刷新配置、保存配置和保存后测试 AI 动作互斥；任一动作进行中应禁用表单编辑、重置和跳转采集就绪状态入口，避免旧配置或旧测试结果覆盖用户当前操作。
- 刷新配置、保存配置和测试 AI 服务都应忽略已过期响应；页面卸载后返回的响应不得再写入配置表单、测试结果、错误状态或 loading 状态。
- 保存配置开始时应清空旧 AI 测试结果；“保存并测试 AI”必须等待 PUT 成功并应用后端响应后再调用测试接口，保存失败时不得继续测试旧配置。

## 9. 前端类型生成

前端必须从 `docs/openapi.yaml` 生成类型和请求客户端。生成后的类型文件放在：

```text
web/src/api/generated
```

手写业务封装可以放在：

```text
web/src/api/modules
```

手写封装不得改变接口字段名。

## 10. 前端验收

- 所有页面能通过正式 API Client 请求后端。
- 所有表格列和图表字段均在 `openapi.yaml` 中定义。
- 所有枚举展示文案与本文档一致。
- 请求失败时展示后端 `code` 和 `message`。
- 不出现无法追溯来源的页面字段。
