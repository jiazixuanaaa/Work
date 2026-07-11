# 技术产品说明书

## 1. 技术目标

系统以招聘岗位数据为输入，以个人学习决策为输出。技术实现必须保证以下目标：

- 多平台可扩展：新增招聘平台时只新增采集适配器，不改核心业务流程。
- 数据可追溯：前端展示的技能、分数和建议都能追溯到岗位、快照、统计或计算规则。
- 契约稳定：`docs/openapi.yaml` 是前后端唯一接口事实源。
- 表结构稳定：`docs/DATABASE_SCHEMA.md` 是数据库唯一事实源。
- 学习推荐可解释：排序由规则计算，AI 不直接决定排序。

## 2. 技术栈

### 2.1 后端

- Java 21
- Spring Boot
- Maven
- MyBatis-Plus
- MySQL 8+
- Flyway
- Playwright Java
- OpenAI 兼容 Chat Completions API

### 2.2 前端

- Vue 3
- TypeScript
- Vite
- Vue Router
- Pinia
- Element Plus
- ECharts
- OpenAPI TypeScript 代码生成

## 3. 后端模块

包路径统一在 `com.example.boss` 下。

| 包 | 职责 |
| --- | --- |
| `controller` | HTTP 接口入口 |
| `service` | 业务服务接口 |
| `service.impl` | 业务服务实现 |
| `repository` | 数据访问门面，封装 Mapper 组合查询 |
| `mapper` | MyBatis-Plus Mapper |
| `entity` | 数据库实体 |
| `dto` | 请求和响应对象 |
| `domain` | 领域对象和内部计算模型 |
| `collector` | 招聘平台采集接口和实现 |
| `client` | AI 客户端和外部服务客户端 |
| `config` | 配置类和配置属性 |
| `scheduler` | 定时任务 |
| `handler` | 全局异常处理 |

## 4. 核心数据流

```text
搜索条件配置
  -> 创建采集任务
  -> 平台采集适配器执行
  -> 岗位主表去重
  -> 岗位快照保存
  -> AI 技能提取
  -> 技能统计聚合
  -> 个人技能差距计算
  -> 学习推荐生成
  -> 3 个月学习路线生成
```

## 5. 多平台采集设计

### 5.1 采集接口

每个平台实现统一采集接口：

```java
public interface JobPlatformCollector {
    String platformCode();

    CollectionResult collect(CollectionContext context);
}
```

`platformCode()` 必须返回 `job_platform.code`。`collect()` 只负责该平台的一次搜索条件采集，不负责跨平台调度。

### 5.2 采集上下文

`CollectionContext` 必须包含：

- `taskId`
- `taskRunId`
- `platformCode`
- `directionCode`
- `keyword`
- `cityScope`
- `cityName`
- `experience`
- `salaryRange`
- `targetLimit`

### 5.3 采集结果

`CollectionResult` 必须包含：

- `status`
- `fetchedCount`
- `items`
- `failureType`
- `failureMessage`
- `manualActionHint`

### 5.4 采集边界

采集器允许：

- 打开公开页面。
- 使用用户已经授权的登录态。
- 在遇到登录或验证码时停止并返回 `WAITING_MANUAL`。
- 已采到部分岗位后再遇到登录、验证码或访问限制时返回 `PARTIAL_SUCCESS`，保留并入库已采数据。
- 对页面结构变化返回 `FAILED` 并记录原因。

真实页面采集默认关闭。只有设置 `COLLECTOR_REAL_ENABLED=true` 且提供 `COLLECTOR_USER_DATA_DIR` 指向本机已授权浏览器 profile 时，采集器才会通过 Playwright 打开平台页面。该目录只复用浏览器登录态，系统不得读取或保存平台账号密码。

`GET /api/settings/options` 会自动检测采集服务所在机器上常见的 Chrome、Edge 和 Chromium 用户数据目录，只返回存在且可读的选项，供前端普通模式直接选择；没有检测结果时才允许用户进入高级设置手工填写。保存并启用真实采集时，后端再次校验路径存在、可读且确实为目录。系统会根据 profile 路径优先启动对应浏览器，失败后依次尝试其它系统浏览器和 Playwright Chromium，并保留各通道启动诊断。该回退只提高本机浏览器启动成功率，不能替代用户完成平台登录、验证码处理或真实环境选择器校准。

授权浏览器适配器按平台分页控件或受控无限滚动持续读取，直到达到唯一岗位目标、没有下一页、连续无新增或达到安全轮次上限。岗位跨页去重优先使用平台岗位 ID，其次使用详情 URL 和内容哈希。页面推进采用固定等待，禁止无间隔循环请求。通用适配器不批量打开每个岗位详情页，避免将一次搜索扩张为数百次额外访问；完整描述由已校准的专用 worker 或后续限速详情适配器提供。

采集器禁止：

- 绕过验证码。
- 绕过登录限制。
- 高频请求触发平台风控。
- 保存账号密码到数据库。

## 6. 任务状态机

### 6.1 总任务状态

| 状态 | 进入条件 |
| --- | --- |
| PENDING | 任务创建完成 |
| RUNNING | 任一明细开始执行 |
| WAITING_MANUAL | 无明细执行中，且至少一个明细等待人工处理 |
| SUCCESS | 所有明细成功 |
| PARTIAL_SUCCESS | 至少一个明细成功，或任一明细已保存部分岗位后遇到阻断 |
| FAILED | 所有明细失败 |
| CANCELED | 用户主动取消 |

### 6.2 明细任务状态

| 状态 | 进入条件 |
| --- | --- |
| PENDING | 明细创建完成 |
| RUNNING | 当前平台采集中 |
| WAITING_MANUAL | 登录、验证码、访问限制需要人工处理 |
| SUCCESS | 当前平台当前条件采集完成 |
| PARTIAL_SUCCESS | 已保存部分岗位，但后续页面遇到登录、验证码或访问限制 |
| FAILED | 当前平台当前条件采集失败 |
| CANCELED | 总任务取消 |

## 7. AI 技能提取设计

### 7.1 输入

AI 输入为岗位快照中的：

- 岗位标题
- 公司名称
- 城市
- 薪资文本
- 原始岗位描述
- 岗位方向名称

### 7.2 输出 JSON

AI 必须返回 JSON：

```json
{
  "skills": [
    {
      "name": "Spring Boot",
      "category": "backend",
      "confidence": 0.95,
      "evidence": "熟悉 Spring Boot、Spring Cloud 微服务开发"
    }
  ],
  "summary": "该岗位重点要求 Java 后端、微服务和数据库能力"
}
```

### 7.3 技能分类

| 分类 | 含义 |
| --- | --- |
| backend | 后端开发 |
| database | 数据库 |
| middleware | 中间件 |
| cloud_native | 云原生 |
| ai | AI/大模型 |
| data | 数据开发 |
| frontend | 前端 |
| architecture | 架构能力 |
| foundation | 基础能力 |
| soft_skill | 软技能 |

### 7.4 失败处理

- AI 超时：`skill_extraction_task.status = FAILED`，错误信息写入 `error_message`。
- JSON 无法解析：任务失败，不写入 `job_skill`。
- 单个岗位失败不影响其他岗位。
- 同一个 `input_hash` 已成功提取时不重复调用 AI。

## 8. 技能统计规则

统计任务每天运行一次，也允许手动触发。统计数据写入 `daily_skill_stat`。

### 8.1 统计口径

- `job_count`：提到该技能的去重岗位数。
- `mention_count`：该技能在岗位技能结果中的出现次数。
- `avg_confidence`：AI 置信度平均值。
- `rank_no`：同一日期、方向、平台下按 `job_count` 倒序排名。
- `salary_min` / `salary_max`：从平台薪资文本解析出的人民币月薪金额；`25-35K`、`1.5-2万/月`、`15千-20千/月` 按月薪解析，`30-60万/年` 按 12 个月折算为月薪。
- `avg_salary_min`：涉及岗位 `salary_min` 的平均值。
- `avg_salary_max`：涉及岗位 `salary_max` 的平均值。

### 8.2 日期范围

默认使用近 30 天。前端可传入 `startDate` 和 `endDate` 查询自定义范围。

## 9. 学习推荐评分模型

### 9.1 总分

```text
priorityScore = marketHeatScore * 0.35
              + trendGrowthScore * 0.20
              + personalGapScore * 0.25
              + salarySignalScore * 0.10
              + foundationWeightScore * 0.10
```

所有子分均为 0-100，最终分四舍五入保留 2 位小数。

### 9.2 市场热度分

```text
marketHeatScore = currentSkillJobCount / maxSkillJobCountInDirection * 100
```

当方向内最大岗位数为 0 时，得分为 0。

### 9.3 趋势增长分

比较近 7 天和前 7 天岗位数：

```text
growthRate = (recent7JobCount - previous7JobCount) / max(previous7JobCount, 1)
trendGrowthScore = min(max(growthRate * 100, 0), 100)
```

### 9.4 个人差距分

目标等级按技能市场重要性确定：

| 市场排名 | 目标等级 |
| --- | --- |
| 1-10 | 4 |
| 11-30 | 3 |
| 31+ | 2 |

```text
personalGapScore = max(targetLevel - currentLevel, 0) / 5 * 100
```

未维护个人技能时，`currentLevel = 0`。

个人技能画像与标准技能目录按 `normalized_name + category` 自动关联。命中启用的 `skill_catalog` 时，`personal_skill_profile.skill_id` 写入标准技能 ID；未命中时保持 `null`，学习推荐仍按 `normalized_name` 计算个人差距。

### 9.5 薪资信号分

```text
salarySignalScore = currentSkillAvgSalaryMax / maxAvgSalaryMaxInDirection * 100
```

当薪资无法解析时，该技能薪资信号分为 0。

### 9.6 基础能力权重分

技能分类为 `foundation` 时，固定基础能力分为 100；其他分类为 0。基础能力包括但不限于：

- Java基础
- JVM
- 并发编程
- 计算机网络
- 数据库原理
- 操作系统基础
- 数据结构与算法

## 10. 学习路线生成规则

学习路线固定生成 12 周，每周一条或多条学习项。生成规则：

1. 选择优先级排名前 12 的技能。
2. 基础能力技能优先排入前 4 周。
3. 同一分类技能连续安排不超过 3 周。
4. 每个学习项包含：周次、技能、当前等级、目标等级、学习目标、实践任务、验收方式。
5. AI 只生成学习目标、实践任务和解释文案，不改变技能排序。

## 11. 配置项

后端配置通过环境变量或 Spring 配置读取：

| 配置 | 含义 |
| --- | --- |
| `LLM_BASE_URL` | OpenAI 兼容接口地址 |
| `LLM_API_KEY` | AI 接口密钥 |
| `LLM_MODEL` | 模型名称 |
| `COLLECTOR_DAILY_CRON` | 每日采集 cron |
| `COLLECTOR_TARGET_LIMIT` | 每个方向每日目标岗位数，默认 300 |
| `COLLECTOR_HEADLESS` | 浏览器是否无头运行 |
| `COLLECTOR_REAL_ENABLED` | 是否启用真实平台页面采集，默认 false |
| `COLLECTOR_USER_DATA_DIR` | 已授权浏览器 profile 目录，启用真实采集时必填 |
| `COLLECTOR_PAGE_TIMEOUT_MS` | 平台页面加载超时时间，默认 30000 毫秒 |
| `SKILL_EXTRACTION_FIXED_DELAY_MS` | 技能提取调度间隔，默认 600000 毫秒 |
| `SKILL_EXTRACTION_INITIAL_DELAY_MS` | 技能提取启动延迟，默认 60000 毫秒 |
| `SKILL_EXTRACTION_BATCH_SIZE` | 每轮技能提取候选快照数，默认 50 |
| `SKILL_STATISTIC_DAILY_CRON` | 每日技能统计 cron，默认 22:00 |
| `APP_TIME_ZONE` | 应用时区，默认 Asia/Shanghai |

## 12. 统一响应和错误

所有接口返回：

```json
{
  "code": "SUCCESS",
  "message": "ok",
  "data": {}
}
```

分页接口 `data` 固定为：

```json
{
  "records": [],
  "pageNo": 1,
  "pageSize": 20,
  "total": 0
}
```

错误码：

| 错误码 | 含义 |
| --- | --- |
| VALIDATION_FAILED | 请求参数错误 |
| NOT_FOUND | 资源不存在 |
| DUPLICATE_RESOURCE | 资源重复 |
| COLLECTION_WAITING_MANUAL | 采集等待人工处理 |
| PLATFORM_ACCESS_LIMITED | 平台访问受限 |
| LLM_CALL_FAILED | AI 调用失败 |
| INTERNAL_ERROR | 未预期服务端错误 |
