# 项目全局记忆与协作中心

## 1. 文档目的

本文档是本项目的全局协作入口，用于支持前端模型和后端模型并行开发、互相传递信息、持续迭代产品。

本文档是项目级长期记忆。所有前端模型、后端模型和通用编码模型都必须把本文档视为长期有效的项目事实源之一。只要项目存在，本文档就不能被忽略、删除、重置或当作临时说明处理。

任何模型在读取、分析、修改项目文件之前，必须先阅读本文档。完成改动后，如果影响前端、后端、接口、库表、页面、状态、字段、任务计划或产品决策，必须更新本文档对应区域。

本文档不替代正式规格文档。正式事实源如下：

- 产品需求：`docs/PRD.md`
- 技术产品说明：`docs/TECHNICAL_PRODUCT_SPEC.md`
- 数据库结构：`docs/DATABASE_SCHEMA.md`
- 后端实现规格：`docs/BACKEND_IMPLEMENTATION_SPEC.md`
- 前端实现规格：`docs/FRONTEND_SPEC.md`
- 接口说明：`docs/API.md`
- 接口契约：`docs/openapi.yaml`
- 前后端模型交互记录：`docs/AGENT_INTERACTION_LOG.md`

## 2. 当前产品目标

系统定位为“招聘市场驱动学习决策系统”。系统每天从多个招聘平台采集岗位，分析市场技能需求和趋势，再结合个人技能等级，输出学习优先级和 3 个月学习路线。

第一版目标是让前后端按正式文档完成可运行 V1，不做临时 Mock 产品，不做含糊字段，不做无法追溯来源的页面展示。

## 3. 全局协作规则

1. 读文件或改文件前，先读本文档。
2. 改动前确认相关正式规格文档，避免只凭记忆开发。
3. 前端改动写入“前端区”，后端改动写入“后端区”。
4. 接口、字段、枚举、状态、库表变化必须写入“契约变更区”。
5. 如果一端需要另一端配合，写入“跨端请求区”。
6. 如果一端和另一端发生实际沟通，必须追加到 `docs/AGENT_INTERACTION_LOG.md`。
7. 如果发现文档和代码冲突，先记录冲突，再修正文档或代码，不能静默绕过。
8. 每次完成一个可验证改动，写入“迭代日志”。
9. 本文档是长期记忆，只允许按事实更新相关区域，不允许为了简化上下文而删除历史或清空内容。

## 4. 前端区

### 4.1 当前前端状态

- 前端项目目录已初始化为 `web/`。
- 技术栈固定为 Vue 3 + TypeScript + Vite + Vue Router + Pinia + Element Plus + ECharts。
- 前端接口类型和 API Client 已接入 `docs/openapi.yaml` 生成流程，生成目录为 `web/src/api/generated`。
- 页面开发依据为 `docs/FRONTEND_SPEC.md`。
- 开发服务通过 Vite 运行，浏览器默认请求同源 `/api`；代理目标由 `VITE_API_PROXY_TARGET` 控制，默认指向 `http://localhost:1234`，可在本机默认端口被占用时切换到其它后端端口。
- 采集任务接口已具备后端联调条件；多平台采集适配器、授权浏览器采集基础和采集结果落库链路已接入。真实平台采集默认关闭，未配置授权浏览器会话或遇到登录、验证码、风控时仍会返回 `WAITING_MANUAL` 和 `manualActionHint`，前端应按现有状态规则展示人工处理提示。
- 每日采集调度已接入，调度创建的任务会通过现有采集任务接口展示为 `triggerType=SCHEDULED`；默认平台采集器仍会按合规边界进入人工处理状态。
- 岗位列表和岗位详情接口已具备后端联调条件；采集器返回真实 `CollectedJobItem` 后，后端会按平台岗位 ID 去重写入 `job_posting` 和 `job_posting_snapshot`，岗位接口会读取真实入库数据；无采集数据时仍返回真实空分页，岗位详情对不存在 ID 返回 `NOT_FOUND`，不会返回示例岗位。
- 岗位响应已补齐历史脏数据兜底：岗位/平台/方向/快照必填字符串缺失时返回空字符串，列表无有效快照时方向返回 `0` 和空名称，详情无有效快照时返回 `NOT_FOUND`，岗位技能会跳过缺少技能名或分类非法的行。
- 技能排行和技能趋势接口已具备后端联调条件；统计任务写入数据前返回真实空数组，不返回示例统计；读取 `daily_skill_stat` 时会跳过缺少关键字段或分类非法的历史脏数据行，计数和置信度按响应契约兜底。
- 技能提取服务已具备内部调用条件；岗位快照入库后可调用 `SkillExtractionService` 通过 OpenAI 兼容 LLM 客户端生成 `job_skill`。未配置 `LLM_BASE_URL` 或 `LLM_API_KEY` 时任务会失败并记录原因，不会写入假技能。
- 技能统计聚合服务已具备内部调用条件；当岗位快照和 `job_skill` 已入库后，可覆盖生成 `daily_skill_stat`，随后技能排行、趋势、看板和学习推荐会读取真实统计结果。
- 技能提取调度和技能统计调度已具备运行条件；应用已启用 Spring Scheduling，默认每 10 分钟处理最近岗位快照候选，每天 22:00 按方向和平台聚合当天技能统计。
- 看板总览、平台对比和方向对比接口已具备后端联调条件；无市场数据时数值返回 0、列表返回空数组。
- 看板 `latestTaskStatus` 在没有任何采集任务时返回 `PENDING`，最新任务历史状态缺失或非法时返回 `FAILED`，用于保持 OpenAPI 必填字段和枚举稳定；高优先级学习项暂按 `priorityScore >= 80` 统计。
- 个人技能画像接口已具备后端联调条件；`skillId` 会在技能名称规范化值和分类同时命中启用的 `skill_catalog` 时自动返回标准技能 ID，未命中时返回 `null`；读取历史数据时会跳过缺少关键字段或分类非法的画像行，等级限制在 0-5，备注缺失时返回空字符串。
- 学习推荐和 3 个月学习路线接口已具备后端联调条件；统计数据生成前返回真实空数组，生成接口不会伪造推荐或路线。排序由规则评分决定，解释文案暂为确定性规则说明；读取历史推荐和路线时会跳过缺少关键字段、非法分类、非法状态或非法周次的脏数据行，分数限制在 0-100，等级限制在 0-5。
- 未匹配的前端路径已接入后台布局内 404 兜底页，展示“页面不存在”并提供返回 `/dashboard` 的操作，避免未知路径渲染为空白页。
- 全局路由已按当前页面同步浏览器标签页标题，岗位详情等非菜单路由通过 `meta.activeMenu` 高亮所属左侧菜单入口。
- 前端全局布局已补齐窄屏响应式兜底；后台侧栏在窄屏下折叠为顶部横向菜单，页面标题/动作、筛选项、指标网格、两列内容区和描述列表会换行或改为单列，避免固定最小宽度导致小屏不可用。
- 前端弹层已补齐窄屏响应式兜底；个人技能和搜索条件表单弹窗宽度受视口约束，窄屏下表单标签改为顶部排列，采集任务详情抽屉在窄屏下使用全宽。
- 前端表格已补齐窄屏响应式兜底；宽表保持容器内横向滚动，固定操作列在窄屏下降级为普通列，避免遮挡正文内容。
- 前端分页控件已补齐窄屏响应式兜底；岗位列表和采集任务分页在窄屏下允许换行并左对齐，避免页码、每页数量和跳转输入撑破内容容器。
- 前端公共 ECharts 组件已监听自身容器尺寸变化和窗口 resize；看板方向/平台对比和技能趋势图会在布局折叠、窄屏切换或图表配置更新后自动重排。
- 前端图表长标签展示已补齐兜底；看板方向/平台柱状图展示图例并倾斜类目轴标签，技能趋势图使用可滚动图例，降低真实方向、平台或技能名称过长时的重叠风险。
- 技能趋势页已补齐技能选择变化后的旧结果失效保护；用户增删或修改技能名后会立即清空当前趋势图并废弃旧趋势请求，避免旧结果被误读为新技能列表结果。
- 系统设置页已接入 `GET/PUT /api/settings`，支持前端配置采集开关、授权浏览器目录、显示浏览器窗口运行、目标上限、页面超时、LLM 调用协议、LLM Base URL、LLM 模型和 LLM API Key；后端协议枚举已扩展为 `OPENAI_COMPATIBLE`、`OLLAMA`、`ANTHROPIC`、`GEMINI`。API Key 输入后保存生效但不会从查询接口回显，页面只展示 `llmApiKeyConfigured`，并支持显式清空已保存 API Key。
- 系统设置页已接入 `GET /api/settings/options` 和 `POST /api/settings/llm/test`，动态渲染后端返回的 LLM 厂商/协议预设、平台支持范围，并提供“测试 AI 服务”按钮；测试接口失败按 `data.success=false` 展示后端失败原因，不误判为请求异常。
- 系统设置页已接入 BOSS 外部采集 worker 配置字段，支持读取/保存 `bossExternalCollectorEnabled`、`bossExternalCollectorCommand`、`bossExternalCollectorTimeoutMs`，展示 `bossExternalCollectorCommandExamples` 和 `bossExternalCollectorOutputContract`；页面只负责配置并提供跳转 `/collection/tasks` 查看就绪状态，不重复展示完整 readiness 诊断。
- 系统设置页已接入 `GET /api/settings/options` 的结构化 `collectionPlatforms`，按平台展示代码、支持采集模式、推荐模式和配置说明；旧 `collectionPlatformNames` 仅在结构化选项为空时作为展示兜底。
- 系统设置页保存前校验已对齐 OpenAPI：浏览器用户数据目录最多 500 字，采集目标上限、页面超时和 BOSS worker 超时必须是整数且在契约范围内，LLM 协议必须属于当前枚举，避免异常值绕过输入控件后提交给后端。后端 `PUT /api/settings` 也已补齐有效配置校验，绕过前端提交不完整配置会返回 `VALIDATION_FAILED`。
- 系统设置页已补齐刷新、保存和 AI 服务测试的并发与生命周期保护：三个动作互斥，执行期间禁用表单编辑、重置和采集就绪页跳转；刷新、保存、测试及页面卸载后的旧响应不会覆盖当前配置、测试结果、错误或 loading 状态，保存开始时会清空旧测试结果。
- 系统设置页已按普通用户流程拆分基础与高级配置：默认展示 AI 厂商、模型、Key 状态/输入、真实采集开关和自动发现的浏览器选择；已有路径优先回显，首次空配置选择推荐项，未检测到浏览器时展示后端消息并开放高级手动目录。预设 Base URL、协议详情、清空 Key、窗口模式、手动目录、数量、超时、平台能力和 BOSS worker 放入按需高级区，校验失败会自动展开对应区域。
- 系统设置页 AI 操作已改为“保存并测试 AI”，先保存当前表单再测试后端运行时配置；切换不同云端厂商时要求重新填写该厂商 Key，避免把旧厂商密钥误当成可复用配置。
- 采集任务页已接入 `GET /api/collection/tasks/readiness` 和 `POST /api/collection/tasks/quick-start`，顶部展示一键采集就绪状态、范围摘要、BOSS 外部 worker 是否启用、worker 命令是否已配置、worker 命令静态检查是否可用、检查结果说明、阻塞原因、警告和下一步建议；主按钮改为一键覆盖全部启用平台、方向和搜索条件创建采集任务。
- 采集任务页 readiness 已补齐旧结果失效保护：重新检查时立即清空上一次诊断，检查失败显示“就绪检查失败”及统一 API 错误，不继续展示或使用旧结果；只有最新检查成功且 `canStartTask=true` 时一键采集按钮才可点击。
- 采集任务页已接入 `canCreateTask` 和 `platformReadiness`：区分高级定向任务最低数据条件与一键采集静态配置预检条件，并逐平台展示 `AUTHORIZED_BROWSER`/`EXTERNAL_WORKER` 模式、预检状态、状态说明和下一步动作。
- 采集任务页已明确 readiness 是静态配置预检：`realCollectionEnabled` 按授权浏览器采集开关展示，`canStartTask` 和逐平台 `ready` 不再使用“可直接采集/已就绪”文案过度承诺；登录态、验证码、网络、页面结构和实际执行结果仍由任务运行阶段确认。
- 采集任务页继续、取消任务的 loading 状态已改为按任务 ID 集合跟踪，多个不同任务并发操作时不会互相覆盖 loading 状态，同一任务仍会阻止重复继续、取消或取消确认。
- 看板页采集主入口已与后端配置闭环对齐：顶部按钮文案为“一键采集”，调用 `POST /api/collection/tasks/quick-start`，创建成功后跳转 `/collection/tasks?taskId={id}` 并打开任务详情；该入口不受看板方向筛选限制，旧 `POST /api/collection/tasks` 保留为后续高级/定向采集能力。
- 看板页一键采集已增加 readiness 预检查：只有当前 `canStartTask=true` 才继续调用 quick-start；阻塞时展示 `blockingReasons` 并提供跳转采集任务页查看逐平台状态的入口，后端 quick-start 仍会在创建前再次校验。
- 顶部栏 API 目标提示已与实际请求基地址配置对齐；配置 `VITE_API_BASE_URL` 时展示该值，未配置时展示同源 `/api` 口径，不再写死 `localhost:1234`，长地址会在顶部栏内省略并通过标题提示保留完整值。
- 前端本地联调配置已拆分：`VITE_API_BASE_URL` 只控制浏览器 API Client，`VITE_API_PROXY_TARGET` 只控制 Vite `/api` 代理；`web/.env.example` 提供模板，`.env.local` 已加入忽略规则。`npm run typecheck` 同时检查 Vue 应用和 `vite.config.ts`，`npm run build` 复用完整类型检查。
- 查询型页面已补齐筛选变化后的旧结果失效保护；市场总览、技能排行榜、岗位列表、采集任务、个人技能、搜索条件、学习优先级和 3 个月学习路线在用户修改筛选后会立即清空旧结果、清理旧查询错误并废弃对应在途旧查询响应，避免旧数据以新筛选上下文展示。
- 前端日期时间展示已固定为确定性 `YYYY-MM-DD HH:mm:ss` 本地时间拼接输出，不再依赖浏览器 `Intl.DateTimeFormat('zh-CN')` 的区域格式细节，避免不同运行时出现非规格分隔符或格式差异。
- 前端 API 错误处理已统一归一化为 `{ code, message }`；后端错误包、生成客户端 `body` 错误、普通 `code/message` 对象、字符串错误和非对象异常都会兜底展示，不让错误处理本身再次抛出异常。
- 前端字典依赖动作已对齐后端契约：平台/方向字典失败时，用户触发依赖字典的查询、生成、创建或保存会先重试字典，重试仍失败则停止业务请求并展示字典错误；方向必选页面不再静默使用首个可用方向，初始化保持空态，用户必须显式选择方向。
- 搜索条件编辑已对齐启用方向口径：后端会兼容返回和保存存在但已停用的历史方向 ID，但前端编辑弹窗只允许保存当前启用方向；原记录方向停用或不可用时会提示用户重新选择启用方向，避免不可参与一键采集的旧方向被静默续存。
- OpenAPI 已抽出 LLM 协议枚举 `LlmProtocol` 组件 schema；前端生成类型已包含 `AppSettings.llmProtocol` 和 `UpdateAppSettingsRequest.llmProtocol`，系统设置页已按该契约接入。

### 4.2 前端已完成

- 已完成正式前端规格文档。
- 已初始化 Vite + Vue 3 + TypeScript 前端工程。
- 已配置 Vue Router、Pinia、Element Plus、ECharts、后台管理布局和左侧菜单。
- 已生成 OpenAPI TypeScript 类型和 fetch API Client。
- 已实现市场总览、技能排行榜、技能趋势、岗位列表、岗位详情、个人技能画像、学习优先级、3个月学习路线、采集任务、搜索条件页面的首版正式接口接入。
- 已通过 `npm run typecheck` 和 `npm run build` 验证。
- 已按后端确认结果更新采集任务 `PARTIAL_SUCCESS` 状态的“继续任务”按钮展示条件。
- 已补充前端构建产物、依赖目录、日志和 tsbuildinfo 的 `.gitignore` 规则。
- Vite 开发服务默认可通过 `http://localhost:5173/` 访问，`/api` 默认代理到 `http://localhost:1234`；可通过 `VITE_API_PROXY_TARGET` 使用其它后端端口。
- 2026-07-08 前端通过 Vite 代理完成平台、方向、搜索条件、采集任务接口联调。
- 2026-07-08 前端通过 Vite 代理复测完成岗位、技能排行、看板和个人技能画像接口联调；岗位空分页和不存在详情已按预期返回。
- 2026-07-08 前端通过 Vite 代理完成学习推荐和 3 个月学习路线接口空状态联调；生成接口返回空数组时页面提示“当前范围内没有技能统计数据，未生成学习推荐”。
- 2026-07-08 前端已补齐采集任务、采集明细、搜索条件、学习路线、岗位技能提取和岗位快照的页面语义化空状态文案，并同步 `docs/FRONTEND_SPEC.md`。
- 2026-07-08 前端已在学习优先级页面展示 OpenAPI 已定义的 `evidenceSummary` 市场证据摘要，配合 `aiExplanation` 提升推荐可追溯性，并同步 `docs/FRONTEND_SPEC.md`。
- 2026-07-08 前端已优化技能趋势页：复用 `GET /api/skills/ranking` 在同方向、平台和日期范围下返回的技能排行作为趋势查询候选技能，用户选择方向后如候选有数据且当前技能为空可默认选取前 5 个，用户仍可手动输入技能名；后端已确认该用法符合当前 `daily_skill_stat` 统计口径。
- 2026-07-08 前端已优化看板到采集任务的工作流：看板“手动采集”创建任务成功后跳转 `/collection/tasks?taskId={id}`，采集任务页会自动打开对应任务详情；看板和采集任务页日期范围被清空时回退近 30 天。
- 2026-07-08 前端已在采集任务详情抽屉中补齐“继续任务”和“取消任务”按钮，按钮展示状态与列表操作一致，便于从详情直接处理 `WAITING_MANUAL` 或 `PARTIAL_SUCCESS` 任务。
- 2026-07-08 前端已统一个人技能等级展示：个人技能画像、学习优先级和 3 个月学习路线中的 `currentLevel`、`targetLevel` 均展示为“数字 + 等级含义”，个人技能表单改为 0-5 级下拉选择。
- 2026-07-08 前端已补齐技能排行榜、岗位列表和学习优先级页面的日期范围清空兜底；用户清空日期范围后，下一次查询或生成会恢复默认近 30 天，与看板、采集任务和技能趋势页面保持一致。
- 2026-07-08 前端已统一岗位、采集明细、搜索条件、个人技能备注和学习路线等页面的空文本展示；真实数据为空字符串或 null 时按全局格式显示 `-`，避免表格和详情区留白。
- 2026-07-08 前端已完成首版构建拆包优化：业务页面改为路由级懒加载，ECharts 改为按需注册柱线图相关模块，Vite 按 Vue、Element Plus、ECharts 和通用 vendor 拆分依赖；生产构建入口 JS 从约 2.14MB 降到约 7.52KB，图表依赖独立为约 332KB chunk。
- 2026-07-08 前端已完成 Element Plus 按需运行时注册：移除入口全量 `ElementPlus` 插件，新增实际使用组件注册模块，并将 `ElMessage`、`ElMessageBox` 改为深路径导入；生产构建中 Element Plus JS chunk 从约 798KB 降到约 370KB，大 chunk 告警已消除。
- 2026-07-08 前端已完成 Element Plus 样式按需导入：移除全量 `element-plus/dist/index.css`，新增实际使用组件和必要弹层/下拉依赖的 theme-chalk 样式入口；生产构建中 Element Plus CSS chunk 从约 357KB 降到约 151KB。
- 2026-07-08 前端已补齐确认弹窗和表单校验的取消/失败分支：采集任务取消、个人技能删除在用户点击返回或关闭确认框时不再继续请求接口；个人技能和搜索条件表单校验失败时不再产生未处理 Promise。
- 2026-07-08 前端已补齐个人技能和搜索条件弹窗表单的校验状态重置；用户在一次校验失败后关闭弹窗，再次新建或编辑时不再残留旧错误提示。
- 2026-07-08 前端已补齐搜索条件弹窗方向字段正整数校验；当方向字典为空导致表单兜底为 `0` 时，保存会被前端校验阻止，避免提交无效 `directionId`。
- 2026-07-08 前端已统一必选方向筛选的用户主动查询校验：技能排行、技能趋势、学习优先级和 3 个月学习路线在未选择方向时提示“请选择方向”并阻止请求，不静默使用方向字典首项，页面初始化阶段保持静默空态。
- 2026-07-08 前端已补齐看板方向对比和平台对比图表的空状态展示；后端返回空数组时页面显示明确空态文案，不再渲染空白图表区域。
- 2026-07-08 前端已补齐个人技能和搜索条件表单的文本空白输入校验；技能名称、搜索关键词和 `cityScope=CITY` 时的城市会按去除首尾空白后判断必填，保存请求会提交 trim 后的文本字段。
- 2026-07-08 前端已补齐自由文本筛选参数归一化：岗位列表的技能/城市/关键词、个人技能关键词和技能趋势手动技能名在请求前会 trim，全空白文本不作为查询条件提交，趋势技能名会过滤空值并去重。
- 2026-07-08 前端已补齐岗位详情路由参数校验和重载行为；`/jobs/:id` 的 `id` 非正整数时前端展示本地校验错误且不请求后端，同一详情组件中 `id` 变化会重新加载详情。
- 2026-07-08 前端已补齐采集任务页 `taskId` 查询参数校验；`/collection/tasks?taskId=` 非正整数时前端展示本地校验错误，不打开详情抽屉且不请求任务详情接口。
- 2026-07-08 前端已补齐采集明细 `failureType` 中文展示；`LOGIN_REQUIRED`、`CAPTCHA_REQUIRED`、`ACCESS_LIMITED` 等失败类型在详情抽屉中显示为可读文案。
- 2026-07-08 前端已补齐分页列表页边界处理；岗位列表和采集任务切换每页数量时回到第 1 页，真实数据变化导致当前页超出范围时会按 `total` 和 `pageSize` 自动回退最后一页重新请求。
- 2026-07-08 前端已补齐个人技能和搜索条件表单的 OpenAPI 长度约束校验；技能名称/关键词最多 100 字，搜索条件城市/经验/薪资最多 64 字，个人技能备注最多 1000 字，校验与提交均按 trim 后文本处理，`cityScope=NATIONAL` 时清空城市字段提交。
- 2026-07-08 前端已优化采集任务操作按钮 loading 粒度；手动采集、继续任务和取消任务分别展示自身加载态，继续/取消按任务 ID 精确绑定，避免操作单个任务时其他任务按钮同步进入加载态。
- 2026-07-08 前端已补齐采集任务取消确认期间的任务级互斥；取消确认弹窗打开期间同一任务的取消按钮展示加载态并禁用继续按钮，避免极快重复点击打开多个确认框或交叉触发继续/取消。
- 2026-07-08 前端已优化看板页操作按钮 loading 粒度；“手动采集”和“生成学习推荐”分别展示自身加载态，并在动作开始时清理旧错误提示，避免两个独立动作互相影响。
- 2026-07-08 前端已优化个人技能删除按钮 loading 粒度；删除请求按技能 ID 绑定按钮加载态，删除中禁用同一行编辑和其他行删除按钮，不再使用整表 loading 表示删除请求。
- 2026-07-08 前端已补齐个人技能删除确认期间的记录级互斥；删除确认弹窗打开期间按技能 ID 显示删除按钮 loading，并禁用其他技能删除入口，避免重复确认框或并发删除。
- 2026-07-08 前端已补齐全局空文本展示兜底；`formatEmpty` 会将全空白字符串与 `null`、`undefined`、空字符串一样展示为 `-`，避免真实后端数据中空白文本造成表格或详情区留白。
- 2026-07-08 前端已统一置信度比例展示；岗位详情技能提取 `confidence`、技能排行榜和看板 Top 技能 `avgConfidence` 均按百分比展示，学习推荐规则分数仍按 2 位小数展示。
- 2026-07-08 前端已补齐全局百分比和分数展示的非有限数字兜底；`formatPercent` 和 `formatScore` 遇到 `NaN`、`Infinity` 等异常数值时显示 `-`，避免异常统计值污染表格展示。
- 2026-07-08 前端已补齐纯日期展示兜底；OpenAPI `format: date` 的 `YYYY-MM-DD` 字符串会按原值展示，不再经过浏览器时区解析，避免偏西时区下任务日期、快照日期和学习计划日期显示为前一天。
- 2026-07-08 前端已补齐岗位外链展示兜底；岗位列表和岗位详情的 `detailUrl` 会按去除首尾空白后的结果判断是否展示外链，全空白时显示 `-` 或隐藏按钮，避免渲染无效新窗口链接。
- 2026-07-08 前端已修正技能趋势页日期范围清空行为；用户清空日期范围时不再由候选技能自动刷新逻辑立即恢复近 30 天，下一次主动查询时才按全局规则恢复默认日期范围并刷新候选和趋势。
- 2026-07-08 前端已补齐个人技能等级范围校验；个人技能表单的 `currentLevel` 和 `targetLevel` 在保存前会按 OpenAPI 约束校验为 0-5 之间的安全整数，避免异常表单状态提交越界等级。
- 2026-07-08 前端已补齐采集任务详情请求过期响应保护；创建、打开、切换或关闭任务详情抽屉时，旧的详情请求响应会被忽略，避免旧响应覆盖当前任务或重新写入已关闭详情；手动采集创建成功后会直接使用创建接口返回的任务详情并记录当前任务 ID，避免路由同步造成重复详情请求。
- 2026-07-08 前端已补齐采集任务无效 `taskId` 的详情请求失效保护；当 URL 查询参数切换为非正整数时，会同步令已发出的旧详情请求失效，避免旧响应回写已关闭抽屉或旧任务状态。
- 2026-07-08 前端已补齐采集任务 `taskId` 移除时的路由同步关闭行为；浏览器前进/后退或外部路由移除 `taskId` 时会关闭当前详情抽屉并废弃旧详情请求。
- 2026-07-08 前端已补齐采集任务继续/取消动作的详情状态一致性；接口返回的任务详情只会更新当前已打开且同 ID 的详情抽屉，列表行操作不会隐式切换隐藏或当前详情，列表数据通过重新加载列表更新。
- 2026-07-08 前端已补齐看板、学习推荐、岗位列表和采集任务列表的并发请求保护；旧响应不会覆盖最新查询或生成结果，分页空页回退按发起请求时的参数快照判断。
- 2026-07-08 前端已补齐岗位列表请求范围快照保护；岗位分页查询期间如果用户切换分页、方向、平台、技能、城市、关键词或日期范围，旧响应不会再写入岗位表格、总数或错误状态。
- 2026-07-08 前端已补齐市场总览请求范围快照保护；看板总览、平台对比和方向对比查询期间如果用户切换方向或日期范围，旧响应不会再写入看板数据或错误状态。
- 2026-07-08 前端已补齐看板生成学习推荐请求范围快照保护；看板生成推荐期间如果用户切换方向或日期范围，旧响应不会再弹出旧筛选条件下的成功/空结果提示或触发看板刷新。
- 2026-07-08 前端已补齐学习优先级请求范围快照保护；查询或生成学习推荐期间如果用户切换方向或日期范围，旧响应不会再写入推荐表格或错误状态。
- 2026-07-08 前端已补齐 3 个月学习路线请求范围快照保护；学习路线查询期间如果用户切换方向，旧响应不会再写入路线分组或错误状态。
- 2026-07-08 前端已补齐技能排行榜请求范围快照保护；技能排行查询期间如果用户切换方向、平台、分类或日期范围，旧响应不会再写入排行表格或错误状态。
- 2026-07-08 前端已补齐技能趋势请求范围快照保护；候选技能查询期间如果用户切换方向、平台或日期范围，旧响应不会再写入候选项；趋势查询期间如果用户切换方向、平台、技能名列表或日期范围，旧响应不会再写入趋势图、明细或错误状态。
- 2026-07-08 前端已补齐采集任务列表请求范围快照保护；采集任务分页查询期间如果用户切换分页、状态或日期范围，旧响应不会再写入任务表格、总数或错误状态。
- 2026-07-08 前端已补齐个人技能列表请求范围快照保护；个人技能查询期间如果用户切换分类或关键词，旧响应不会再写入技能表格或错误状态。
- 2026-07-08 前端已补齐搜索条件列表请求范围快照保护；搜索条件查询期间如果用户切换方向或启用状态，旧响应不会再写入搜索条件表格或错误状态。
- 2026-07-08 前端已补齐个人技能和搜索条件表单保存中的弹窗关闭保护；保存请求进行中禁用取消、右上角关闭、遮罩关闭和 Esc 关闭，避免旧保存响应影响用户重新打开的表单。
- 2026-07-08 前端已补齐岗位详情、技能排行、技能趋势、学习路线、个人技能和搜索条件的并发请求保护；快速切换筛选或路由时旧响应不会覆盖最新状态，个人技能和搜索条件保存从表单校验阶段开始互斥。
- 2026-07-08 前端已补齐看板和采集任务页组件卸载后的异步动作失效保护；看板手动采集、采集任务手动采集/列表/详情/继续/取消在页面离开后不再弹提示、写状态、刷新列表或改写路由。
- 2026-07-08 前端已补齐学习优先级页组件卸载后的查询/生成响应保护；用户离开页面后，未完成的学习推荐查询或生成响应不再回写表格、错误状态或弹出成功/空结果提示。
- 2026-07-08 前端已补齐只读查询页组件卸载后的响应保护；岗位列表、岗位详情、技能排行榜、技能趋势和 3 个月学习路线在页面离开后，未完成请求不再回写列表/详情/图表/错误/loading 状态或弹出提示。
- 2026-07-08 前端已补齐表单页组件卸载后的异步响应保护；个人技能和搜索条件在页面离开后，未完成的列表、保存、删除或新建前字典重试不再回写页面状态、关闭弹窗、刷新列表或弹出提示。
- 2026-07-08 前端已对齐后端薪资解析字段口径；岗位列表和详情在原始 `salaryText` 后追加解析后的 `salaryMin`/`salaryMax` 月薪区间，技能排行和看板 Top 技能的平均薪资列改为“平均月薪”，薪资格式化支持单边解析值和异常数值兜底。
- 2026-07-08 前端已优化全局字典 Store；平台和方向字典加载成功后会按加载标记缓存，即使可用字典为空数组也不会重复请求，同一时刻的重复加载会复用进行中的请求，失败时保留错误状态并允许后续重试。
- 2026-07-08 前端已按后端倒置薪资区间保护补齐展示兜底；即使异常响应中出现 `salaryMin > salaryMax`，前端也按无解析薪资处理，不展示倒置区间。
- 2026-07-08 前端已抽出统一日期范围兜底工具；看板、岗位列表、采集任务、技能排行、技能趋势和学习推荐在日期范围为空、不完整或非 `YYYY-MM-DD` 时，会在下一次主动请求前恢复近 30 天，技能趋势清空日期范围时仍不会自动刷新候选技能。
- 2026-07-08 前端已补齐看板方向对比和平台对比明细表；方向对比除图表外展示方向、岗位数、技能数、平均月薪上限和热门技能，平台对比展示平台、岗位数、技能数和平均月薪上限。
- 2026-07-08 前端已补齐有副作用按钮动作的入口互斥；看板手动采集、看板生成学习推荐、学习优先级生成推荐和采集任务手动采集在对应 loading 中会直接返回，避免极快重复触发造成重复 POST 请求。
- 2026-07-08 前端已补齐学习推荐可追溯字段展示；学习优先级表格新增统计区间 `statStartDate`/`statEndDate` 和生成时间 `generatedAt`，使推荐分数能对应到明确统计窗口和生成批次。
- 2026-07-08 前端已补齐岗位技能来源展示；岗位详情技能提取结果表新增 `source` 来源列，使技能提取结果可对应 OpenAPI 已定义来源字段。
- 2026-07-08 前端已补齐规范化技能名展示；看板 Top 技能、技能排行榜、技能趋势候选和图例、岗位详情技能提取、个人技能画像、学习优先级和 3 个月学习路线在 `normalizedName` 与 `skillName` 不同时辅助展示规范化名称，便于核对技能目录归一化结果。
- 2026-07-08 前端已补齐采集任务详情时间字段展示；采集任务详情抽屉展示任务开始/结束、创建/更新时间，采集明细表展示每条运行记录的开始/结束时间，便于排查真实采集执行过程。
- 2026-07-08 前端已补齐采集明细搜索条件来源展示；采集任务详情明细表新增 `searchConditionId`，便于追踪每条平台/方向/关键词运行记录来自哪个搜索条件。
- 2026-07-08 前端已补齐看板 Top 技能趋势变化展示；市场总览技能热度 Top 10 表新增 `trendChangeRate` 趋势变化列，与技能排行榜字段口径保持一致。
- 2026-07-08 前端已补齐采集任务列表和岗位快照历史的可追溯字段展示；采集任务列表新增 `failureMessage` 失败原因列，岗位详情快照历史新增 `rawDescription` 原始描述列，便于直接核对失败任务和历史快照内容。
- 2026-07-08 前端已补齐 3 个月学习路线来源展示；学习路线每条计划新增来源列，展示 `directionName` 和 `recommendationId`，便于从路线回溯到方向和学习推荐记录。
- 2026-07-08 前端已补齐搜索条件 ID 展示；搜索条件列表新增 `id` 列，便于与采集任务详情中的 `searchConditionId` 对应。
- 2026-07-08 前端已补齐技能趋势明细展示；技能趋势页在折线图下新增明细表，展示每个 `SkillTrendPoint` 的 `statDate`、`jobCount` 和 `mentionCount`，便于核对趋势图背后的真实统计点。
- 2026-07-08 前端已补齐学习推荐 ID 展示；学习优先级列表新增 `id` 推荐 ID 列，便于与 3 个月学习路线中的 `recommendationId` 对应。
- 2026-07-08 前端已补齐岗位实体 ID 展示；岗位列表展示岗位 `id`，岗位详情基础信息展示岗位 ID，技能提取结果和快照历史分别展示 `JobSkill.id` 和 `JobSnapshot.id`，便于与后端日志和数据库记录对齐。
- 2026-07-08 前端已补齐个人技能实体与目录关联 ID 展示；个人技能画像列表展示个人技能 `id` 和可空 `skillId`，未关联标准技能目录时按全局空文本规则显示 `-`。
- 2026-07-08 前端已补齐采集任务实体定位字段展示；采集任务列表展示任务 `id`，任务详情展示任务 ID，采集明细展示运行记录 `id`、`platformId` 和 `directionId`，便于与后端日志、平台/方向字典和数据库记录对齐。
- 2026-07-08 前端已补齐学习路线计划项定位字段展示；3 个月学习路线展示计划项 `id`，来源列展示 `directionId` 和 `recommendationId`，便于从路线回溯到方向、推荐和计划记录。
- 2026-07-08 前端已补齐搜索条件方向定位字段展示；搜索条件列表展示 `directionId`，便于与采集任务明细中的方向 ID 和后端方向字典记录对齐。
- 2026-07-08 前端已补齐看板对比明细定位字段展示；市场总览方向对比明细展示 `directionId`，平台对比明细展示 `platformId`，便于从统计结果回溯到方向、平台和采集维度记录。
- 2026-07-08 前端已补齐岗位平台和方向定位字段展示；岗位列表和岗位详情在平台、方向名称下方辅助展示 `platformId` 和 `directionId`，便于与看板、采集明细和后端字典记录对齐。
- 2026-07-08 前端已补齐学习推荐方向定位字段展示；学习优先级列表展示 `directionName` 和 `directionId`，便于与 3 个月学习路线、方向字典和推荐记录对齐。
- 2026-07-08 前端已补齐字典加载态动作保护；看板、岗位列表、技能排行、技能趋势、学习推荐、学习路线和搜索条件页在平台/方向字典加载中禁用依赖字典的下拉控件和查询、生成、创建、保存等动作入口，避免字典未返回时误触发空方向、空平台或误提示。
- 2026-07-08 前端已补齐字典加载态按钮展示遗漏；看板顶部手动采集/生成推荐、学习优先级顶部生成推荐、搜索条件新建/保存按钮在字典加载中会合并展示按钮 loading，与筛选栏查询按钮保持一致。
- 2026-07-08 前端已补齐长文本表格列溢出保护；采集失败原因/人工提示、岗位技能证据句、快照原始标题、学习目标/实践任务/验收方式、个人技能备注和搜索条件自由文本使用表格溢出提示展示完整内容，避免真实长文本撑乱表格布局。
- 2026-07-08 前端已补齐字典失败后的用户动作重试；看板、岗位列表、技能排行、技能趋势、学习推荐、学习路线和搜索条件页在平台/方向字典加载失败后，用户再次触发依赖字典的查询、生成或创建动作时会先重试字典加载；当前已按后端契约收紧为重试失败即停止业务请求，方向必选页重试成功后仍需用户显式选择方向。
- 2026-07-08 前端已将字典失败后的用户动作重试入口收敛到全局字典 Store；看板、岗位列表、技能排行、技能趋势、学习推荐、学习路线和搜索条件页复用 Store 的统一字典就绪入口，避免页面内重复实现重试判断。
- 2026-07-08 前端已补齐搜索条件保存入口的字典失败重试；保存前会复用全局字典 Store 重试，重试失败时停止保存并展示字典错误，重试成功但表单方向仍为空时继续走方向必填校验，不再补首个可用方向。
- 2026-07-08 前端已补齐搜索条件新建入口的方向字典保护；方向字典重试失败时不打开不可完成的新建弹窗，方向字典加载成功但无可用方向时提示“暂无可用方向，无法新建搜索条件”。
- 2026-07-08 前端已补齐查询型页面筛选变化后的旧结果失效保护；市场总览、技能排行榜、岗位列表、采集任务、个人技能、搜索条件、学习优先级和 3 个月学习路线修改筛选后会立即清空旧展示结果、清理旧查询错误并废弃对应在途旧查询响应，下一次主动查询或生成再按新条件请求接口。
- 2026-07-08 前端已收紧日期时间格式化实现；`formatDateTime` 改为按本地时间确定性拼接 `YYYY-MM-DD HH:mm:ss`，避免依赖不同浏览器或运行时的 `Intl.DateTimeFormat('zh-CN')` 输出细节。
- 2026-07-09 前端已补齐技能趋势页筛选变化后的旧错误清理；方向/平台/日期范围变化和技能选择变化时会立即清空旧查询错误，与其它查询型页面 `invalidate` 行为对齐，避免旧错误提示残留在新筛选上下文中。
- 2026-07-09 前端已修正技能趋势页候选请求失败阻断手动查询的问题；当用户已选技能时，即使技能排行候选刷新失败，也会继续按用户输入执行独立的趋势查询接口，符合“仍允许手动输入”规格。
- 2026-07-09 前端已修正岗位详情页空状态文案；详情页不再复用岗位列表“当前筛选条件下没有岗位数据”文案，改为“暂无岗位详情”，并在存在错误时只展示错误提示、不再叠加空状态块，避免无筛选的详情页误报为筛选无数据。
- 2026-07-09 前端已修正技能趋势折线图缺失日期的错误填充；某技能在某统计日无数据点时改为填 `null` 让 ECharts 在该处断线，不再强行填 `0` 造成“热度假性归零”，同时剔除 `points` 为空的 series，避免真实数据日期不齐时画出贴轴全 0 假线并与趋势明细表自相矛盾；x 轴日期标签补充倾斜兜底。
- 2026-07-09 前端已补齐看板方向/平台柱状图多类目与长名称兜底；抽出统一图表构建函数，轴标签倾斜 45 度并按固定宽度截断（tooltip 保留全名），类目超过阈值时启用横向 dataZoom 滚动并加高图表区，避免真实多平台/多方向长名称重叠或被裁切。
- 2026-07-09 前端已让公共 ECharts 组件支持自定义高度；`EChartPanel` 新增可选 `height` prop（默认 320px），看板对比图在启用滚动/倾斜标签时使用更高画布为标签让出空间。
- 2026-07-09 前端已统一大整数计数展示；新增 `formatCount` 千分位格式化并接入看板方向/平台对比、技能热度 Top、技能排行榜和技能趋势明细的岗位数/技能数/提及次数列，计数列宽放宽到约 120px，避免真实统计出现 6-7 位数时无千分位、可读性差或在窄列中折行撑高行。
- 2026-07-09 前端已为学习优先级宽表补充锚定列；“排名”列设为左固定，用户横向滚动查看市场证据/解释等右侧列时仍能看到行排名，窄屏下沿用全局固定列降级 CSS 转为普通滚动。
- 2026-07-09 前端已把 `formatCount` 千分位补齐到剩余裸计数展示；看板指标卡（今日岗位数/快照数/技能总数/高优先级学习项）、采集任务列表抓取数/保存数、采集明细页数/抓取数/保存数改为千分位展示，与已格式化的对比表口径统一，避免同页部分数字有千分位、部分没有。
- 2026-07-09 前端已为搜索条件“编辑”入口补齐方向字典守卫；点击编辑时先复用全局字典 Store 重试，字典未就绪时不打开弹窗（与“新建”入口一致），避免字典曾失败时编辑弹窗方向下拉为空、只回显裸方向 ID。
- 2026-07-09 前端已同步 API 错误归一化规格；`resolveApiError` 会安全处理后端错误包、生成客户端 `body` 错误、普通对象、字符串和非对象异常，页面统一展示 `请求失败：{message}（{code}）`。
- 2026-07-09 前端已修复当前工作树中系统设置页回退为旧版裸字段表单的代码漂移；`/settings/system` 重新接入 `llmProtocol`、AI 服务厂商选项、Ollama/OpenAI 兼容协议映射、API Key 必填/清空规则、浏览器用户数据目录、显示浏览器窗口运行和保存后启动采集步骤。
- 2026-07-09 前端已完成后端配置闭环接口接入；`/settings/system` 改为读取 `GET /api/settings/options` 渲染 LLM 选项和平台支持范围，并提供 `POST /api/settings/llm/test` 测试按钮；`/collection/tasks` 改为读取 `GET /api/collection/tasks/readiness` 展示就绪状态，并用 `POST /api/collection/tasks/quick-start` 作为一键全范围采集主入口。
- 2026-07-10 前端已把看板页采集主入口从旧的 `POST /api/collection/tasks` 定向创建改为 `POST /api/collection/tasks/quick-start` 一键采集，并同步 `docs/FRONTEND_SPEC.md`；后端侧已确认这不破坏语义，`POST /api/collection/tasks` 继续作为高级/定向采集能力保留。
- 2026-07-10 前端已同步 BOSS 外部采集 worker 契约，重新生成 OpenAPI 客户端后在 `/settings/system` 接入 worker 启用开关、命令、超时、命令示例和 stdout 输出契约；后端侧确认完整 `GET /api/collection/tasks/readiness` 诊断继续保留在 `/collection/tasks`，系统设置页只提供配置和跳转入口。
- 2026-07-10 前端已补齐系统设置页异步动作保护：刷新配置、保存配置和测试 AI 服务互斥并按请求序号丢弃过期响应，页面卸载后不再回写状态，保存开始时清空旧测试结果，避免旧配置或旧测试结论覆盖当前页面。
- 2026-07-10 前端已补齐采集任务 readiness 失败态保护：刷新就绪状态时废弃旧诊断，加载失败或尚无成功结果时禁用一键采集，防止旧 `canStartTask` 结果在新检查失败后继续放行任务创建。
- 2026-07-10 前端已同步平台级采集能力契约：系统设置页展示结构化平台采集模式，采集任务页展示 `canCreateTask` 和逐平台 readiness，看板在 quick-start 前执行 readiness 预检查并在阻塞时引导查看完整诊断。

### 4.3 前端待开发

- 补充真实后端数据下的交互细节、边界状态和图表展示优化。
- 等真实采集、技能提取和统计数据进入后端后，继续验证学习推荐列表、规则分数和 3 个月路线的真实数据展示。

### 4.4 前端给后端的请求

- 后端必须严格按 `docs/openapi.yaml` 返回字段。
- 后端错误响应必须包含 `code` 和 `message`。
- 分页接口必须返回 `records`、`pageNo`、`pageSize`、`total`。

### 4.5 前端注意事项

- 不新增未在 OpenAPI 中定义的接口字段。
- 不自行改接口路径、枚举值或字段名。
- 示例数据只能用于开发展示，不能成为实际契约。

## 5. 后端区

### 5.1 当前后端状态

- 当前仓库是 Spring Boot Maven 骨架。
- 入口类为 `src/main/java/com/example/boss/BossApplication.java`。
- 配置文件为 `src/main/resources/application.yaml`。
- 当前依赖包括 Spring Boot Web、MyBatis-Plus Boot 4 Starter、MyBatis-Plus JSQLParser、MySQL、Flyway、Playwright Java、Lombok、Spring Boot Test、H2 Test。
- 后端实现依据为 `docs/BACKEND_IMPLEMENTATION_SPEC.md`、`docs/DATABASE_SCHEMA.md` 和 `docs/openapi.yaml`。
- 当前后端响应契约清洗已覆盖采集任务、岗位查询、技能统计/看板、个人技能/学习、平台、岗位方向和搜索条件等主要查询接口；看板与技能统计生成链路已补齐脏数据兜底（快照缺 `jobId`、运行缺 `id`/`platformId`、孤儿技能行、非法分类/置信度均被跳过或夹紧）。最近一次完整后端测试为 `mvn -q test` 通过，Surefire 统计 159 个测试、0 失败、0 错误、0 跳过。
- 已新增运行时系统配置中心：`app_setting` 键值表（Flyway V2）+ `GET/PUT /api/settings`。采集开关/授权浏览器目录/无头/目标上限/页面超时、LLM 调用协议/Base URL/模型/API Key 可配置，保存后立即生效、无需重启（写入 DB 并同步更新 `CollectorProperties` 与 `LlmRuntimeProperties` 活动 bean）。LLM API Key 不会在查询接口回显，页面只展示 `llmApiKeyConfigured`，并支持显式清空已保存密钥；环境变量 `LLM_API_KEY` 不会自动种子写入 DB，只有用户通过前端保存或清空时才写入 `app_setting`。`llmProtocol=OPENAI_COMPATIBLE` 调用 `{baseUrl}/chat/completions`；`OLLAMA` 调用 `{baseUrl}/api/chat`；`ANTHROPIC` 调用 `{baseUrl}/v1/messages`；`GEMINI` 调用 `{baseUrl}/v1beta/models/{model}:generateContent`。除 `OLLAMA` 外均需要 API Key。`dailyCron` 只读，改动需改环境变量并重启。启动时以环境变量默认值为种子，DB 已存值覆盖环境默认值。
- BOSS 直聘已接入可选外部 worker 适配器：启用 `bossExternalCollectorEnabled` 后，BOSS 平台优先执行 `bossExternalCollectorCommand`，通过环境变量传入关键词、城市、经验、薪资、目标上限、任务 ID 和运行 ID；worker stdout 输出 JSON 后由 `BossExternalWorkerAdapter` 转换为 `CollectedJobItem`，统一走任务、落库、技能提取和统计链路。该能力只增强 BOSS 平台，不保存账号密码，不绕过验证码或风控，不直接拷贝第三方 scraper 代码。
- 仓库已提供 `tools/boss-worker/boss_worker.py` 作为 BOSS 外部 worker 推荐包装脚本，并提供 `tools/boss-worker/README.md`。该脚本读取后端注入的 `BOSS_COLLECTOR_*` 环境变量，执行用户配置的本地 `boss-zhipin-scraper` 等命令模板或读取本地 JSON 文件，再标准化输出后端需要的 stdout JSON。
- 采集预检已改为逐平台计算：`GET /api/collection/tasks/readiness` 返回 `canCreateTask` 和 `platformReadiness`，每个启用平台明确 `AUTHORIZED_BROWSER` 或 `EXTERNAL_WORKER` 模式、静态预检结果、原因和下一步动作，并确认平台代码存在已注册采集器。BOSS 外部 worker 通过静态预检时不依赖授权浏览器开关/目录；其它平台仍按授权浏览器配置检查。`POST /api/collection/tasks/quick-start` 会在写任务前复用该检查，任一启用平台未通过时返回 `VALIDATION_FAILED` 且不创建任务；预检通过仍不保证登录态、验证码、网络、页面结构或实际执行成功。
- LLM 设置保存已补齐有效状态保护：Base URL 必须是合法 HTTP(S) 绝对地址；非 `OLLAMA` 协议不能通过单独 `clearLlmApiKey=true` 清空最后一个有效密钥。校验失败时运行时 Bean 和 `app_setting` 均不修改。
- 授权浏览器采集已补齐多页读取和恢复边界：优先按平台下一页控件推进，无分页控件时受控滚动；每次推进等待 800 毫秒，最多 100 轮，连续 2 轮无新增后停止；岗位按平台 ID、详情 URL、内容哈希跨页去重并遵守 `targetLimit`。已采到岗位后再遇到登录、验证码或访问限制时返回并持久化 `PARTIAL_SUCCESS`，不会丢弃前序数据。浏览器启动按 profile 路径优先 Chrome 或 Edge，再尝试另一系统浏览器和 Playwright Chromium。
- 系统设置选项已新增本机浏览器自动发现：`GET /api/settings/options` 返回 `browserProfiles` 和 `browserProfileDiscoveryMessage`，覆盖 Windows、macOS、Linux 常见 Chrome、Edge、Chromium 用户数据目录，只返回存在且可读的目录。BOSS 普通推荐模式调整为 `AUTHORIZED_BROWSER`，外部 worker 保留为高级选项；`PUT /api/settings` 启用真实采集时拒绝不存在、非目录或不可读的 profile 路径。

### 5.2 后端已完成

- 已完成正式后端实现规格文档。
- 已完成正式数据库设计文档。
- 已完成正式 OpenAPI 契约。
- 已完成 Flyway V1 初始化脚本，包含 14 张核心表和平台、方向、搜索条件、技能初始化数据。
- 已完成 Spring Boot 4 显式 Flyway 迁移配置。
- 已完成统一响应 `ApiResponse`、分页 `PageResponse`、错误码、业务异常和全局异常处理。
- 已完成平台、岗位方向、搜索条件的 Entity、Mapper、Repository、Service、Controller。
- 已完成 `/api/platforms`、`/api/directions`、`/api/search-conditions` 第一组接口实现。
- 已抽出 `ReferenceDataResponseSanitizer` 基础字典与搜索条件响应清洗组件；平台、岗位方向和搜索条件查询会跳过无法满足 OpenAPI 必填契约的历史脏数据行，并对文本、布尔值、排序值和非法 `cityScope` 做响应层兜底。
- 已完成 H2 测试环境和真实 HTTP 烟测。
- 已完成采集任务 Entity、Mapper、Repository、Service、Controller、MyBatis-Plus 分页配置和 HTTP 烟测。
- 已实现 `/api/collection/tasks`、`/api/collection/tasks/{id}`、`/resume`、`/cancel`，并按契约允许 `WAITING_MANUAL`、`PARTIAL_SUCCESS` 调用继续任务。
- 已补齐采集任务创建前置配置保护：没有任何启用平台或没有任何启用方向时返回 `VALIDATION_FAILED`，不会创建无采集明细的失败任务。
- 已抽出 `CollectionTaskStatusAggregator` 明确采集任务状态汇总规则；任务状态枚举和接口结构不变，状态优先级、终态规则和边界场景已补充单元测试。
- 已抽出 `TaskStatusSanitizer` 和 `TriggerTypeSanitizer` 采集任务枚举响应清洗组件；采集任务列表、详情、汇总和看板最新任务状态遇到历史 `null`、空白或非法状态时按 `FAILED` 兜底，无任务看板仍返回 `PENDING`，触发类型缺失或非法时按 `MANUAL` 返回。
- 多平台采集适配器骨架已接入，包含统一 `JobPlatformCollector` 接口、采集器注册表、采集上下文/结果对象，以及 BOSS 直聘、智联招聘、51job、猎聘、拉勾、脉脉招聘 6 个平台实现类。
- 真实平台数据解析接入前，采集明细不会伪造岗位数据，会进入 `WAITING_MANUAL`，返回 `LOGIN_REQUIRED` 和 `manualActionHint` 提示人工完成登录态、验证码或访问限制处理。
- 已完成真实平台授权浏览器采集基础：6 个平台采集器均接入 `AuthorizedBrowserCollectorSupport`，通过 Playwright 复用本机授权浏览器 profile；默认 `COLLECTOR_REAL_ENABLED=false` 不访问外部平台，启用后必须配置 `COLLECTOR_USER_DATA_DIR`，遇到登录、验证码或访问限制返回人工处理结果。
- 已抽出 `PlatformAccessBlockDetector` 平台访问阻断检测组件；登录、验证码、安全验证、人机验证、访问频繁、403、访问受限和风控页面会停止自动采集并返回人工处理结果，检测规则已补充单元测试。
- 已完成采集结果落库链路：`CollectionTaskService` 在采集器返回 `SUCCESS` 或 `PARTIAL_SUCCESS` 后调用 `CollectedJobPersistenceService`，按 `platform_id + platform_job_id` upsert `job_posting`，按 `job_id + snapshot_date + content_hash` 幂等插入 `job_posting_snapshot`，并为新快照创建待处理技能提取任务。
- 已补齐采集结果落库脏数据隔离：同批采集结果中单条岗位缺少 `platformJobId`、`title`、`companyName`、`detailUrl` 等必填字段时仅跳过该条并记录日志，其它有效岗位继续入库；数据库或内部异常仍会失败，不静默吞掉系统问题。
- 已抽出 `CollectionRunMetricSanitizer` 采集运行计数字段兜底规则；采集器返回的 `pageCount`、`fetchedCount` 以及任务汇总计数在写入、汇总和响应映射前会把 `null` 和负数归零，`manualActionHint` 在响应中保证非 `null`，避免真实平台解析异常或历史脏数据污染前端计数展示。
- 已完成 `CollectionScheduler` 首版：默认每天 08:00 创建并执行 `SCHEDULED` 采集任务，复用采集任务状态机、平台采集器和采集结果落库链路。
- 已新增采集配置：`COLLECTOR_DAILY_CRON`、`COLLECTOR_TARGET_LIMIT`、`COLLECTOR_HEADLESS`、`COLLECTOR_REAL_ENABLED`、`COLLECTOR_USER_DATA_DIR`、`COLLECTOR_PAGE_TIMEOUT_MS`。
- 已完成岗位、岗位快照、岗位技能的 Entity、Mapper、Repository、Service、Controller 和 HTTP 烟测。
- 已实现 `/api/jobs` 和 `/api/jobs/{id}`，支持平台、城市、标题关键词、方向、日期、技能名称过滤；无采集数据时返回真实空分页。
- 已补齐岗位查询响应契约兜底：岗位列表/详情必填字符串字段遇到历史 `null` 返回空字符串，缺失平台/方向 ID 以 `0` 表示未知，详情跳过无效快照和非法技能分类，技能置信度限制在 0-1。
- 已完成 `daily_skill_stat` Entity、Mapper、Repository、Service、Controller 和 HTTP 烟测。
- 已实现 `/api/skills/ranking` 和 `/api/skills/trends`，支持方向、平台、日期、分类和技能名称过滤；无统计数据时返回真实空数组。
- 已完成 `skill_catalog`、`skill_extraction_task` Entity 和 Mapper 映射。
- 已完成 OpenAI 兼容 `LlmClient`、`OpenAiCompatibleLlmClient`、技能提取领域对象、`SkillExtractionRepository` 和 `SkillExtractionService` 首版。
- 已补齐 OpenAI 兼容 LLM 客户端本地测试：通过本地 HTTP Server 验证 HTTP 失败后重试 1 次、第二次成功可解析技能，以及连续失败时只尝试 2 次并抛出业务异常。
- 已补齐 LLM 调用协议配置：支持 `OPENAI_COMPATIBLE`、`OLLAMA`、`ANTHROPIC`、`GEMINI` 四类主流协议；设置接口和 `LlmRuntimeProperties` 均已支持运行时切换，并新增 `POST /api/settings/llm/test` 用当前配置做一次小型技能提取测试。
- 已新增 `GET /api/settings/options`，后端除 LLM 厂商/协议预设外还返回结构化 `collectionPlatforms`，明确 6 个平台的支持模式、推荐模式和配置摘要，前端不需要硬编码平台能力。
- 已新增 `GET /api/collection/tasks/readiness` 和 `POST /api/collection/tasks/quick-start`；前者按平台返回真实采集模式和就绪结果，后者只在全部启用平台就绪时使用全部启用平台、方向和搜索条件创建手动采集任务。
- 已完成 BOSS 外部采集 worker 适配器：`BossJobPlatformCollector` 在 `bossExternalCollectorEnabled=true` 时委托 `BossExternalWorkerAdapter`；适配器执行本地命令、传入 `BOSS_COLLECTOR_*` 环境变量、解析 `{jobs/items/data/results/jobList/job_list}` 或直接数组格式的 stdout JSON，映射常见字段别名并生成标准 `CollectionResult`。`GET /api/collection/tasks/readiness` 已补齐 worker 命令静态诊断字段 `bossExternalCollectorCommandAvailable` 和 `bossExternalCollectorCommandCheckMessage`，用于提示命令入口或本地脚本路径是否明显不可用。
- 已补齐系统设置后端有效配置校验：`PUT /api/settings` 在修改运行时 Bean 和写入 `app_setting` 前，会校验真实采集启用时浏览器用户数据目录必填、BOSS 外部 worker 启用时命令必填、LLM Base URL 为合法 HTTP(S) 地址，以及 LLM 核心配置变更或密钥清空后仍可调用；失败返回 `VALIDATION_FAILED` 且不留下半更新状态。
- 已新增 `tools/boss-worker/boss_worker.py` 包装脚本和 README；`GET /api/settings/options` 返回的 BOSS worker 命令示例已改为该脚本的 `--command-template` 用法，前端无需硬编码示例命令。
- 已实现岗位快照技能提取链路：构造 LLM 输入、创建/更新 `skill_extraction_task`、解析结构化技能、按技能目录规范化并写入 `job_skill`；同 `input_hash` 已成功提取时复用结果，避免重复调用 LLM。
- 已补齐失败技能提取任务重新排队逻辑：同一岗位快照已存在非 `SUCCESS` 任务时会重置为 `PENDING`，清空旧错误和运行时间，便于修复 LLM 配置或响应问题后重新处理；已成功任务不覆盖、不重复排队。
- 已抽出 `LlmJsonContentExtractor` 技能提取 JSON 内容解析组件；支持纯 JSON、Markdown 代码块、前后夹杂说明文字等真实 LLM 返回格式，只接受带顶层 `skills` 数组的结构化结果，解析失败仍记录 `LLM_CALL_FAILED`，不写入假技能。
- 已抽出 `LlmSkillExtractionResponseParser` 技能提取 JSON 解析组件；LLM 返回的 `category` 支持大小写不敏感解析，单个技能项分类或置信度异常时不会拖垮整次 JSON 响应，后续由清洗组件跳过不可落库项。
- 已抽出 `SkillExtractionResultSanitizer` 技能提取结果清洗组件；LLM 返回的技能项会在落库前跳过空名/缺分类项、按规范化名称去重、按库表长度截断技能名/规范化名/证据文本，并将置信度夹紧到 0-1 的 4 位小数。
- 已完成 `SkillStatisticService` 首版：从 `job_posting_snapshot`、`job_posting`、`job_skill` 聚合生成 `daily_skill_stat`，按同一 `stat_date + direction_id + platform_id` 覆盖旧统计，支持 `platform_id=0` 的全平台统计口径。
- 已抽出 `SkillStatisticAggregator` 技能统计聚合领域组件；唯一岗位计数、技能提及次数、置信度平均、薪资按岗位去重平均、孤儿数据跳过和排名规则已补充独立单元测试。
- 已抽出 `SkillStatResponseSanitizer` 技能统计响应清洗组件；技能排行、技能趋势和看板读取 `daily_skill_stat` 时跳过缺少统计日期、技能名、规范化名或分类非法的历史脏数据行，计数按非负数处理，置信度限制在 0-1。
- 已完成 `SkillExtractionScheduler` 和 `SkillStatisticScheduler` 首版，并在 `BossApplication` 启用 Spring Scheduling。
- 已补齐技能提取调度候选过滤：调度器按当前 LLM 模型和提示词版本只处理未成功的岗位快照，避免最近已成功快照占满批次导致更早待提取快照长期饥饿。
- 已新增技能提取和统计调度配置：`SKILL_EXTRACTION_FIXED_DELAY_MS`、`SKILL_EXTRACTION_INITIAL_DELAY_MS`、`SKILL_EXTRACTION_BATCH_SIZE`、`SKILL_STATISTIC_DAILY_CRON`。
- 已在 Maven Surefire 中配置 `-Djdk.net.URLClassPath.disableClassPathURLCheck=true`，保证 Windows 路径下原始 `mvn test` 可稳定运行。
- 已新增 `OpenApiContractTests`：自动解析 `docs/openapi.yaml` 并扫描后端 Controller 映射，校验路径和 HTTP 方法完全一致，且每个 operation 都提供 200 JSON schema，防止后端接口与前端生成类型脱节。
- 已完成看板 DashboardRepository、DashboardService、DashboardController 和 HTTP 烟测。
- 已实现 `/api/dashboard/overview`、`/api/dashboard/platform-comparison`、`/api/dashboard/direction-comparison`，数据来自采集任务、岗位快照、技能统计和学习推荐表。
- 已完成个人技能画像 Entity、Mapper、Repository、Service、Controller 和 HTTP 烟测。
- 已实现 `/api/personal-skills` 的列表、创建、更新、删除接口，支持分类和关键词查询、等级 0-5 校验、技能名称规范化去重，并在创建/更新时按 `normalized_name + category` 自动关联启用的标准技能目录 `skill_id`。
- 已将 `test` profile 的 H2 配置迁移到 `src/main/resources/application-test.yaml`，并将 H2 调整为 runtime 依赖；`mvn spring-boot:run -Dspring-boot.run.profiles=test` 会使用 H2，不再回落到默认 MySQL 数据源。
- 已完成学习推荐和学习路线 Entity、Mapper、Repository、Service、Controller 和 HTTP 烟测。
- 已抽出 `LearningResponseSanitizer` 学习/个人技能响应清洗组件；个人技能画像、学习推荐和学习路线响应会跳过无法满足 OpenAPI 必填契约的历史脏数据行，并对分数、等级、布尔值和文本字段做响应层兜底。
- 已实现 `/api/learning/recommendations`、`/api/learning/recommendations/generate`、`/api/learning/plan`；推荐生成读取 `daily_skill_stat` 和 `personal_skill_profile`，按规则评分排序并写入 `learning_recommendation` 和 `learning_plan_item`。无统计数据时返回空数组，不伪造数据。
- 已抽出 `LearningRecommendationScorer` 学习推荐评分领域组件；市场热度、趋势增长、个人差距、薪资信号、基础能力权重、市场排名目标等级和分数封顶规则已补充独立单元测试。
- 已补齐后端参数校验护栏：分页越界、日期倒置、必填方向缺失、技能趋势名称为空或超过 5 个、个人技能等级越界、路径变量类型错误、模型绑定失败、请求体缺失和 JSON 格式错误均统一返回 `VALIDATION_FAILED`，并已加入 HTTP 集成测试。
- 已抽出 `SalaryParser` 薪资解析工具并接入授权浏览器采集器；`salary_min` 和 `salary_max` 统一保存解析后的人民币月薪金额，支持 `K`、`千/月`、`万/月`、`万/年` 等常见格式，无法解析或解析后 `salary_min > salary_max` 时返回 `null`，并已补充单元测试。
- 已完成授权浏览器多页采集：6 个平台提供独立下一页选择器，通用适配器支持受控无限滚动、跨页有序去重、目标上限和停滞保护；后续页面阻断时保留已采数据并汇总为 `PARTIAL_SUCCESS`。浏览器启动增加 Chrome、Edge 和 Playwright Chromium 顺序回退及精简失败诊断。
- 已完成 `BrowserProfileDiscoveryService`：按操作系统发现 Chrome、Edge、Chromium 用户数据目录并通过设置选项接口返回；浏览器路径保存前和采集 readiness 均要求真实目录，Chromium 与 macOS Edge profile 会使用正确的浏览器通道优先级。

### 5.3 后端待开发

- 接入真实 LLM 环境联调。
- 接入真实平台环境联调，按各平台实际页面结构持续校准岗位卡片选择器和字段解析。
- 根据需要补充 OpenAPI 类型生成相关构建配置；当前后端契约校验测试已接入。

### 5.4 后端给前端的请求

- 前端必须以 `docs/openapi.yaml` 生成类型，不手写偏离契约的字段。
- 前端展示状态文案和颜色必须按 `docs/FRONTEND_SPEC.md`。
- 前端发现接口字段不足时，先写入本文档“跨端请求区”，再修改 OpenAPI。

### 5.5 后端注意事项

- 不绕过招聘平台登录、验证码或风控。
- 不把数据库密码、AI Key、平台账号密码写入仓库。
- 不让 AI 直接决定学习推荐排序；排序由规则评分决定。

## 6. 契约变更区

任何接口、字段、枚举、库表、页面状态变化都必须记录在这里。

| 日期 | 发起端 | 变更对象 | 变更内容 | 需要同步的文档 | 状态 |
| --- | --- | --- | --- | --- | --- |
| 2026-07-07 | 全局 | 初始契约 | 建立 V1 文档包和全局协作入口 | 全部 docs | 已记录 |
| 2026-07-08 | 后端 | 参数校验错误响应 | 接口路径、字段和枚举不变；无效查询参数、请求体校验失败、路径变量类型错误和模型绑定失败统一返回 HTTP 200 + `VALIDATION_FAILED` 响应包 | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/openapi.yaml` | 已记录 |
| 2026-07-08 | 后端 | 岗位薪资字段语义 | 接口字段不变；`salaryText` 为平台原始薪资文本，`salaryMin` 和 `salaryMax` 明确为解析后的人民币月薪金额，无法解析时为 `null` | `docs/openapi.yaml`, `docs/API.md`, `docs/TECHNICAL_PRODUCT_SPEC.md`, `docs/DATABASE_SCHEMA.md`, `docs/FRONTEND_SPEC.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md` | 已记录 |
| 2026-07-08 | 后端 | 请求体错误响应 | 接口路径、字段和枚举不变；缺失请求体或 JSON 格式错误统一返回 HTTP 200 + `VALIDATION_FAILED`，不再落入 `INTERNAL_ERROR` | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md` | 已记录 |
| 2026-07-08 | 后端 | 采集任务创建前置校验 | 接口路径、字段和枚举不变；没有启用平台或启用方向时返回 `VALIDATION_FAILED`，不创建无采集明细的任务 | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md` | 已记录 |
| 2026-07-08 | 后端 | 采集任务创建请求文档 | 接口实际契约不变；`directionIds` 和 `platformIds` 按 OpenAPI 为必填数组，空数组表示全部启用项，`docs/API.md` 已对齐该口径 | `docs/openapi.yaml`, `docs/API.md`, `src/test/java/com/example/boss/BossApplicationTests.java` | 已记录 |
| 2026-07-08 | 后端 | 采集任务响应兜底 | 接口路径、字段和枚举不变；采集任务列表/详情响应中的计数字段遇到历史 `null` 或负数时返回 `0`，`manualActionHint` 遇到 `null` 时返回空字符串，保持 OpenAPI 必填字段稳定 | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java` | 已记录 |
| 2026-07-09 | 后端 | 采集任务必填字符串响应兜底 | 接口路径、字段和枚举不变；采集任务列表/详情响应中的 `taskNo`、`platformName`、`directionName`、`keyword` 遇到历史 `null` 时返回空字符串，继续保持 OpenAPI 必填字符串字段稳定 | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java` | 已记录 |
| 2026-07-09 | 后端 | 技能统计响应清洗 | 接口路径、字段和枚举不变；技能排行、技能趋势和看板读取 `daily_skill_stat` 时跳过缺少关键字段或分类非法的历史脏数据行，计数按非负数返回，置信度限制在 0-1 | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md`, `src/main/java/com/example/boss/domain/SkillStatResponseSanitizer.java` | 已记录 |
| 2026-07-09 | 后端 | 岗位查询响应兜底 | 接口路径、字段和枚举不变；岗位列表/详情必填字符串字段对历史 `null` 返回空字符串，详情跳过无效快照和非法技能分类，技能置信度限制在 0-1 | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md`, `src/main/java/com/example/boss/service/impl/JobQueryServiceImpl.java` | 已记录 |
| 2026-07-09 | 后端 | 基础字典和搜索条件响应清洗 | 接口路径、字段、枚举和库表不变；平台、岗位方向和搜索条件查询会跳过缺少关键字段或非法 `cityScope` 的历史脏数据行，文本缺失返回空字符串，布尔值缺失返回 `false`，排序值缺失返回 `0` | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md`, `src/main/java/com/example/boss/domain/ReferenceDataResponseSanitizer.java` | 已记录 |
| 2026-07-09 | 后端 | 采集任务枚举响应清洗 | 接口路径、字段、枚举和库表不变；采集任务列表、详情、汇总和看板最新任务状态遇到历史 `null`、空白或非法状态时按已定义枚举 `FAILED` 返回，无任务看板仍返回 `PENDING`；触发类型缺失或非法时按 `MANUAL` 返回 | `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/API.md`, `src/main/java/com/example/boss/domain/TaskStatusSanitizer.java`, `src/main/java/com/example/boss/domain/TriggerTypeSanitizer.java` | 已记录 |
| 2026-07-09 | 后端/前端 | 系统设置接口与页面 | `PUT /api/settings` 新增 `llmApiKey` 和 `clearLlmApiKey`，用于从前端设置或清空 LLM API Key；`GET /api/settings` 仍不回显密钥，只返回 `llmApiKeyConfigured`；系统设置页补齐 API Key 输入/清空控件和 Element Plus 组件注册 | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `web/src/views/settings/SystemSettingsView.vue`, `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java` | 已记录 |
| 2026-07-09 | 前端 | LLM 协议枚举生成类型 | 接口路径、字段名和枚举值不变；`llmProtocol` 从内联 enum 抽为 `LlmProtocol` 组件 schema，确保 OpenAPI 生成的 `AppSettings` 和 `UpdateAppSettingsRequest` 类型都包含该字段 | `docs/openapi.yaml`, `web/src/api/generated/models/LlmProtocol.ts`, `web/src/api/generated/models/AppSettings.ts`, `web/src/api/generated/models/UpdateAppSettingsRequest.ts` | 已记录 |
| 2026-07-09 | 后端 | 系统设置 LLM 协议 | `GET/PUT /api/settings` 新增 `llmProtocol` 枚举字段，取值 `OPENAI_COMPATIBLE`、`OLLAMA`；OpenAI 兼容协议调用 `/chat/completions` 且要求 API Key，Ollama 协议调用 `/api/chat` 且不要求 API Key | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/config/LlmRuntimeProperties.java`, `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java` | 已记录 |
| 2026-07-09 | 后端 | 配置和采集闭环接口 | `LlmProtocol` 扩展为 `OPENAI_COMPATIBLE`、`OLLAMA`、`ANTHROPIC`、`GEMINI`；新增 `GET /api/settings/options`、`POST /api/settings/llm/test`、`GET /api/collection/tasks/readiness`、`POST /api/collection/tasks/quick-start`，用于动态配置选项、AI 配置测试、采集就绪诊断和一键全范围采集 | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/controller/SettingsController.java`, `src/main/java/com/example/boss/controller/CollectionTaskController.java` | 已记录 |
| 2026-07-10 | 后端 | BOSS 外部采集 worker | `GET/PUT /api/settings` 支持 `bossExternalCollectorEnabled`、`bossExternalCollectorCommand`、`bossExternalCollectorTimeoutMs`；`GET /api/settings/options` 返回 `bossExternalCollectorCommandExamples` 和 `bossExternalCollectorOutputContract`；`GET /api/collection/tasks/readiness` 返回 `bossExternalCollectorEnabled` 和 `bossExternalCollectorCommandConfigured`；BOSS 平台启用后优先执行本地 worker 并将 stdout JSON 转为 `CollectedJobItem` | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/collector/impl/BossExternalWorkerAdapter.java`, `src/main/java/com/example/boss/collector/impl/BossJobPlatformCollector.java` | 已记录 |
| 2026-07-10 | 后端 | 采集就绪诊断 | `GET /api/collection/tasks/readiness` 新增 `bossExternalCollectorCommandAvailable` 和 `bossExternalCollectorCommandCheckMessage`，用于展示 BOSS 外部 worker 命令入口和本地脚本路径的静态检查结果；该检查不执行 worker，不代表登录态或第三方 CLI 参数一定可用 | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/dto/CollectionReadinessResponse.java`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java` | 已记录 |
| 2026-07-10 | 后端 | 系统设置保存行为 | `PUT /api/settings` 新增后端跨字段有效配置校验；启用真实采集缺少浏览器用户数据目录、启用 BOSS worker 缺少命令、修改 LLM 核心配置但缺少 Base URL/模型/API Key 时返回 `VALIDATION_FAILED`，且不会写入部分配置 | `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`, `src/test/java/com/example/boss/service/impl/SettingsServiceImplTests.java` | 已记录 |
| 2026-07-10 | 后端 | 逐平台采集就绪与配置元数据 | 新增 `CollectionMode` 枚举、`SettingsOptions.collectionPlatforms`、`CollectionReadiness.canCreateTask` 和 `platformReadiness`；`canStartTask` 表示全部启用平台通过静态配置预检，一键采集未通过预检时不创建任务；LLM Base URL 和云端密钥清空增加后端有效状态校验 | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java` | 已记录 |
| 2026-07-10 | 前后端 | readiness 语义与采集器注册校验 | `canStartTask`、`readyForRealCollection` 和逐平台 `ready` 统一收窄为静态配置预检；`realCollectionEnabled` 明确为授权浏览器采集开关；每个启用平台必须存在已注册 `JobPlatformCollector`，否则阻止 quick-start；前端使用“配置预检”文案，任务仍可能进入 `WAITING_MANUAL` 或 `FAILED` | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `web/src/views/collection/CollectionTasksView.vue` | 已记录 |
| 2026-07-10 | 后端 | 授权浏览器多页采集与部分结果 | 接口字段、枚举和库表不变；授权浏览器采集增加分页/滚动、跨页去重、目标与停滞限制、Chrome/Edge/Chromium 启动回退；已采数据后遇到阻断时返回既有 `PARTIAL_SUCCESS` 并先持久化岗位，前端继续按现有状态与继续任务逻辑处理 | `docs/API.md`, `docs/TECHNICAL_PRODUCT_SPEC.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `src/main/java/com/example/boss/collector/impl/AuthorizedBrowserCollectorSupport.java`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java` | 已记录 |
| 2026-07-10 | 后端 | 浏览器自动发现设置选项 | `SettingsOptions` 新增必填 `browserProfiles` 和 `browserProfileDiscoveryMessage`；每个 profile 包含 `browserCode`、`browserName`、`userDataDir`、`recommended`、`setupHint`。BOSS 推荐模式调整为 `AUTHORIZED_BROWSER`；启用真实采集时 profile 必须存在、可读且为目录 | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/service/impl/BrowserProfileDiscoveryServiceImpl.java`, `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java` | 已记录 |

## 7. 跨端请求区

前端和后端互相提出的问题、阻塞和请求写在这里。处理完成后更新状态。

| 日期 | 发起端 | 接收端 | 请求内容 | 关联文件 | 状态 |
| --- | --- | --- | --- | --- | --- |
| 2026-07-07 | 全局 | 前后端 | 后续开发前必须先读本文档，并在完成影响契约的改动后更新本文档 | `docs/PROJECT_MEMORY.md` | 生效 |
| 2026-07-07 | 全局 | 前后端 | 跨端沟通必须追加记录到前后端大模型交互记录文档 | `docs/AGENT_INTERACTION_LOG.md` | 生效 |
| 2026-07-07 | 全局 | 前后端 | `PROJECT_MEMORY.md` 和 `AGENT_INTERACTION_LOG.md` 是项目级长期记忆，任何模型都不能忘记或绕过 | `AGENTS.md`, `docs/PROJECT_MEMORY.md`, `docs/AGENT_INTERACTION_LOG.md` | 生效 |
| 2026-07-08 | 前端 | 后端 | 前端已按 `docs/openapi.yaml` 接入所有 V1 页面，请后端优先实现平台、方向、搜索条件、采集任务、岗位、技能、看板、个人技能、学习推荐和学习路线接口；后端已确认 `PARTIAL_SUCCESS` 应展示“继续任务”按钮并允许调用 `/resume` | `docs/openapi.yaml`, `docs/API.md`, `docs/FRONTEND_SPEC.md`, `web/` | CONFIRMED |
| 2026-07-08 | 后端 | 前端 | 采集任务接口已实现并可联调；真实平台采集器未接入前，创建/继续任务会保持 `WAITING_MANUAL`，明细包含 `LOGIN_REQUIRED` 与 `manualActionHint`，不会返回伪造岗位数据 | `src/main/java/com/example/boss/controller/CollectionTaskController.java`, `docs/openapi.yaml`, `web/src/views/collection/CollectionTasksView.vue` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已补齐采集任务创建前置配置保护；若系统没有任何启用招聘平台或启用岗位方向，创建任务返回 `VALIDATION_FAILED`，不会创建没有明细的失败任务 | `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`, `docs/API.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 采集任务创建请求文档已对齐 OpenAPI：`directionIds` 和 `platformIds` 必须传数组，空数组表示全部启用项；前端当前生成类型和页面调用已经符合，无需改动 | `docs/openapi.yaml`, `docs/API.md`, `web/src/views/collection/CollectionTasksView.vue`, `web/src/views/dashboard/DashboardView.vue` | DONE |
| 2026-07-08 | 后端 | 前端 | 采集任务列表/详情响应已补齐历史脏数据兜底：计数字段保持非负数字，`manualActionHint` 保持非 `null` 字符串；OpenAPI 类型无需重新生成，前端继续按现有字段展示 | `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `docs/API.md`, `docs/openapi.yaml` | DONE |
| 2026-07-09 | 后端 | 前端 | 采集任务列表/详情响应继续补齐必填字符串兜底：`taskNo`、`platformName`、`directionName`、`keyword` 对历史 `null` 返回空字符串；OpenAPI 类型无需重新生成，前端继续按现有空文本展示规则处理 | `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `docs/API.md`, `docs/openapi.yaml` | DONE |
| 2026-07-09 | 后端 | 前端 | 技能排行、技能趋势和看板已补齐统计响应清洗：无效 `daily_skill_stat` 行会被后端跳过，计数和置信度按契约范围返回；接口字段和前端生成类型不变，前端无需新增兼容逻辑 | `src/main/java/com/example/boss/domain/SkillStatResponseSanitizer.java`, `src/main/java/com/example/boss/service/impl/SkillQueryServiceImpl.java`, `src/main/java/com/example/boss/service/impl/DashboardServiceImpl.java` | DONE |
| 2026-07-09 | 后端 | 前端 | 岗位列表和详情已补齐响应兜底：必填字符串缺失时返回空字符串，详情跳过无效快照和非法技能分类；OpenAPI 类型无需重新生成，前端继续按现有空文本和空状态规则展示 | `src/main/java/com/example/boss/service/impl/JobQueryServiceImpl.java`, `docs/API.md`, `docs/openapi.yaml` | DONE |
| 2026-07-09 | 后端 | 前端 | 采集任务和看板最新任务枚举已补齐响应清洗：历史非法或缺失任务状态统一按 `FAILED` 返回，无任务看板仍返回 `PENDING`，触发类型缺失或非法时按 `MANUAL` 返回；接口字段和枚举未新增，前端无需重新生成类型 | `src/main/java/com/example/boss/domain/TaskStatusSanitizer.java`, `src/main/java/com/example/boss/domain/TriggerTypeSanitizer.java`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `src/main/java/com/example/boss/service/impl/DashboardServiceImpl.java` | DONE |
| 2026-07-09 | 后端 | 前端 | 系统设置接口新增 `llmApiKey` 与 `clearLlmApiKey`，前端系统设置页已重新生成 OpenAPI 类型并接入 API Key 设置/清空；`GET /api/settings` 不回显密钥，前端只展示 `llmApiKeyConfigured` | `docs/openapi.yaml`, `web/src/views/settings/SystemSettingsView.vue`, `web/src/plugins/element-plus.ts`, `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java` | DONE |
| 2026-07-09 | 后端 | 前端 | 系统设置接口新增 `llmProtocol`，前端已重新生成 OpenAPI 类型并按 `docs/FRONTEND_SPEC.md` 重构 `/settings/system`：提供 DeepSeek/OpenAI/通义千问/硅基流动/本地 Ollama/其他兼容服务选项，映射到协议、默认 Base URL、模型示例和 API Key 必填规则；采集配置已改成浏览器用户数据目录、显示浏览器窗口运行、平台支持范围和保存后启动采集步骤的用户可理解表述。前端已在 `docs/AGENT_INTERACTION_LOG.md` 追加 DONE 答复。 | `docs/openapi.yaml`, `docs/FRONTEND_SPEC.md`, `web/src/views/settings/SystemSettingsView.vue`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-09 | 后端 | 前端 | 配置闭环新增接口已完成前端接入：系统设置页重新生成 OpenAPI 类型后接入 `GET /api/settings/options` 和 `POST /api/settings/llm/test`；采集任务页接入 `GET /api/collection/tasks/readiness` 和 `POST /api/collection/tasks/quick-start`，让用户先看到阻塞原因/下一步建议，再一键覆盖全部启用平台、方向和搜索条件创建采集任务。 | `docs/openapi.yaml`, `docs/FRONTEND_SPEC.md`, `web/src/views/settings/SystemSettingsView.vue`, `web/src/views/collection/CollectionTasksView.vue` | DONE |
| 2026-07-10 | 后端 | 前端 | BOSS 外部采集 worker 契约已完成前端接入：系统设置页展示启用开关、命令、超时、命令示例和 stdout 输出契约；完整 readiness 诊断仍由采集任务页展示。前端不得自动安装或执行第三方工具，只保存用户填写的本地命令；后端负责执行并标准化 stdout JSON。 | `docs/openapi.yaml`, `docs/FRONTEND_SPEC.md`, `web/src/views/settings/SystemSettingsView.vue`, `web/src/views/collection/CollectionTasksView.vue`, `src/main/java/com/example/boss/collector/impl/BossExternalWorkerAdapter.java` | DONE |
| 2026-07-10 | 后端 | 前端 | 采集 readiness 新增 BOSS worker 命令静态诊断字段，前端需要重新生成 OpenAPI 类型，并在 `/collection/tasks` 展示 `bossExternalCollectorCommandAvailable` 和 `bossExternalCollectorCommandCheckMessage`；是否允许一键采集仍以后端 `canStartTask` 为准 | `docs/openapi.yaml`, `docs/FRONTEND_SPEC.md`, `docs/AGENT_INTERACTION_LOG.md`, `web/src/views/collection/CollectionTasksView.vue` | DONE |
| 2026-07-10 | 后端 | 前端 | 系统设置保存接口已补齐后端跨字段校验；未新增字段，前端无需重新生成类型，继续按现有 API 错误处理展示 `VALIDATION_FAILED` message 即可 | `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/AGENT_INTERACTION_LOG.md`, `web/src/views/settings/SystemSettingsView.vue` | DONE |
| 2026-07-10 | 前端 | 后端 | `POST /api/collection/tasks/quick-start` 应在创建任务前复用 readiness 的最低创建条件，`canStartTask=false` 时返回 `VALIDATION_FAILED`，避免看板或直接 API 绕过采集任务页的阻塞状态 | `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-10 | 前端 | 后端 | 非 `OLLAMA` 协议提交 `clearLlmApiKey=true` 且没有新 Key 时应返回 `VALIDATION_FAILED`，并保证运行时 Bean 和数据库不发生部分更新；补充 Key 清空、替换和 Ollama 清空测试 | `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`, `src/test/java/com/example/boss/service/impl/SettingsServiceImplTests.java`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-10 | 前端 | 后端 | 在 `docs/API.md` 和后端测试中明确停用方向搜索条件兼容语义：查询保留历史记录，POST/PUT 只要求方向存在，一键采集仅使用启用方向下的启用搜索条件 | `docs/API.md`, `src/test/java/com/example/boss/service/impl/SearchConditionServiceImplTests.java`, `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-10 | 后端 | 前端 | 重新生成 OpenAPI 客户端并接入 `CollectionMode`、`SettingsOptions.collectionPlatforms`、`CollectionReadiness.canCreateTask/platformReadiness`；系统设置页按结构化平台能力展示，采集任务页逐平台展示就绪状态，看板一键采集先读 readiness，按钮仍只由最新 `canStartTask` 控制 | `docs/openapi.yaml`, `docs/FRONTEND_SPEC.md`, `web/src/api/generated`, `web/src/views/settings/SystemSettingsView.vue`, `web/src/views/collection/CollectionTasksView.vue`, `web/src/views/dashboard/DashboardView.vue` | DONE |
| 2026-07-10 | 前端 | 后端 | readiness 必须把启用平台采集器注册纳入静态预检，并在契约中明确预检不保证登录态、验证码、网络、页面结构或执行成功；`realCollectionEnabled` 只表示授权浏览器采集开关 | `docs/openapi.yaml`, `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `src/test/java/com/example/boss/service/impl/CollectionTaskServiceImplTests.java`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-10 | 前端 | 后端 | 确认本地无 CORS 配置时继续使用同源 `/api`，由 `VITE_API_PROXY_TARGET` 切换 Vite 代理目标；test profile 可通过 `spring-boot.run.arguments=--server.port=...` 切换端口，`changeOrigin=true` 不影响当前后端路由 | `web/vite.config.ts`, `web/.env.example`, `docs/FRONTEND_SPEC.md`, `src/main/resources/application-test.yaml`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-10 | 前端 | 后端 | 确认普通用户系统设置简化边界：厂商预设提供 Base URL/模型，采集数量与超时有安全默认值，关闭 BOSS worker 可保留旧命令；`POST /api/settings/llm/test` 只测试已保存配置，因此前端使用“保存并测试 AI”并在切换云厂商后要求新 Key | `web/src/views/settings/SystemSettingsView.vue`, `docs/FRONTEND_SPEC.md`, `src/main/java/com/example/boss/service/impl/SettingsServiceImpl.java`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 岗位列表和详情接口已实现并可联调；采集数据入库前，列表返回空分页，详情对不存在 ID 返回 `NOT_FOUND`，前端需按空状态展示 | `src/main/java/com/example/boss/controller/JobController.java`, `docs/openapi.yaml`, `web/src/views/jobs/` | DONE |
| 2026-07-08 | 后端 | 前端 | 技能排行和趋势接口已实现并可联调；统计数据生成前返回空数组，前端需按空状态展示 | `src/main/java/com/example/boss/controller/SkillController.java`, `docs/openapi.yaml`, `web/src/views/skills/` | DONE |
| 2026-07-08 | 后端 | 前端 | 看板接口已实现并可联调；无任务时 `latestTaskStatus=PENDING`，高优先级学习项按 `priorityScore >= 80` 统计，无数据时返回 0 和空数组 | `src/main/java/com/example/boss/controller/DashboardController.java`, `docs/openapi.yaml`, `web/src/views/dashboard/DashboardView.vue` | DONE |
| 2026-07-08 | 后端 | 前端 | 个人技能画像接口已实现并可联调；`skillId` 当前允许为 `null`，技能名称按规范化值去重 | `src/main/java/com/example/boss/controller/PersonalSkillController.java`, `docs/openapi.yaml`, `web/src/views/profile/PersonalSkillsView.vue` | DONE |
| 2026-07-08 | 后端 | 前端 | 个人技能 `skillId` 自动关联已实现；接口字段不变，创建或更新个人技能时若 `normalizedName + category` 命中启用的 `skill_catalog`，响应返回标准技能 ID，否则返回 `null`，前端无需改请求结构 | `src/main/java/com/example/boss/service/impl/PersonalSkillServiceImpl.java`, `src/main/java/com/example/boss/repository/PersonalSkillRepository.java`, `docs/FRONTEND_SPEC.md`, `docs/openapi.yaml` | DONE |
| 2026-07-08 | 前端 | 后端 | 前端联调曾发现 `/api/jobs` 和 `/api/jobs/{id}` 在 H2 临时服务下返回 `INTERNAL_ERROR`；复测确认原因是本地旧后端进程，当前代码已返回空分页 `SUCCESS` 和不存在详情 `NOT_FOUND` | `src/main/java/com/example/boss/controller/JobController.java`, `web/src/views/jobs/`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端进一步修复 test profile 运行配置：`spring-boot:run` 启动 `test` profile 时会使用 H2 配置，避免落到默认 MySQL 后由 SQL 异常兜底为 `INTERNAL_ERROR` | `pom.xml`, `src/main/resources/application-test.yaml`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 学习推荐和学习路线接口已实现并可联调；无统计数据时返回空数组，生成接口按规则评分排序并写入推荐和路线，不返回示例数据 | `src/main/java/com/example/boss/controller/LearningController.java`, `docs/openapi.yaml`, `web/src/views/learning/` | DONE |
| 2026-07-08 | 后端 | 前端 | 学习推荐评分规则已抽出为 `LearningRecommendationScorer` 并补齐单元测试；接口结构、字段含义和排序口径不变，前端继续展示后端返回的分数、市场证据和规则解释，不自行重算推荐顺序 | `src/main/java/com/example/boss/domain/LearningRecommendationScorer.java`, `src/test/java/com/example/boss/domain/LearningRecommendationScorerTests.java`, `docs/openapi.yaml`, `web/src/views/learning/` | DONE |
| 2026-07-08 | 后端 | 前端 | 技能统计聚合服务已实现；接口契约不变，统计生成后 `/api/skills/ranking`、`/api/skills/trends`、看板和学习推荐将读取真实 `daily_skill_stat` 数据 | `src/main/java/com/example/boss/service/SkillStatisticService.java`, `src/main/java/com/example/boss/repository/SkillRepository.java`, `docs/openapi.yaml` | DONE |
| 2026-07-08 | 后端 | 前端 | 技能统计聚合规则已抽出为 `SkillStatisticAggregator` 并补齐单元测试；接口结构、字段含义和前端展示逻辑不变，前端继续消费 `/api/skills/ranking`、`/api/skills/trends`、看板和学习推荐返回的真实统计结果 | `src/main/java/com/example/boss/domain/SkillStatisticAggregator.java`, `src/test/java/com/example/boss/domain/SkillStatisticAggregatorTests.java`, `docs/openapi.yaml`, `web/src/views/skills/` | DONE |
| 2026-07-08 | 后端 | 前端 | 技能提取服务已实现；接口契约不变，岗位快照可通过内部服务调用 LLM 写入 `job_skill`，未配置 LLM 时任务失败并记录原因，不生成假技能 | `src/main/java/com/example/boss/service/SkillExtractionService.java`, `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`, `docs/openapi.yaml` | DONE |
| 2026-07-08 | 后端 | 前端 | 技能提取和技能统计调度已实现；接口契约不变，调度会自动尝试生成 `job_skill` 与 `daily_skill_stat`，前端继续按真实空状态和真实数据展示 | `src/main/java/com/example/boss/scheduler/SkillExtractionScheduler.java`, `src/main/java/com/example/boss/scheduler/SkillStatisticScheduler.java`, `src/main/resources/application.yaml`, `docs/openapi.yaml` | DONE |
| 2026-07-08 | 后端 | 前端 | 多平台采集适配器骨架已接入；接口契约不变，当前 6 个平台采集器仍按合规边界返回 `WAITING_MANUAL` 和 `LOGIN_REQUIRED`，不绕过平台风控、不保存账号密码、不返回伪造岗位数据 | `src/main/java/com/example/boss/collector/`, `src/main/java/com/example/boss/domain/CollectionResult.java`, `src/main/java/com/example/boss/service/impl/CollectionTaskServiceImpl.java`, `docs/openapi.yaml` | DONE |
| 2026-07-08 | 后端 | 前端 | 采集结果落库链路已接入；接口契约不变，采集器一旦返回真实成功岗位项，岗位主表、岗位快照和待处理技能提取任务会落库，随后 `/api/jobs` 和 `/api/jobs/{id}` 可读取真实岗位数据 | `src/main/java/com/example/boss/service/CollectedJobPersistenceService.java`, `src/main/java/com/example/boss/service/impl/CollectedJobPersistenceServiceImpl.java`, `src/main/java/com/example/boss/service/SkillExtractionService.java`, `docs/openapi.yaml` | DONE |
| 2026-07-08 | 后端 | 前端 | 每日采集调度已实现；接口契约不变，调度创建的任务会以 `triggerType=SCHEDULED` 出现在现有采集任务列表和详情中，当前默认平台采集器仍可能返回 `WAITING_MANUAL` | `src/main/java/com/example/boss/scheduler/CollectionScheduler.java`, `src/main/resources/application.yaml`, `docs/openapi.yaml`, `web/src/views/collection/CollectionTasksView.vue` | DONE |
| 2026-07-08 | 后端 | 前端 | 采集任务状态汇总规则已抽出为 `CollectionTaskStatusAggregator` 并补齐单元测试；接口结构、`TaskStatus` 枚举和前端展示规则不变，前端继续按现有状态文案与操作按钮条件处理 | `src/main/java/com/example/boss/domain/CollectionTaskStatusAggregator.java`, `src/test/java/com/example/boss/domain/CollectionTaskStatusAggregatorTests.java`, `docs/openapi.yaml`, `web/src/views/collection/CollectionTasksView.vue` | DONE |
| 2026-07-08 | 后端 | 前端 | 授权浏览器真实采集基础已接入；接口契约不变，真实平台采集默认关闭，启用需配置 `COLLECTOR_REAL_ENABLED=true` 和 `COLLECTOR_USER_DATA_DIR`，前端继续按现有 `WAITING_MANUAL`、`LOGIN_REQUIRED`、`CAPTCHA_REQUIRED`、`ACCESS_LIMITED` 展示人工处理提示 | `src/main/java/com/example/boss/collector/impl/AuthorizedBrowserCollectorSupport.java`, `src/main/resources/application.yaml`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `docs/TECHNICAL_PRODUCT_SPEC.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 平台访问阻断检测规则已抽出为 `PlatformAccessBlockDetector` 并补齐单元测试；接口结构和状态枚举不变，遇到登录、验证码、安全验证、人机验证、访问受限或风控内容时仍返回人工处理状态，前端继续按现有采集失败类型展示 | `src/main/java/com/example/boss/domain/PlatformAccessBlockDetector.java`, `src/test/java/com/example/boss/domain/PlatformAccessBlockDetectorTests.java`, `src/main/java/com/example/boss/collector/impl/AuthorizedBrowserCollectorSupport.java`, `docs/openapi.yaml` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已新增 OpenAPI 契约测试；接口契约不变，后续新增或修改 Controller 路由时必须同步 `docs/openapi.yaml`，否则 `mvn test` 会失败，前端继续以 OpenAPI 生成类型为准 | `src/test/java/com/example/boss/OpenApiContractTests.java`, `docs/openapi.yaml`, `docs/BACKEND_IMPLEMENTATION_SPEC.md` | DONE |
| 2026-07-08 | 前端 | 后端 | 前端拟在技能趋势页复用 `GET /api/skills/ranking` 的同范围排行结果作为 `skillNames` 候选项；后端确认排行和趋势都读取 `daily_skill_stat`，相同方向、平台、日期范围下可共享 `skillName` 作为候选，趋势接口会按后端规则规范化后匹配 `normalized_name` | `docs/openapi.yaml`, `docs/FRONTEND_SPEC.md`, `web/src/views/skills/SkillTrendsView.vue`, `docs/AGENT_INTERACTION_LOG.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已补齐参数校验兜底；前端可继续做本地校验，但绕过前端校验时后端会统一返回 `VALIDATION_FAILED`，覆盖分页、日期范围、必填方向、技能趋势数量、个人技能等级、路径变量类型错误、请求体缺失和 JSON 格式错误 | `src/main/java/com/example/boss/handler/GlobalExceptionHandler.java`, `src/test/java/com/example/boss/BossApplicationTests.java`, `docs/BACKEND_IMPLEMENTATION_SPEC.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已明确岗位薪资字段口径：`salaryText` 展示原始平台文本，`salaryMin`/`salaryMax` 是解析后的人民币月薪金额；前端生成类型已同步字段说明，展示数值化薪资或平均薪资时应使用解析字段 | `docs/openapi.yaml`, `docs/API.md`, `docs/FRONTEND_SPEC.md`, `web/src/api/generated/models/JobSummary.ts` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已按数据库字段约束补齐倒置薪资区间保护；当解析后 `salaryMin > salaryMax` 时两个字段都会返回 `null`，前端不需要自行修正倒置区间 | `src/main/java/com/example/boss/collector/SalaryParser.java`, `src/test/java/com/example/boss/collector/SalaryParserTests.java`, `docs/DATABASE_SCHEMA.md` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已补齐 LLM 技能提取结果落库前清洗；空名、缺分类、重复规范化名、超长文本和越界置信度会在后端内部处理，接口路径、字段、枚举和库表结构不变 | `src/main/java/com/example/boss/domain/SkillExtractionResultSanitizer.java`, `src/main/java/com/example/boss/service/impl/SkillExtractionServiceImpl.java`, `src/test/java/com/example/boss/domain/SkillExtractionResultSanitizerTests.java` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已补齐 LLM 技能提取 JSON 到领域对象的容错解析；`category` 大小写不敏感，个别技能项分类或置信度异常会由后端跳过或归空后清洗，接口路径、字段、枚举和库表结构不变 | `src/main/java/com/example/boss/client/LlmSkillExtractionResponseParser.java`, `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`, `src/test/java/com/example/boss/client/LlmSkillExtractionResponseParserTests.java` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已补齐失败技能提取任务重新排队逻辑；修复 LLM 配置或响应问题后，已失败或处理中断的同快照任务可重置为 `PENDING` 再执行，已 `SUCCESS` 的任务保持复用不重复提取；接口路径、字段、枚举和库表结构不变 | `src/main/java/com/example/boss/service/impl/SkillExtractionServiceImpl.java`, `src/test/java/com/example/boss/service/impl/SkillExtractionServiceImplTests.java` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已补齐技能提取调度候选过滤；调度器只选择当前模型和提示词版本下未成功的快照，已成功快照不会占满批次，接口路径、字段、枚举和库表结构不变 | `src/main/java/com/example/boss/mapper/JobPostingSnapshotMapper.java`, `src/main/java/com/example/boss/service/SkillExtractionService.java`, `src/main/java/com/example/boss/scheduler/SkillExtractionScheduler.java`, `src/test/java/com/example/boss/BossApplicationTests.java` | DONE |
| 2026-07-08 | 后端 | 前端 | 后端已补齐 OpenAI 兼容 LLM 客户端重试测试；HTTP 失败后重试 1 次、连续失败停止重试的行为已有本地测试保护，接口路径、字段、枚举和库表结构不变 | `src/main/java/com/example/boss/client/OpenAiCompatibleLlmClient.java`, `src/test/java/com/example/boss/client/OpenAiCompatibleLlmClientTests.java` | DONE |
| 2026-07-10 | 后端 | 前端 | 授权浏览器采集已支持多页、跨页去重和后续阻断后的部分结果落库，并增加 Chrome/Edge/Playwright Chromium 启动回退；未新增接口字段或枚举，前端无需重新生成类型，继续按既有 `PARTIAL_SUCCESS` 状态展示阻断原因并允许继续任务 | `docs/API.md`, `docs/BACKEND_IMPLEMENTATION_SPEC.md`, `src/main/java/com/example/boss/collector/impl/AuthorizedBrowserCollectorSupport.java`, `web/src/views/collection/CollectionTasksView.vue` | DONE |
| 2026-07-10 | 后端 | 前端 | 重新生成 OpenAPI 客户端并接入 `browserProfiles/browserProfileDiscoveryMessage`；系统设置普通采集流程改为选择自动检测浏览器，手动路径只放高级区。LLM 普通流程只展示厂商、模型、API Key 和测试，协议/Base URL 与 BOSS worker 命令放高级区 | `docs/openapi.yaml`, `docs/FRONTEND_SPEC.md`, `web/src/api/generated`, `web/src/views/settings/SystemSettingsView.vue`, `docs/AGENT_INTERACTION_LOG.md` | DONE |

## 8. 当前开发顺序建议

### 8.1 后端优先

1. 落 Flyway 和基础表结构。
2. 实现 OpenAPI 中的基础字典和搜索条件接口。
3. 实现统一响应和异常处理。
4. 实现采集任务状态机。已完成首版。
5. 实现岗位、技能、看板、学习推荐接口。岗位查询、技能查询、看板、学习推荐和学习路线已完成首版。

### 8.2 前端优先

1. 初始化 `web/` 工程。
2. 接入 OpenAPI 类型生成。
3. 搭建布局、路由、菜单。
4. 先开发配置、采集任务、岗位列表页面。
5. 再开发看板、技能趋势和学习路线页面。

## 9. 迭代日志

| 日期 | 执行者 | 区域 | 内容 | 验证 |
| --- | --- | --- | --- | --- |
| 2026-07-07 | Codex | 文档 | 创建 PRD、技术说明、数据库设计、后端规格、前端规格、API 文档、OpenAPI 契约 | 已做文件存在检查、OpenAPI 引用完整性检查 |
| 2026-07-07 | Codex | 协作 | 创建项目全局记忆与协作中心 | 本文件建立 |
| 2026-07-07 | Codex | 协作 | 创建前后端大模型交互记录文档 | 已建立 `docs/AGENT_INTERACTION_LOG.md` 并写入全局协作规则 |
| 2026-07-07 | Codex | 协作 | 强化项目级长期记忆规则 | 已写入 `AGENTS.md`、本文档和 `docs/AGENT_INTERACTION_LOG.md` |
| 2026-07-08 | Codex | 后端 | 完成后端第一阶段地基：依赖、配置、Flyway V1、公共响应、基础字典与搜索条件接口 | `mvn -q test` 通过；H2 测试库执行 Flyway；真实 HTTP 调用 `/api/platforms` 成功 |
| 2026-07-08 | Codex | 前端 | 初始化 `web/` 前端工程，接入 OpenAPI 类型生成、后台布局、路由菜单和 V1 页面首版正式接口调用 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 跨端 | 确认采集任务 `PARTIAL_SUCCESS` 应展示“继续任务”按钮，并同步前端规格与页面条件 | `npm run typecheck`、`npm run build` 通过；`http://localhost:5173/` 返回 200 |
| 2026-07-08 | Codex | 后端 | 完成采集任务接口和状态机首版：创建、分页、详情、继续、取消；真实采集器接入前返回 `WAITING_MANUAL` 人工处理提示，不伪造岗位数据 | `mvn -q test` 通过；Spring Boot 随机端口 HTTP 烟测覆盖采集任务生命周期 |
| 2026-07-08 | Codex | 后端 | 完成岗位查询接口首版：列表分页、详情查询、平台/方向/日期/技能/城市/关键词过滤链路；无数据时返回真实空状态 | `mvn -q test` 通过；Spring Boot 随机端口 HTTP 烟测覆盖岗位空分页和详情 `NOT_FOUND` |
| 2026-07-08 | Codex | 后端 | 完成技能排行和趋势接口首版：读取 `daily_skill_stat`，聚合排行、趋势点和趋势变化率；无数据时返回真实空数组 | `mvn -q test` 通过；Spring Boot 随机端口 HTTP 烟测覆盖技能排行和趋势空状态 |
| 2026-07-08 | Codex | 后端 | 完成看板接口首版：市场总览、平台对比、方向对比；空数据返回稳定 0 和空数组 | `mvn -q test` 通过；Spring Boot 随机端口 HTTP 烟测覆盖三个看板接口 |
| 2026-07-08 | Codex | 后端 | 完成个人技能画像接口首版：列表、创建、更新、删除、分类/关键词查询、等级校验和规范化去重 | `mvn -q test` 通过；Spring Boot 随机端口 HTTP 烟测覆盖个人技能 CRUD |
| 2026-07-08 | Codex | 前端 | 完成基础接口真实联调：通过 `http://localhost:5173/api` 代理验证平台、方向、搜索条件新增/更新/筛选、采集任务创建/详情/继续/取消/分页 | `mvn -q test` 通过；`/api/platforms`、`/api/directions`、`/api/search-conditions`、`/api/collection/tasks` 经 Vite 代理返回 200 |
| 2026-07-08 | Codex | 跨端 | 前端联调发现岗位接口当前返回 `INTERNAL_ERROR`，已记录并交给后端模型修复 | `docs/AGENT_INTERACTION_LOG.md` 已追加 OPEN 记录 |
| 2026-07-08 | Codex | 前端 | 复测岗位、技能排行、看板和个人技能画像接口；岗位接口异常确认为旧后端进程导致，当前服务已按契约返回 | Vite 代理验证 `/api/jobs` 返回 `SUCCESS` 空分页、`/api/jobs/999999` 返回 `NOT_FOUND`、技能排行/看板/个人技能接口返回预期结构 |
| 2026-07-08 | Codex | 后端 | 修复 `spring-boot:run` 下 `test` profile 未加载 H2 配置导致岗位接口可能落到默认 MySQL 并返回 `INTERNAL_ERROR` 的问题 | `mvn -q test` 通过；`mvn spring-boot:run -Dspring-boot.run.profiles=test -Dspring-boot.run.arguments=--server.port=18080` 后 HTTP 验证 `/api/jobs` 返回 `SUCCESS` 空分页，`/api/jobs/999999` 返回 `NOT_FOUND` |
| 2026-07-08 | Codex | 后端 | 完成学习推荐和学习路线接口首版：查询推荐、生成推荐、查询路线；按规则评分排序，统计为空时返回真实空数组 | `mvn -q test` 通过；HTTP 烟测覆盖学习接口空状态、评分生成和路线生成 |
| 2026-07-08 | Codex | 后端 | 完成技能统计聚合服务首版：从岗位快照、岗位主表和技能明细生成 `daily_skill_stat`，按岗位数和提及数排序写入排名 | `mvn -q test` 通过；集成测试造真实岗位/快照/技能数据并验证 `/api/skills/ranking` 返回聚合结果 |
| 2026-07-08 | Codex | 前端 | 完成学习推荐和 3 个月学习路线页面空状态联调，并修正生成接口空结果时的前端提示文案 | Vite 代理验证 `/api/learning/recommendations`、`/api/learning/recommendations/generate`、`/api/learning/plan` 返回 `SUCCESS` 空数组；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 后端 | 完成技能提取服务首版：OpenAI 兼容 LLM 客户端、提取任务状态、输入哈希复用、技能目录规范化和 `job_skill` 落库 | `mvn -q test` 通过；集成测试使用本地假 LLM 验证 `skill_extraction_task=SUCCESS` 和 `job_skill` 写入 |
| 2026-07-08 | Codex | 后端 | 完成技能提取和技能统计调度首版：启用 Spring Scheduling，定时处理快照候选并每日聚合方向/平台统计 | `mvn -q test` 通过；集成测试直接调用调度器验证快照提取、统计生成和 `/api/skills/ranking` 可读 |
| 2026-07-08 | Codex | 后端 | 完成多平台采集适配器骨架：统一采集接口、注册表、采集上下文/结果对象和 6 个平台实现类；采集任务服务改为通过注册表执行平台采集器 | `mvn -q test` 通过；采集任务 HTTP 烟测覆盖 `WAITING_MANUAL`、`LOGIN_REQUIRED` 和人工处理提示 |
| 2026-07-08 | Codex | 后端 | 完成采集结果落库链路：成功采集结果可写入岗位主表、岗位快照并创建待处理技能提取任务，岗位列表和详情可读取真实入库岗位 | `mvn -q test` 通过；测试采集器经 `/api/collection/tasks` 写入 3 条岗位快照，并经 `/api/jobs`、`/api/jobs/{id}` 真实 HTTP 验证可读 |
| 2026-07-08 | Codex | 后端 | 完成每日采集调度首版：`CollectionScheduler` 默认每天 08:00 创建并执行 `SCHEDULED` 采集任务，采集配置支持环境变量覆盖 | `mvn -q test` 通过；集成测试直接触发调度器并通过 `/api/collection/tasks` HTTP 分页验证 `triggerType=SCHEDULED` 任务可见 |
| 2026-07-08 | Codex | 后端 | 完成授权浏览器真实采集基础：新增采集配置，6 个平台采集器复用本机授权浏览器 profile，默认关闭真实外部访问，登录/验证码/风控场景返回人工处理状态 | `mvn -q test` 通过；默认配置下采集任务仍返回 `WAITING_MANUAL`，不访问外部招聘平台 |
| 2026-07-08 | Codex | 后端 | 新增 OpenAPI 契约测试：扫描后端 Controller 映射并解析 `docs/openapi.yaml`，校验端点集合一致和每个 operation 的 200 JSON schema | `mvn -q test` 通过；`OpenApiContractTests` 2 个用例通过，`BossApplicationTests` 13 个用例通过 |
| 2026-07-08 | Codex | 后端 | 完成个人技能与标准技能目录自动关联：创建/更新个人技能时按 `normalized_name + category` 匹配启用目录，命中写入 `skill_id`，未命中清空关联 | `mvn -q test` 通过；个人技能 HTTP 集成测试覆盖 `Spring Boot` 命中目录返回 `skillId` 和更新为非目录技能后返回 `skillId=null` |
| 2026-07-08 | Codex | 前端 | 优化页面空状态文案：采集任务、采集明细、搜索条件、学习路线、岗位技能提取和岗位快照不再复用岗位/推荐空态文案 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 学习优先级页面新增展示 `evidenceSummary` 市场证据摘要，使推荐分数、规则解释和市场证据同时可见 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 技能趋势页新增基于技能排行接口的候选技能选择：首次进入可自动选取 Top 5 技能并加载趋势，筛选变化时刷新候选，仍支持手动输入技能名，并补充日期范围清空后的近 30 天兜底 | `docs/FRONTEND_SPEC.md` 和 `docs/AGENT_INTERACTION_LOG.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 看板“手动采集”创建任务成功后跳转到采集任务页并通过 `taskId` 查询参数自动打开详情；采集任务列表点击详情同步 `taskId`，关闭详情清理该参数；看板和采集任务页补充日期范围清空兜底 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 采集任务详情抽屉补齐“继续任务”和“取消任务”操作，复用已确认的任务状态规则，使从看板跳转打开任务详情后可直接处理人工等待任务 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 统一技能等级展示：新增 0-5 级等级文案，个人技能画像、学习优先级和学习路线页面展示“数字 + 含义”，个人技能表单改为等级下拉选择 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐技能排行榜、岗位列表和学习优先级页面的日期范围清空兜底，清空后下一次查询或生成自动恢复近 30 天，避免空值日期范围触发前端运行时错误 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 统一岗位列表/详情、采集明细、搜索条件、个人技能备注和学习路线中的空文本展示，真实字段为空时显示 `-`，并在岗位列表隐藏空详情外链 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 完成首版构建拆包优化：业务页面路由级懒加载，ECharts 按需注册柱线图模块，Vite 将 Vue、Element Plus、ECharts 和通用 vendor 拆为独立 chunk；入口 JS 由约 2.14MB 降到约 7.52KB | `npm run typecheck`、`npm run build` 通过；仍保留 Element Plus vendor chunk 大于 500KB 的非阻塞告警 |
| 2026-07-08 | Codex | 前端 | 完成 Element Plus 按需运行时注册：移除全量 `ElementPlus` 插件，按实际使用组件注册全局组件，程序式消息和确认框改为深路径导入；Element Plus JS chunk 从约 798KB 降到约 370KB | `npm run typecheck`、`npm run build` 通过；大 chunk 告警已消除，仅剩 `@vueuse/core` 纯注释非阻塞告警 |
| 2026-07-08 | Codex | 前端 | 完成 Element Plus 样式按需导入：移除全量 `element-plus/dist/index.css`，按实际组件和必要依赖导入 theme-chalk 样式；Element Plus CSS chunk 从约 357KB 降到约 151KB | `npm run typecheck`、`npm run build` 通过；仅剩 `@vueuse/core` 纯注释非阻塞告警 |
| 2026-07-08 | Codex | 前端 | 补齐确认弹窗和表单校验边界：用户取消采集任务取消/个人技能删除确认框时直接返回，个人技能和搜索条件表单校验失败时不进入保存请求，避免未处理 Promise | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐个人技能和搜索条件弹窗表单的旧校验状态清理；每次打开新建或编辑弹窗后都会清除上一轮校验提示，避免错误状态跨表单残留 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐搜索条件弹窗方向字段正整数校验；字典为空导致 `directionId=0` 时保存会被表单校验拦截，避免提交无效方向 ID | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 统一必选方向筛选的主动查询校验：技能排行、技能趋势、学习优先级和 3 个月学习路线在未选择方向时提示并阻止请求，初始化阶段保持静默空态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐看板方向对比和平台对比图表空态；接口返回空数组时展示明确空态文案，有数据时才渲染 ECharts 图表 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐个人技能和搜索条件表单文本空白输入边界；必填文本按 trim 后判空，保存请求提交 trim 后的文本字段，避免前端放行后端 `NotBlank` 会拒绝的输入 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐自由文本筛选参数归一化：岗位列表、个人技能和技能趋势的手动文本筛选会在请求前 trim，全空白文本不提交，趋势技能名会过滤空值并去重 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐岗位详情路由参数边界：`/jobs/:id` 非正整数时展示本地校验错误且不请求后端，同一详情组件中 `id` 变化会重新加载详情 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务 `taskId` 查询参数边界：无效 `taskId` 展示本地校验错误，不打开详情抽屉且不请求任务详情接口 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐采集明细失败类型中文展示：`LOGIN_REQUIRED`、`CAPTCHA_REQUIRED`、`ACCESS_LIMITED` 等 `failureType` 在详情抽屉中显示可读文案 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐分页列表页边界：岗位列表和采集任务页切换每页数量时回到第 1 页，后端返回 `total > 0` 但当前页无记录时自动回退最后一页重新请求 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐个人技能和搜索条件表单的 OpenAPI 长度约束校验：技能名称/关键词最多 100 字，搜索条件城市/经验/薪资最多 64 字，个人技能备注最多 1000 字，且全国搜索条件清空城市字段提交 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 优化采集任务操作按钮 loading 粒度：手动采集使用独立加载态，继续/取消任务按任务 ID 精确绑定加载态，并禁用同一任务的相反操作 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 优化看板页操作按钮 loading 粒度：“手动采集”和“生成学习推荐”使用独立加载态，并在动作开始时清理旧错误提示 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 优化个人技能删除按钮 loading 粒度：删除请求按技能 ID 绑定按钮加载态，删除中禁用同一行编辑和其他行删除按钮，不再用整表 loading 表示删除请求 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐全局空文本展示兜底：`formatEmpty` 将全空白字符串按空文本显示为 `-`，避免真实后端空白字段在表格或详情区留白 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 统一置信度比例展示：岗位详情技能提取 `confidence`、技能排行榜和看板 Top 技能 `avgConfidence` 均按百分比展示，学习推荐规则分数继续按 2 位小数展示 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐全局百分比和分数非有限数字兜底：`formatPercent` 和 `formatScore` 遇到 `NaN`、`Infinity` 等异常数值时显示 `-`，避免异常统计值污染展示 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐纯日期格式化边界：OpenAPI `format: date` 的 `YYYY-MM-DD` 字符串按原值展示，避免浏览器时区偏移导致日期显示为前一天 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐岗位外链空白边界：岗位列表和岗位详情按 trim 后的 `detailUrl` 决定是否展示外链，全空白时不渲染新窗口链接 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 修正技能趋势页日期范围清空行为：清空日期范围时不由候选技能监听立即恢复默认范围，下一次主动查询时再恢复近 30 天并请求接口 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐个人技能等级范围校验：新增整数范围表单校验器，`currentLevel` 和 `targetLevel` 保存前必须为 0-5 之间的安全整数 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务详情请求过期响应保护：详情抽屉打开、切换或关闭时令旧请求失效，避免旧响应覆盖当前抽屉状态 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐手动采集创建与详情旧请求的竞争边界：创建成功后令旧详情请求失效，并直接记录新任务 ID，避免旧响应覆盖新任务详情或路由同步重复请求 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务继续/取消后的详情更新边界：动作返回详情只更新当前打开且同 ID 的抽屉，列表行操作不隐式切换详情选中任务 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐看板、学习推荐、岗位列表和采集任务列表的并发请求保护：旧响应不会覆盖最新查询或生成结果，分页空页回退按请求参数快照判断 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐岗位详情、技能排行、技能趋势、学习路线、个人技能和搜索条件的并发请求保护，并将个人技能/搜索条件保存互斥前移到表单校验阶段 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 对齐后端薪资解析字段口径：岗位列表/详情展示原始薪资和解析月薪区间，技能排行和看板 Top 技能列名改为“平均月薪”，薪资格式化补齐单边值兜底 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 优化全局字典 Store：成功加载后按加载标记缓存合法空数组，同一时刻重复加载复用进行中的请求，失败后保留重试能力 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐倒置薪资区间展示兜底：异常响应中 `salaryMin > salaryMax` 时按无解析薪资处理，不展示倒置月薪区间 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 抽出统一日期范围兜底工具：日期范围为空、不完整或非 `YYYY-MM-DD` 时主动请求前恢复近 30 天，技能趋势清空日期时不自动刷新候选技能 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐看板方向对比和平台对比明细表，展示接口已返回的平均月薪上限和方向热门技能字段，避免真实数据字段只进入图表不落地可读展示 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐有副作用按钮动作入口互斥：手动采集和生成学习推荐在 loading 中直接返回，避免极快重复点击发出重复 POST 请求 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐学习推荐可追溯字段展示：学习优先级表格新增统计区间和生成时间，推荐结果可对应统计窗口和生成批次 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐岗位技能来源展示：岗位详情技能提取结果表新增 `source` 来源列，使技能提取结果可对应来源字段 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过 |
| 2026-07-08 | Codex | 前端 | 补齐规范化技能名展示：看板、技能排行、技能趋势、岗位详情、个人技能、学习推荐和学习路线在 `normalizedName` 与 `skillName` 不同时辅助展示规范化名称 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务详情时间字段展示：详情抽屉展示任务开始/结束、创建/更新时间，采集明细展示运行开始/结束时间 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集明细搜索条件来源展示：采集任务详情明细表新增 `searchConditionId`，便于追踪运行记录来源 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐看板 Top 技能趋势变化展示：市场总览技能热度 Top 10 表新增 `trendChangeRate` 趋势变化列 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务列表和岗位快照历史的可追溯字段展示：采集任务列表新增失败原因列，岗位详情快照历史新增原始描述列 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐 3 个月学习路线来源展示：学习路线计划表新增来源列，展示方向名称和推荐 ID | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐搜索条件 ID 展示：搜索条件列表新增 ID 列，便于与采集任务详情中的搜索条件 ID 对应 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐技能趋势明细展示：技能趋势页新增趋势明细表，展示日期、技能、分类、岗位数和提及次数 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐学习推荐 ID 展示：学习优先级列表新增推荐 ID 列，便于与 3 个月学习路线中的推荐 ID 对应 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐岗位实体 ID 展示：岗位列表、岗位详情、技能提取结果和快照历史展示对应实体 ID | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐个人技能实体与目录关联 ID 展示：个人技能画像列表展示个人技能 ID 和可空标准技能 ID，未关联目录时显示 `-` | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务实体定位字段展示：采集任务列表展示任务 ID，详情和采集明细展示任务、运行、平台和方向 ID | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐学习路线计划项定位字段展示：3 个月学习路线展示计划 ID，并在来源列展示方向 ID 和推荐 ID | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐搜索条件方向定位字段展示：搜索条件列表新增方向 ID 列，便于与采集任务明细和方向字典记录对齐 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐看板对比明细定位字段展示：方向对比明细新增方向 ID，平台对比明细新增平台 ID | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐岗位平台和方向定位字段展示：岗位列表和详情在平台、方向名称下方辅助展示平台 ID 和方向 ID | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐学习推荐方向定位字段展示：学习优先级列表新增方向列，展示方向名称和方向 ID | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐字典加载态动作保护：依赖平台/方向字典的页面在字典加载中禁用相关筛选和动作入口，并合并按钮 loading 状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐长文本表格列溢出保护：采集、岗位、学习路线、个人技能和搜索条件页的高风险长文本列使用表格 tooltip 展示完整内容 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐字典失败后的用户动作重试：依赖平台/方向字典的页面在字典失败后再次操作时先重试字典加载，重试成功后继续当前动作 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 收敛字典失败重试入口：全局字典 Store 新增 `retryFailedDictionaries()`，7 个依赖字典页面移除重复本地重试 helper 并复用 Store 方法 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐字典加载态按钮 loading 合并遗漏：看板顶部动作、学习优先级顶部生成推荐、搜索条件新建/保存按钮在字典加载中显示 loading | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐搜索条件保存入口的字典失败重试：保存前复用 `retryFailedDictionaries()`，重试成功后为无方向的新建表单补首个可用方向 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐搜索条件新建入口方向字典保护：方向字典重试失败时不打开新建弹窗，无可用方向时提示无法新建，避免用户进入不可完成的表单 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务无效 `taskId` 的详情请求失效保护：URL 切换到非法任务 ID 时同步废弃旧详情请求，避免旧响应回写抽屉状态 | `npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务 `taskId` 移除时的路由同步关闭行为：路由不再包含任务 ID 时关闭当前详情抽屉并废弃旧详情请求 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务取消确认期间的任务级互斥：确认弹窗打开期间按任务 ID 锁住取消/继续动作，避免重复确认框和交叉操作 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐个人技能删除确认期间的记录级互斥：确认弹窗打开期间按技能 ID 锁住删除动作，避免重复确认框和并发删除 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐学习优先级请求范围快照保护：学习推荐查询或生成返回时会校验方向和日期范围仍与发起请求一致，筛选已变化的旧响应不再回写表格或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐技能排行榜请求范围快照保护：技能排行查询返回时会校验方向、平台、分类和日期范围仍与发起请求一致，筛选已变化的旧响应不再回写表格或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐市场总览请求范围快照保护：看板查询返回时会校验方向和日期范围仍与发起请求一致，筛选已变化的旧响应不再回写总览、平台对比、方向对比或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐岗位列表请求范围快照保护：岗位分页查询返回时会校验分页、方向、平台、技能、城市、关键词和日期范围仍与发起请求一致，筛选已变化的旧响应不再回写表格、总数或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐采集任务列表请求范围快照保护：采集任务分页查询返回时会校验分页、状态和日期范围仍与发起请求一致，筛选已变化的旧响应不再回写表格、总数或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐看板生成学习推荐请求范围快照保护：生成推荐返回时会校验方向和日期范围仍与发起请求一致，筛选已变化的旧响应不再弹提示或触发看板刷新 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐 3 个月学习路线请求范围快照保护：学习路线查询返回时会校验方向仍与发起请求一致，方向已变化的旧响应不再回写路线分组或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐技能趋势请求范围快照保护：候选技能响应校验方向、平台和日期范围，趋势响应校验方向、平台、技能名列表和日期范围，筛选已变化的旧响应不再回写候选项、趋势图、明细或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐个人技能列表请求范围快照保护：个人技能查询返回时会校验分类和关键词仍与发起请求一致，筛选已变化的旧响应不再回写表格或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐搜索条件列表请求范围快照保护：搜索条件查询返回时会校验方向和启用状态仍与发起请求一致，筛选已变化的旧响应不再回写表格或错误状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐表单保存中的弹窗关闭保护：个人技能和搜索条件保存请求进行中禁用取消、右上角关闭、遮罩关闭和 Esc 关闭，避免旧保存响应影响重新打开的表单 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐看板和采集任务页卸载后异步响应保护：页面离开后未完成的手动采集、列表、详情、继续和取消响应不再弹提示、写状态、刷新列表或改写路由 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐学习优先级页卸载后异步响应保护：页面离开后未完成的学习推荐查询或生成响应不再回写表格、错误状态或弹出提示 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐只读查询页卸载后异步响应保护：岗位列表、岗位详情、技能排行、技能趋势和学习路线离开页面后忽略未完成查询响应 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐表单页卸载后异步响应保护：个人技能和搜索条件离开页面后忽略未完成列表、保存、删除和新建前字典重试响应 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐未知前端路径兜底路由：Vue Router 增加布局内 catch-all 路由和“页面不存在”页面，未知地址不再渲染空白页，并可返回市场总览 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`http://localhost:5173/` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐全局路由标题和详情页菜单高亮：路由切换后同步浏览器标签页标题，岗位详情通过 `meta.activeMenu` 高亮左侧“岗位列表”入口 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`http://localhost:5173/`、`/jobs/1` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐后台布局窄屏响应式兜底：移除全局固定最小宽度，侧栏在窄屏下改为顶部横向菜单，页面动作、筛选项、指标网格、两列内容区和描述列表支持换行或单列展示 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`http://localhost:5173/`、`/dashboard` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐弹窗和抽屉窄屏响应式兜底：个人技能和搜索条件表单弹窗宽度受视口约束，窄屏下表单标签顶部排列，采集任务详情抽屉窄屏全宽 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/profile/skills`、`/settings/search-conditions`、`/collection/tasks` 和 `/` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐公共图表容器尺寸响应：`EChartPanel` 增加 `ResizeObserver` 和动画帧节流 resize，布局折叠、窄屏切换或图表配置更新后自动重排画布 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/dashboard`、`/skills/trends` 和 `/` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐顶部栏 API 目标动态展示：布局顶部不再写死 `localhost:1234`，改为复用 API Client 基地址口径，配置 `VITE_API_BASE_URL` 时展示该值，未配置时展示同源 `/api` | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard` 和 `/jobs` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐宽表窄屏响应式兜底：全局表格限制在内容容器内，窄屏下固定操作列降级为普通列，避免岗位、采集任务、个人技能和搜索条件等宽表遮挡正文 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐分页控件窄屏响应式兜底：全局分页允许换行，窄屏下左对齐并取消尺寸选择和跳转输入的左外边距，避免岗位列表和采集任务分页撑破内容容器 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/`、`/jobs`、`/collection/tasks` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐顶部 API 目标长文本兜底：API 目标标签限制最大宽度并省略长地址，同时通过原生标题提示保留完整请求基地址 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/jobs` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐图表长标签显示兜底：看板方向/平台柱状图增加图例并倾斜类目轴标签，技能趋势图改为可滚动图例，降低真实长名称重叠风险 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/trends` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐技能趋势技能选择变化的旧结果失效保护：技能名列表变化时立即清空当前趋势图并递增趋势请求令牌，主动查询在技能名归一化后再创建请求令牌，避免自身请求被误判过期 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/trends` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 补齐查询型页面筛选变化后的旧结果失效保护：市场总览、技能排行、岗位列表、采集任务、个人技能、搜索条件、学习优先级和学习路线修改筛选后立即清空旧结果并废弃在途旧查询 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 前端 | 收紧日期时间格式化实现：`formatDateTime` 改为按本地时间确定性拼接 `YYYY-MM-DD HH:mm:ss`，避免依赖运行时区域格式细节 | `npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-08 | Codex | 后端 | 补齐参数校验和绑定异常兜底：分页、日期、必填方向、技能趋势数量、个人技能等级、路径变量类型和模型绑定错误统一返回 `VALIDATION_FAILED` | `mvn -q test` 通过；`BossApplicationTests` 新增 HTTP 校验用例，`OpenApiContractTests` 继续通过 |
| 2026-07-08 | Codex | 后端 | 补齐请求体不可读异常兜底：请求体缺失或 JSON 格式错误统一返回 `VALIDATION_FAILED`，避免畸形请求落入 `INTERNAL_ERROR` | 升级权限下 `mvn -q test` 通过；后端 74 个测试通过，接口路径、字段和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 补齐采集任务创建前置配置保护：无启用平台或无启用方向时直接返回 `VALIDATION_FAILED`，避免创建无明细失败任务 | 升级权限下 `mvn -q test` 通过；后端 76 个测试通过，采集任务接口路径、字段和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 对齐采集任务创建请求文档：`directionIds` 和 `platformIds` 在 `docs/API.md` 中改为必填数组，并补充漏传数组字段返回 `VALIDATION_FAILED` 的 HTTP 回归测试 | 升级权限下 `mvn -q test` 通过；后端 76 个测试通过，OpenAPI 和前端生成类型无需变化 |
| 2026-07-08 | Codex | 后端 | 抽出可测试薪资解析工具并同步薪资字段口径：`salaryMin`/`salaryMax` 为人民币月薪金额，支持常见 K、千/月、万/月、万/年格式，无法解析时不造数 | `npm run typecheck`、`npm run build`、`mvn -q test` 通过；`SalaryParserTests` 6 个用例通过 |
| 2026-07-08 | Codex | 后端 | 补齐倒置薪资区间保护：解析后 `salaryMin > salaryMax` 的平台薪资文本视为无效，两个字段均返回 `null`，避免污染薪资统计和推荐信号 | `npm run typecheck`、`npm run build`、`mvn -q test` 通过；`SalaryParserTests` 7 个用例通过 |
| 2026-07-08 | Codex | 后端 | 抽出采集任务状态汇总领域组件：`CollectionTaskServiceImpl` 改为调用 `CollectionTaskStatusAggregator`，状态优先级和终态规则具备独立单元测试 | `mvn -q test` 通过；`CollectionTaskStatusAggregatorTests` 10 个用例通过，采集任务接口契约不变 |
| 2026-07-08 | Codex | 后端 | 抽出学习推荐评分领域组件：`LearningRecommendationServiceImpl` 改为调用 `LearningRecommendationScorer`，核心评分公式、排名目标等级和边界封顶具备独立单元测试 | `mvn -q test` 通过；`LearningRecommendationScorerTests` 4 个用例通过，学习推荐接口契约不变 |
| 2026-07-08 | Codex | 后端 | 抽出技能统计聚合领域组件：`SkillStatisticServiceImpl` 改为调用 `SkillStatisticAggregator`，岗位去重计数、提及数、薪资平均和排名规则具备独立单元测试 | `mvn -q test` 通过；`SkillStatisticAggregatorTests` 4 个用例通过，技能统计接口契约不变 |
| 2026-07-08 | Codex | 后端 | 抽出平台访问阻断检测组件：`AuthorizedBrowserCollectorSupport` 改为调用 `PlatformAccessBlockDetector`，登录、验证码、安全验证、人机验证、访问受限和风控内容具备独立单元测试 | `mvn -q test` 通过；`PlatformAccessBlockDetectorTests` 6 个用例通过，采集接口契约不变 |
| 2026-07-08 | Codex | 后端 | 抽出 LLM 技能提取 JSON 内容解析组件：`OpenAiCompatibleLlmClient` 改为调用 `LlmJsonContentExtractor`，可从纯 JSON、Markdown 代码块和夹杂说明文字中提取带 `skills` 数组的结构化结果 | 升级权限下 `mvn -q test` 通过；`LlmJsonContentExtractorTests` 7 个用例通过，技能提取接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 补齐采集结果落库脏数据隔离：单条岗位必填字段缺失时跳过该条并继续保存同批有效岗位，重复快照不重复排队技能提取，非校验异常仍向上失败 | 升级权限下 `mvn -q test` 通过；`CollectedJobPersistenceServiceImplTests` 4 个用例通过，采集接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 抽出采集运行计数字段兜底组件：`CollectionTaskServiceImpl` 写入明细和汇总任务计数时会将 `null` 或负数计数归零，避免异常采集器结果污染 `pageCount`、`fetchedCount`、`totalFetched` | 升级权限下 `mvn -q test` 通过；`CollectionRunMetricSanitizerTests` 3 个用例通过，采集接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 抽出 LLM 技能提取结果清洗组件：`SkillExtractionServiceImpl` 改为调用 `SkillExtractionResultSanitizer`，技能项落库前统一处理空值、去重、长度、证据文本和置信度边界 | 升级权限下 `mvn -q test` 通过；`SkillExtractionResultSanitizerTests` 4 个用例通过，技能提取接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 抽出 LLM 技能提取响应解析组件：`OpenAiCompatibleLlmClient` 改为调用 `LlmSkillExtractionResponseParser`，支持 `category` 大小写不敏感解析，单项无效分类或置信度不再导致整次响应失败 | 升级权限下 `mvn -q test` 通过；后端 68 个测试通过，技能提取接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 补齐失败技能提取任务重新排队：同快照非 `SUCCESS` 任务重新入队时重置为 `PENDING`，清空错误和运行时间；已成功任务保持复用不重复覆盖 | 升级权限下 `mvn -q test` 通过；后端 70 个测试通过，技能提取接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 补齐技能提取调度候选过滤：按当前模型和提示词版本查询未成功快照，避免已成功的最近快照占满调度批次并阻塞更早待提取快照 | 升级权限下 `mvn -q test` 通过；后端 72 个测试通过，技能提取接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 补齐 OpenAI 兼容 LLM 客户端本地测试：覆盖 HTTP 失败后重试一次并成功解析，以及连续失败只尝试两次并抛出业务异常 | 升级权限下 `mvn -q test` 通过；后端 74 个测试通过，技能提取接口和库表契约不变 |
| 2026-07-08 | Codex | 后端 | 补齐采集任务响应契约兜底：列表和详情响应中的任务/明细计数字段对历史 `null` 或负数归零，`manualActionHint` 对 `null` 返回空字符串 | 升级权限下 `mvn -q test` 通过；后端 78 个测试通过，采集任务接口路径、字段和库表契约不变 |
| 2026-07-09 | Codex | 后端 | 补齐采集任务必填字符串响应兜底：`taskNo`、`platformName`、`directionName`、`keyword` 对历史 `null` 返回空字符串，避免 OpenAPI 必填字符串字段被脏数据破坏 | 升级权限下 `mvn -q test` 通过；后端 78 个测试通过，采集任务接口路径、字段和库表契约不变 |
| 2026-07-09 | Claude | 前端 | 修正技能趋势页筛选/技能变化不清旧错误、候选请求失败阻断手动趋势查询，以及岗位详情页复用列表空态文案三处缺陷 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-09 | Codex | 后端 | 补齐技能统计响应清洗：技能排行、技能趋势和看板跳过关键字段缺失或分类非法的统计行，计数归为非负、置信度限制在 0-1，避免历史脏数据导致接口异常 | 升级权限下 `mvn -q test` 通过；后端 85 个测试通过，技能和看板接口路径、字段和库表契约不变 |
| 2026-07-09 | Codex | 后端 | 补齐岗位查询响应兜底：岗位列表/详情必填字符串字段对历史 `null` 返回空字符串，详情跳过无效快照和非法技能分类，技能置信度限制在 0-1 | 升级权限下 `mvn -q test` 通过；后端 87 个测试通过，岗位接口路径、字段和库表契约不变 |
| 2026-07-09 | Codex | 后端 | 补齐学习和个人技能响应清洗：个人技能、学习推荐和学习路线跳过缺少关键字段或非法枚举/周次的历史脏数据行，推荐分数限制在 0-100，等级限制在 0-5，缺失说明文本返回空字符串 | 升级权限下 `mvn -q test` 通过；后端 95 个测试通过，个人技能和学习接口路径、字段、枚举和库表契约不变 |
| 2026-07-09 | Codex | 后端 | 补齐基础字典和搜索条件响应清洗：平台、岗位方向和搜索条件查询跳过缺少关键字段或非法 `cityScope` 的历史脏数据行，文本缺失返回空字符串，布尔值缺失返回 `false`，排序缺失返回 `0` | 升级权限下 `mvn -q test` 通过；后端 101 个测试通过，平台、方向和搜索条件接口路径、字段、枚举和库表契约不变 |
| 2026-07-09 | Codex | 后端 | 补齐采集任务枚举和字典映射脏数据兜底：采集任务列表/详情/汇总和看板最新任务状态遇到非法状态时按 `FAILED` 返回，非法触发类型按 `MANUAL` 返回，平台/方向/搜索条件 ID 映射跳过缺失 ID 行 | 升级权限下 `mvn -q test` 通过；后端 112 个测试通过，采集任务、看板、平台、方向和搜索条件接口路径、字段、枚举和库表契约不变 |
| 2026-07-09 | Claude | 前端 | 修复技能趋势折线图缺失日期填 0 的数据正确性问题：缺失统计日改填 `null` 由 ECharts 在缺口处断线，剔除 `points` 为空的 series 避免全 0 假线，x 轴日期标签补倾斜兜底 | `npm run typecheck`、`npm run build` 通过（echarts chunk 因新增 dataZoom 从约 332KB 增至约 365KB） |
| 2026-07-09 | Claude | 前端 | 补齐计数字段千分位格式化：新增 `formatCount`，技能排行、技能趋势明细、看板方向/平台对比和 Top 技能的岗位数/技能数/提及次数按千分位展示并放宽列宽，避免真实大整数在窄列换行撑高行 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-09 | Claude | 前端 | 优化看板方向/平台柱状图多类目长名称展示：抽出统一图表构造器，轴标签倾斜 45° 并按宽度截断、tooltip 保留全名，类目超过阈值时启用横向 dataZoom 滚动，图表高度上调；`EChartPanel` 支持 `height` 属性 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-09 | Claude | 前端 | 学习优先级宽表将“排名”列设为左固定锚定列，横向滚动查看右侧市场证据/解释时保留行序上下文，列顺序不变，窄屏沿用固定列降级 CSS | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-09 | Claude | 前端 | 计数千分位收尾：看板指标卡和采集任务列表/明细的抓取数、保存数、页数、技能总数等剩余裸计数统一走 `formatCount`，消除同页格式不一致 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-09 | Claude | 前端 | 搜索条件“编辑”入口补齐方向字典守卫，与“新建”入口一致：字典未就绪时先重试、失败则不打开弹窗，避免编辑弹窗方向下拉为空 | `npm run typecheck`、`npm run build` 通过 |
| 2026-07-09 | Claude | 后端 | 修复看板与技能统计脏数据兜底链路遗留的失败用例：`DashboardServiceImplTests#platformComparisonSkipsSnapshotsAndRunsMissingRequiredIds` 的 `listTaskRunsByIds` mock 参数按 `validSnapshots` 过滤后（丢弃缺 `jobId` 的快照）的 runIds 从 `{101,102,103}` 修正为 `{101,103}`，使桩与真实调用一致 | `mvn test` 通过，Surefire 117 个测试、0 失败、0 错误、0 跳过 |
| 2026-07-09 | Codex | 前后端 | 补齐 LLM API Key 前端外化配置：`PUT /api/settings` 支持 `llmApiKey` 和 `clearLlmApiKey`，后端写入 `app_setting` 并立即更新 `LlmRuntimeProperties`；系统设置页支持设置/清空 API Key 且查询不回显密钥，同时补齐 `ElDivider`、`ElInputNumber` 按需注册 | `SettingsServiceImplTests` 通过；`npm run typecheck`、`npm run build`、升级权限下 `mvn -q test` 通过，Surefire 120 个测试、0 失败、0 错误、0 跳过 |
| 2026-07-09 | Codex | 前端 | 同步用户改动后修正系统设置页 `llmProtocol` 生成类型缺失、补齐 Element Plus Loading 指令和新增组件样式，并把 API 错误归一化行为写入前端规格 | `npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-09 | Codex | 后端/契约 | 新增 `llmProtocol` 运行时配置和接口字段，后端支持 `OPENAI_COMPATIBLE` 与 `OLLAMA` 两种 LLM 调用协议；按用户要求未修改前端实现，仅在 `docs/FRONTEND_SPEC.md` 和跨端请求中写明前端设置页重构要求 | `SettingsServiceImplTests`、`OpenAiCompatibleLlmClientTests` 通过；升级权限下 `mvn -q test` 通过，Surefire 122 个测试、0 失败、0 错误、0 跳过；未运行前端构建，避免重新生成前端文件 |
| 2026-07-09 | Codex | 后端/契约 | 补齐配置闭环：LLM 协议扩展到 OpenAI 兼容、Ollama、Anthropic、Gemini；新增设置选项接口、LLM 配置测试接口、采集就绪诊断接口和一键全范围采集接口；`boss-zhipin-scraper` 仅作为 BOSS 专用外部适配器参考方案写入后端规格，不直接拷贝第三方代码 | `mvn -q test` 通过，Surefire 125 个测试、0 失败、0 错误、0 跳过 |
| 2026-07-09 | Codex | 前端 | 修复当前工作树代码漂移：系统设置页从旧版裸字段表单恢复为面向用户的配置中心，重新提交 `llmProtocol` 并展示 AI 服务厂商选择、协议说明、平台支持范围、浏览器用户数据目录和保存后启动采集步骤 | `npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-09 | Codex | 前端 | 接入配置闭环前端实现：系统设置页使用后端 `settings/options` 渲染 LLM 厂商/协议选项和平台支持范围，提供 `settings/llm/test` 测试按钮；采集任务页展示 `collection/tasks/readiness` 就绪诊断并把主按钮改为 `collection/tasks/quick-start` 一键全范围采集 | `npm run typecheck`、`npm run build` 通过；升级权限下 `mvn -q -Dtest=OpenApiContractTests test` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 前端 | 对齐看板采集主入口：`/dashboard` 顶部按钮改为“一键采集”，调用 `POST /api/collection/tasks/quick-start` 覆盖全部启用平台、方向和搜索条件，创建成功后继续跳转采集任务详情；`docs/FRONTEND_SPEC.md` 已同步旧“手动采集”描述 | `npm run typecheck`、`npm run build` 通过；`/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200，仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 前端 | 同步 BOSS 外部采集 worker 契约：重新生成 `web/src/api/generated`，`/settings/system` 接入 worker 启用开关、命令、超时、命令示例和 stdout 输出契约，并按后端确认把完整 readiness 诊断保留在 `/collection/tasks` | `npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 后端 | 完成 BOSS 外部采集 worker 后端适配器：BOSS 平台可通过配置执行本地 worker，传入 `BOSS_COLLECTOR_*` 环境变量，解析 stdout JSON 并转换为统一 `CollectedJobItem`；同时补齐空关键词上下文的内容哈希兜底测试 | `mvn -q "-Dtest=BossExternalWorkerAdapterTests,SettingsServiceImplTests,CollectionTaskServiceImplTests,OpenApiContractTests" test` 通过；升级权限下 `mvn -q test` 通过，Surefire 131 个测试、0 失败、0 错误、0 跳过；test profile 18083 端口 HTTP 烟测确认 `/api/settings`、`/api/settings/options`、`/api/collection/tasks/readiness` 均包含 BOSS worker 新字段，烟测进程已停止 |
| 2026-07-10 | Codex | 前端 | 补齐采集任务页 BOSS worker readiness 展示：`/collection/tasks` 的采集环境事实列表新增 BOSS worker 是否启用和 worker 命令是否已配置，并同步 `/collection/tasks` 前端规格接口清单和顶部就绪诊断要求 | `npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 后端/工具 | 新增 BOSS worker 本地包装脚本：`tools/boss-worker/boss_worker.py` 可读取后端 `BOSS_COLLECTOR_*` 环境变量，执行 `boss-zhipin-scraper` 命令模板或读取 JSON 文件，并输出后端 stdout JSON 合约；`GET /api/settings/options` 的命令示例已改为该包装脚本用法 | `python tools\boss-worker\boss_worker.py --self-test` 通过；`python -m py_compile tools\boss-worker\boss_worker.py` 通过；`mvn -q "-Dtest=SettingsServiceImplTests,BossExternalWorkerAdapterTests,OpenApiContractTests" test` 通过；升级权限下 `mvn -q test` 通过，Surefire 131 个测试、0 失败、0 错误、0 跳过；test profile 18084 端口 HTTP 烟测确认 `/api/settings/options` 返回新 wrapper 示例，烟测进程已停止 |
| 2026-07-10 | Codex | 后端/测试 | 补齐 BOSS 外部 worker 进程级回归测试：`BossExternalWorkerAdapterTests` 新增真实子进程 worker stub，用当前 JVM 执行命令，验证 `BOSS_COLLECTOR_*` 环境变量传递、stdout JSON 解析和 `CollectedJobItem` 转换链路 | `mvn -q "-Dtest=BossExternalWorkerAdapterTests" test` 通过；`mvn -q "-Dtest=BossExternalWorkerAdapterTests,SettingsServiceImplTests,OpenApiContractTests" test` 通过；升级权限下 `mvn -q test` 通过，Surefire 132 个测试、0 失败、0 错误、0 跳过 |
| 2026-07-10 | Codex | 前端 | 对齐字典失败和必选方向交互：全局字典 Store 新增 `ensureDictionariesLoaded()`，看板、岗位、技能排行、技能趋势、学习推荐、学习路线和搜索条件页在字典重试失败时停止业务请求；技能排行、技能趋势、学习推荐、学习路线和搜索条件新建/保存不再静默使用首个方向 | `docs/FRONTEND_SPEC.md` 和 `docs/AGENT_INTERACTION_LOG.md` 已同步；`npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 前端 | 补齐系统设置页保存前契约校验：浏览器用户数据目录按 OpenAPI 限制 500 字，采集目标上限、页面超时和 BOSS worker 超时要求安全整数且在范围内，LLM 协议保存前校验为支持枚举 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 后端/契约 | 补齐 BOSS worker readiness 静态诊断：`GET /api/collection/tasks/readiness` 新增 `bossExternalCollectorCommandAvailable` 和 `bossExternalCollectorCommandCheckMessage`，启用 BOSS worker 后会检查命令入口和本地脚本路径是否明显不可用，并把结果写入阻塞原因/警告/下一步建议 | `mvn -q "-Dtest=CollectionTaskServiceImplTests,OpenApiContractTests" test` 通过；升级权限下 `mvn -q test` 通过，Surefire 135 个测试、0 失败、0 错误、0 跳过；test profile 18088 端口 HTTP 烟测确认 readiness 响应包含新增字段，烟测进程已停止 |
| 2026-07-10 | Codex | 前端 | 修复采集任务多任务操作 loading 覆盖问题：继续、取消确认和取消请求状态从单个 ID 改为按任务 ID 集合跟踪，避免快速操作不同任务时前一任务提前解除 loading 或重复触发 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 后端 | 补齐系统设置后端有效配置校验：`SettingsServiceImpl.update()` 会先校验真实采集、BOSS worker 和 LLM 核心配置的跨字段依赖，校验失败不修改运行时 Bean 也不写入 `app_setting` | `mvn -q "-Dtest=SettingsServiceImplTests" test`、`mvn -q "-Dtest=SettingsServiceImplTests,OpenAiCompatibleLlmClientTests,OpenApiContractTests" test` 和升级权限下 `mvn -q test` 通过，Surefire 138 个测试、0 失败、0 错误、0 跳过；test profile 18091 端口 HTTP 烟测确认 `PUT /api/settings` 无浏览器目录启用真实采集返回 `VALIDATION_FAILED`，烟测进程已停止 |
| 2026-07-10 | Codex | 前端 | 同步用户和后端新增改动：重新生成 `CollectionReadiness` 类型并在采集任务页展示 BOSS worker 命令静态检查结果；搜索条件编辑时若原方向已停用或不在启用方向字典中，提示重新选择启用方向并阻止继续保存旧方向 | `docs/FRONTEND_SPEC.md` 和 `docs/AGENT_INTERACTION_LOG.md` 已同步；`npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 前端 | 修复岗位详情错误态代码漂移：`/jobs/:id` 加载失败时只保留统一 API 错误提示，不再叠加“岗位详情加载失败”空状态块；无错误且无详情时仍展示“暂无岗位详情” | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/jobs/abc`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 前端 | 补齐系统设置页并发和生命周期保护：刷新、保存、AI 测试动作互斥并使用独立请求序号忽略旧响应，忙碌期间禁用表单编辑、重置和采集就绪跳转，保存时清空旧测试结果，页面卸载后不再回写状态 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；临时 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/jobs/abc`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 均返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 前端 | 修复采集任务 readiness 旧结果误用：刷新检查时立即清空上次诊断，失败时展示明确错误状态，尚无最新成功结果或 `canStartTask=false` 时禁用一键采集，避免检查失败后继续使用旧结果创建任务 | `docs/FRONTEND_SPEC.md` 已同步；`npm run typecheck`、`npm run build` 通过；后台 Vite 服务验证 `/`、`/dashboard`、`/skills/ranking`、`/skills/trends`、`/jobs`、`/jobs/abc`、`/collection/tasks`、`/profile/skills`、`/settings/search-conditions`、`/settings/system`、`/learning/recommendations`、`/learning/plan` 和 `/missing-route` 均返回 200；构建仅有已知 `@vueuse/core` 纯注释警告 |
| 2026-07-10 | Codex | 后端/契约 | 完成逐平台采集就绪与配置链路加固：新增结构化平台模式选项、逐平台 readiness、严格 quick-start 写入前校验、LLM URL 校验和云端 Key 清空保护；补齐停用方向搜索条件语义文档与测试，并向前端模型发出新契约接入请求 | `mvn -q "-Dtest=CollectionTaskServiceImplTests,SettingsServiceImplTests,SearchConditionServiceImplTests,OpenApiContractTests" test` 和 `mvn -q test` 通过，Surefire 144 个测试、0 失败、0 错误、0 跳过；test profile 18092 HTTP 烟测确认 6 个结构化平台选项和逐平台 readiness，一键未就绪返回 `VALIDATION_FAILED` 且任务总数保持 0，非法 LLM URL 与云端 Key 清空均被拒绝且 Key 仍保留；烟测进程已停止；未修改前端代码 |
| 2026-07-10 | Codex | 前后端 | 完成平台级采集能力闭环：后端提供 `CollectionMode`、结构化平台选项、`canCreateTask/platformReadiness` 和 quick-start 强校验；前端系统设置、采集任务和看板完成接入，三个旧跨端请求同步为 `DONE` | `npm run typecheck`、`npm run build` 通过；提权运行 `mvn -q "-Dtest=CollectionTaskServiceImplTests,SettingsServiceImplTests,SearchConditionServiceImplTests,OpenApiContractTests" test` 通过；后台 Vite 服务验证 13 个关键路由均返回 200；仅有已知 Rollup 注释警告和 Mockito/JDK 动态代理未来兼容警告 |
| 2026-07-10 | Codex + 后端模型 | 前后端 | 收窄 readiness 为静态配置预检语义：前端把“真实采集/已就绪”文案调整为“授权浏览器采集/配置预检”，后端把启用平台采集器注册纳入 `platformReadiness` 和 quick-start 门槛，并同步 OpenAPI、API 与后端实现规格 | `npm run typecheck`、`npm run build` 通过；Vite 服务验证 13 个关键路由及采集任务源码模块返回 200；后端 `CollectionTaskServiceImplTests` 15 个、`OpenApiContractTests` 2 个通过，0 失败；仅有已知 Rollup 注释和 Mockito/JDK 未来兼容警告 |
| 2026-07-10 | Codex + 后端模型 | 前端/联调 | 解耦浏览器 API 基地址与 Vite 代理目标：新增 `VITE_API_PROXY_TARGET` 和 `.env.example`，本地保持同源 `/api` 以避免 CORS；补齐 Node `ES2022` 类型配置并把 `vite.config.ts` 纳入 `npm run typecheck`，构建复用完整检查 | `npm run typecheck`、`npm run build` 通过；最新 H2 后端运行于 1235，独立 Vite 运行于 5174，代理返回 6 个平台和完整 readiness；未就绪 quick-start 返回 `VALIDATION_FAILED` 且任务总数保持 0；13 个关键路由返回 200，仅有已知 Rollup 注释警告 |
| 2026-07-10 | 后端模型 | 后端/采集 | 完成授权浏览器多页采集和部分结果保留：6 平台分页选择器、受控滚动、跨页有序去重、目标/停滞/轮次限制、后续阻断 `PARTIAL_SUCCESS` 落库，以及 Chrome/Edge/Playwright Chromium 启动回退 | 定向测试通过；`mvn -q test` 通过，Surefire 154 个测试、0 失败、0 错误、0 跳过；test profile 18093 HTTP 烟测确认 8 个 LLM 厂商预设、4 种协议、6 个平台选项、6 项 readiness 且设置响应不暴露 API Key；服务已停止、端口已释放；真实招聘平台登录环境和选择器仍待逐平台校准 |
| 2026-07-10 | 后端模型 | 后端/契约 | 完成普通用户采集配置简化的后端支撑：设置选项自动发现 Chrome/Edge/Chromium profile，BOSS 普通推荐模式改为授权浏览器，非法目录在保存前拒绝且不产生部分更新；向前端模型发出下拉选择与高级设置分层接入请求 | 定向测试和 `mvn -q test` 通过，Surefire 159 个测试、0 失败、0 错误、0 跳过；最新 JAR test profile 18094 HTTP 烟测检测到本机 Google Chrome、Microsoft Edge 两项，推荐 Chrome，BOSS 返回 `AUTHORIZED_BROWSER`，不存在目录返回 `VALIDATION_FAILED` 且运行时配置不变；烟测服务已停止、端口已释放 |
| 2026-07-10 | Codex + 后端模型 | 前端/设置 | 简化普通用户的 LLM 与采集配置：系统设置页默认只展示必要字段，其余连接参数、平台能力、数量、超时和 BOSS worker 按需折叠；新增“保存并测试 AI”串行流程，并在切换云厂商时要求重新填写 Key | `npm run typecheck`、`npm run build` 通过；5174 页面与源码模块返回 200；H2 联调按顺序保存 Ollama 成功，随后测试返回 `code=SUCCESS/data.success=false/provider=ollama`，确认业务失败展示链路；仅有已知 Rollup 注释警告 |
| 2026-07-10 | Codex + 后端模型 | 前端/设置联调 | 完成浏览器自动发现接入：普通区使用自动检测下拉，空配置选择推荐项，已有/自定义路径优先保留，检测失败开放高级手动目录；补齐 Windows 路径归一化和窄屏表单布局 | `npm run typecheck`、`npm run build` 通过；最新 H2 后端与 5174 代理返回 8 个 LLM 厂商、2 个浏览器目录、6 个平台，首次选中推荐 Chrome，保存 Edge 后页面仍优先回显 Edge；真实采集与 Ollama 配置保存成功，AI 测试返回 `code=SUCCESS/data.success=false/provider=ollama` 且设置查询不暴露 API Key；Edge 桌面/手机视口截图确认页面渲染，构建仅有已知 Rollup 注释警告 |
