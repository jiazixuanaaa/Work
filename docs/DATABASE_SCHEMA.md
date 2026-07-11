# 数据库设计说明

## 1. 设计原则

- 数据库使用 MySQL 8+。
- 表结构通过 Flyway 管理，首个迁移文件命名为 `V1__init_schema.sql`。
- 所有时间字段使用 `DATETIME`，应用层统一按 `Asia/Shanghai` 写入。
- 主键统一使用 `BIGINT AUTO_INCREMENT`。
- 金额使用 `DECIMAL(10,2)`，单位为人民币元/月。
- 布尔值使用 `TINYINT(1)`，`1` 表示 true，`0` 表示 false。
- 枚举字段在数据库中使用 `VARCHAR(32)`，枚举含义由本文档固定。

## 2. 枚举字典

### 2.1 task status

`PENDING`、`RUNNING`、`WAITING_MANUAL`、`SUCCESS`、`PARTIAL_SUCCESS`、`FAILED`、`CANCELED`

### 2.2 trigger type

`SCHEDULED`、`MANUAL`

### 2.3 failure type

`LOGIN_REQUIRED`、`CAPTCHA_REQUIRED`、`ACCESS_LIMITED`、`PAGE_STRUCTURE_CHANGED`、`NETWORK_ERROR`、`UNKNOWN`

### 2.4 city scope

`NATIONAL`、`CITY`

### 2.5 skill category

`backend`、`database`、`middleware`、`cloud_native`、`ai`、`data`、`frontend`、`architecture`、`foundation`、`soft_skill`

### 2.6 learning item status

`NOT_STARTED`、`IN_PROGRESS`、`DONE`、`SKIPPED`

## 3. 表关系

```text
job_direction 1 -- n search_condition
collection_task 1 -- n collection_task_run
collection_task_run n -- 1 job_platform
collection_task_run n -- 1 search_condition
job_platform 1 -- n job_posting
job_posting 1 -- n job_posting_snapshot
job_posting_snapshot 1 -- n job_skill
job_posting_snapshot 1 -- n skill_extraction_task
skill_catalog 1 -- n job_skill
job_direction 1 -- n daily_skill_stat
job_direction 1 -- n learning_recommendation
learning_recommendation 1 -- n learning_plan_item
```

## 4. Flyway V1 DDL

以下 SQL 是 V1 的表结构事实源。

```sql
CREATE TABLE job_platform (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  code VARCHAR(32) NOT NULL COMMENT 'Platform code: boss, zhaopin, job51, liepin, lagou, maimai',
  name VARCHAR(64) NOT NULL COMMENT 'Display name',
  base_url VARCHAR(255) NOT NULL COMMENT 'Platform home URL',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Whether collector is enabled',
  sort_order INT NOT NULL DEFAULT 0 COMMENT 'Display order',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_job_platform_code (code)
) COMMENT='Recruiting platform dictionary';

CREATE TABLE job_direction (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  code VARCHAR(64) NOT NULL COMMENT 'Direction code',
  name VARCHAR(64) NOT NULL COMMENT 'Direction display name',
  description VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'Direction description',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Whether direction is enabled',
  sort_order INT NOT NULL DEFAULT 0 COMMENT 'Display order',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_job_direction_code (code)
) COMMENT='Target job direction dictionary';

CREATE TABLE search_condition (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  direction_id BIGINT NOT NULL COMMENT 'Related job_direction.id',
  keyword VARCHAR(100) NOT NULL COMMENT 'Search keyword',
  city_scope VARCHAR(32) NOT NULL DEFAULT 'NATIONAL' COMMENT 'NATIONAL or CITY',
  city_name VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'City name when city_scope is CITY',
  experience VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'Experience filter text',
  salary_range VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'Salary filter text',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Whether condition is enabled',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  KEY idx_search_condition_direction (direction_id),
  UNIQUE KEY uk_search_condition_unique (direction_id, keyword, city_scope, city_name, experience, salary_range)
) COMMENT='Search condition for collection';

CREATE TABLE collection_task (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  task_no VARCHAR(64) NOT NULL COMMENT 'Business task number',
  trigger_type VARCHAR(32) NOT NULL COMMENT 'SCHEDULED or MANUAL',
  task_date DATE NOT NULL COMMENT 'Collection date',
  status VARCHAR(32) NOT NULL COMMENT 'Task status',
  started_at DATETIME NULL COMMENT 'Start time',
  finished_at DATETIME NULL COMMENT 'Finish time',
  total_fetched INT NOT NULL DEFAULT 0 COMMENT 'Fetched item count',
  total_saved INT NOT NULL DEFAULT 0 COMMENT 'Saved snapshot count',
  failure_message TEXT NULL COMMENT 'Aggregated failure message',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_collection_task_no (task_no),
  KEY idx_collection_task_date_status (task_date, status)
) COMMENT='Collection task header';

CREATE TABLE collection_task_run (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  task_id BIGINT NOT NULL COMMENT 'collection_task.id',
  platform_id BIGINT NOT NULL COMMENT 'job_platform.id',
  direction_id BIGINT NOT NULL COMMENT 'job_direction.id',
  search_condition_id BIGINT NOT NULL COMMENT 'search_condition.id',
  status VARCHAR(32) NOT NULL COMMENT 'Run status',
  page_count INT NOT NULL DEFAULT 0 COMMENT 'Visited page count',
  fetched_count INT NOT NULL DEFAULT 0 COMMENT 'Fetched item count',
  saved_count INT NOT NULL DEFAULT 0 COMMENT 'Saved snapshot count',
  failure_type VARCHAR(32) NOT NULL DEFAULT '' COMMENT 'Failure type',
  failure_message TEXT NULL COMMENT 'Failure message',
  manual_action_hint VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'Manual action instruction',
  started_at DATETIME NULL COMMENT 'Start time',
  finished_at DATETIME NULL COMMENT 'Finish time',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  KEY idx_collection_task_run_task (task_id),
  KEY idx_collection_task_run_status (status),
  KEY idx_collection_task_run_platform_direction (platform_id, direction_id)
) COMMENT='Collection task run for one platform and one condition';

CREATE TABLE job_posting (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  platform_id BIGINT NOT NULL COMMENT 'job_platform.id',
  platform_job_id VARCHAR(128) NOT NULL COMMENT 'Job id from platform',
  title VARCHAR(200) NOT NULL COMMENT 'Latest normalized title',
  company_name VARCHAR(200) NOT NULL COMMENT 'Company name',
  city VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'City',
  salary_text VARCHAR(100) NOT NULL DEFAULT '' COMMENT 'Original salary text',
  salary_min DECIMAL(10,2) NULL COMMENT 'Parsed min monthly salary',
  salary_max DECIMAL(10,2) NULL COMMENT 'Parsed max monthly salary',
  experience_requirement VARCHAR(100) NOT NULL DEFAULT '' COMMENT 'Experience requirement text',
  education_requirement VARCHAR(100) NOT NULL DEFAULT '' COMMENT 'Education requirement text',
  detail_url VARCHAR(1000) NOT NULL COMMENT 'Detail page URL',
  publish_time DATETIME NULL COMMENT 'Publish time when available',
  first_seen_at DATETIME NOT NULL COMMENT 'First collected time',
  last_seen_at DATETIME NOT NULL COMMENT 'Last collected time',
  content_hash VARCHAR(64) NOT NULL COMMENT 'Latest content hash',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_job_posting_platform_job (platform_id, platform_job_id),
  KEY idx_job_posting_city (city),
  KEY idx_job_posting_last_seen (last_seen_at),
  KEY idx_job_posting_title (title)
) COMMENT='Normalized job posting';

CREATE TABLE job_posting_snapshot (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  job_id BIGINT NOT NULL COMMENT 'job_posting.id',
  task_run_id BIGINT NOT NULL COMMENT 'collection_task_run.id',
  direction_id BIGINT NOT NULL COMMENT 'job_direction.id',
  snapshot_date DATE NOT NULL COMMENT 'Snapshot date',
  raw_title VARCHAR(200) NOT NULL COMMENT 'Raw title from platform',
  raw_description MEDIUMTEXT NOT NULL COMMENT 'Raw job description',
  raw_json MEDIUMTEXT NOT NULL COMMENT 'Raw structured source data JSON',
  content_hash VARCHAR(64) NOT NULL COMMENT 'Snapshot content hash',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  PRIMARY KEY (id),
  KEY idx_job_snapshot_job_date (job_id, snapshot_date),
  KEY idx_job_snapshot_direction_date (direction_id, snapshot_date),
  KEY idx_job_snapshot_task_run (task_run_id),
  UNIQUE KEY uk_job_snapshot_unique (job_id, snapshot_date, content_hash)
) COMMENT='Daily job posting snapshot';

CREATE TABLE skill_catalog (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  name VARCHAR(100) NOT NULL COMMENT 'Display skill name',
  normalized_name VARCHAR(100) NOT NULL COMMENT 'Lowercase normalized skill name',
  category VARCHAR(32) NOT NULL COMMENT 'Skill category',
  foundation_weight TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'Whether this is a foundation skill',
  description VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'Skill description',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Whether enabled',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_skill_catalog_normalized (normalized_name),
  KEY idx_skill_catalog_category (category)
) COMMENT='Standard skill catalog';

CREATE TABLE job_skill (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  snapshot_id BIGINT NOT NULL COMMENT 'job_posting_snapshot.id',
  skill_id BIGINT NULL COMMENT 'skill_catalog.id when normalized',
  skill_name VARCHAR(100) NOT NULL COMMENT 'Skill name returned by AI',
  normalized_name VARCHAR(100) NOT NULL COMMENT 'Normalized skill name',
  category VARCHAR(32) NOT NULL COMMENT 'Skill category',
  confidence DECIMAL(5,4) NOT NULL COMMENT 'AI confidence between 0 and 1',
  evidence VARCHAR(1000) NOT NULL DEFAULT '' COMMENT 'Evidence sentence from job description',
  source VARCHAR(32) NOT NULL DEFAULT 'AI' COMMENT 'Skill extraction source',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  PRIMARY KEY (id),
  KEY idx_job_skill_snapshot (snapshot_id),
  KEY idx_job_skill_skill (skill_id),
  KEY idx_job_skill_normalized (normalized_name),
  UNIQUE KEY uk_job_skill_snapshot_name (snapshot_id, normalized_name)
) COMMENT='Extracted skills from job snapshot';

CREATE TABLE skill_extraction_task (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  snapshot_id BIGINT NOT NULL COMMENT 'job_posting_snapshot.id',
  provider VARCHAR(64) NOT NULL COMMENT 'LLM provider name',
  model VARCHAR(100) NOT NULL COMMENT 'LLM model name',
  prompt_version VARCHAR(32) NOT NULL COMMENT 'Prompt version',
  input_hash VARCHAR(64) NOT NULL COMMENT 'Hash of extraction input',
  status VARCHAR(32) NOT NULL COMMENT 'PENDING, RUNNING, SUCCESS, FAILED',
  error_message TEXT NULL COMMENT 'Failure reason',
  started_at DATETIME NULL COMMENT 'Start time',
  finished_at DATETIME NULL COMMENT 'Finish time',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_skill_extract_snapshot_model_prompt (snapshot_id, model, prompt_version),
  KEY idx_skill_extract_status (status),
  KEY idx_skill_extract_input_hash (input_hash)
) COMMENT='AI skill extraction task';

CREATE TABLE daily_skill_stat (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  stat_date DATE NOT NULL COMMENT 'Statistic date',
  direction_id BIGINT NOT NULL COMMENT 'job_direction.id',
  platform_id BIGINT NOT NULL DEFAULT 0 COMMENT 'job_platform.id, 0 means all platforms',
  skill_name VARCHAR(100) NOT NULL COMMENT 'Display skill name',
  normalized_name VARCHAR(100) NOT NULL COMMENT 'Normalized skill name',
  category VARCHAR(32) NOT NULL COMMENT 'Skill category',
  job_count INT NOT NULL DEFAULT 0 COMMENT 'Unique job count',
  mention_count INT NOT NULL DEFAULT 0 COMMENT 'Mention count',
  avg_confidence DECIMAL(5,4) NOT NULL DEFAULT 0 COMMENT 'Average AI confidence',
  avg_salary_min DECIMAL(10,2) NULL COMMENT 'Average min salary',
  avg_salary_max DECIMAL(10,2) NULL COMMENT 'Average max salary',
  rank_no INT NOT NULL DEFAULT 0 COMMENT 'Rank in same date, direction and platform scope',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_daily_skill_stat_unique (stat_date, direction_id, platform_id, normalized_name),
  KEY idx_daily_skill_stat_direction_date (direction_id, stat_date),
  KEY idx_daily_skill_stat_skill_date (normalized_name, stat_date),
  KEY idx_daily_skill_stat_rank (stat_date, direction_id, platform_id, rank_no)
) COMMENT='Daily aggregated skill statistics';

CREATE TABLE personal_skill_profile (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  skill_id BIGINT NULL COMMENT 'skill_catalog.id when mapped',
  skill_name VARCHAR(100) NOT NULL COMMENT 'Display skill name',
  normalized_name VARCHAR(100) NOT NULL COMMENT 'Normalized skill name',
  category VARCHAR(32) NOT NULL COMMENT 'Skill category',
  current_level INT NOT NULL DEFAULT 0 COMMENT 'Current level from 0 to 5',
  target_level INT NOT NULL DEFAULT 0 COMMENT 'User expected target level from 0 to 5',
  priority_enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Whether used in recommendation',
  note VARCHAR(1000) NOT NULL DEFAULT '' COMMENT 'User note',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_personal_skill_normalized (normalized_name),
  KEY idx_personal_skill_category (category)
) COMMENT='Personal skill level profile';

CREATE TABLE learning_recommendation (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  direction_id BIGINT NOT NULL COMMENT 'job_direction.id',
  skill_id BIGINT NULL COMMENT 'skill_catalog.id when mapped',
  skill_name VARCHAR(100) NOT NULL COMMENT 'Display skill name',
  normalized_name VARCHAR(100) NOT NULL COMMENT 'Normalized skill name',
  category VARCHAR(32) NOT NULL COMMENT 'Skill category',
  stat_start_date DATE NOT NULL COMMENT 'Statistic start date',
  stat_end_date DATE NOT NULL COMMENT 'Statistic end date',
  priority_score DECIMAL(6,2) NOT NULL COMMENT 'Final recommendation score',
  market_heat_score DECIMAL(6,2) NOT NULL COMMENT 'Market heat score',
  trend_growth_score DECIMAL(6,2) NOT NULL COMMENT 'Trend growth score',
  personal_gap_score DECIMAL(6,2) NOT NULL COMMENT 'Personal gap score',
  salary_signal_score DECIMAL(6,2) NOT NULL COMMENT 'Salary signal score',
  foundation_weight_score DECIMAL(6,2) NOT NULL COMMENT 'Foundation weight score',
  current_level INT NOT NULL DEFAULT 0 COMMENT 'Personal current level',
  target_level INT NOT NULL DEFAULT 0 COMMENT 'Target level',
  evidence_summary TEXT NOT NULL COMMENT 'Market evidence summary',
  ai_explanation TEXT NOT NULL COMMENT 'AI generated explanation',
  generated_at DATETIME NOT NULL COMMENT 'Recommendation generated time',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_learning_reco_unique (direction_id, normalized_name, stat_start_date, stat_end_date),
  KEY idx_learning_reco_score (direction_id, priority_score),
  KEY idx_learning_reco_skill (normalized_name)
) COMMENT='Learning recommendation generated from market demand and personal gap';

CREATE TABLE learning_plan_item (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  recommendation_id BIGINT NULL COMMENT 'learning_recommendation.id',
  direction_id BIGINT NOT NULL COMMENT 'job_direction.id',
  week_no INT NOT NULL COMMENT 'Week number from 1 to 12',
  skill_name VARCHAR(100) NOT NULL COMMENT 'Display skill name',
  normalized_name VARCHAR(100) NOT NULL COMMENT 'Normalized skill name',
  current_level INT NOT NULL DEFAULT 0 COMMENT 'Personal current level',
  target_level INT NOT NULL DEFAULT 0 COMMENT 'Expected level after study',
  learning_goal TEXT NOT NULL COMMENT 'Learning goal',
  practice_task TEXT NOT NULL COMMENT 'Practice task',
  acceptance_criteria TEXT NOT NULL COMMENT 'How to verify completion',
  status VARCHAR(32) NOT NULL DEFAULT 'NOT_STARTED' COMMENT 'Learning item status',
  planned_start_date DATE NOT NULL COMMENT 'Planned start date',
  planned_end_date DATE NOT NULL COMMENT 'Planned end date',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  KEY idx_learning_plan_direction_week (direction_id, week_no),
  KEY idx_learning_plan_status (status),
  KEY idx_learning_plan_skill (normalized_name)
) COMMENT='12-week learning plan item';
```

## 5. 初始化数据

### 5.1 job_platform

| code | name | base_url | sort_order |
| --- | --- | --- | --- |
| boss | BOSS直聘 | `https://www.zhipin.com` | 10 |
| zhaopin | 智联招聘 | `https://www.zhaopin.com` | 20 |
| job51 | 51job | `https://www.51job.com` | 30 |
| liepin | 猎聘 | `https://www.liepin.com` | 40 |
| lagou | 拉勾 | `https://www.lagou.com` | 50 |
| maimai | 脉脉招聘 | `https://maimai.cn` | 60 |

### 5.2 job_direction

| code | name | sort_order |
| --- | --- | --- |
| java_backend | Java后端 | 10 |
| ai_application | AI应用/大模型 | 20 |
| architect | 架构师 | 30 |
| devops_cloud | DevOps/云原生 | 40 |
| data_engineer | 数据开发 | 50 |

### 5.3 search_condition

| direction | keyword | city_scope |
| --- | --- | --- |
| java_backend | Java后端 | NATIONAL |
| java_backend | Spring Boot | NATIONAL |
| java_backend | 微服务 | NATIONAL |
| ai_application | AI应用开发 | NATIONAL |
| ai_application | 大模型应用 | NATIONAL |
| ai_application | RAG | NATIONAL |
| architect | Java架构师 | NATIONAL |
| architect | 后端架构师 | NATIONAL |
| devops_cloud | DevOps | NATIONAL |
| devops_cloud | Kubernetes | NATIONAL |
| data_engineer | 数据开发 | NATIONAL |
| data_engineer | Flink | NATIONAL |

### 5.4 skill_catalog

基础能力必须预置：

| name | normalized_name | category | foundation_weight |
| --- | --- | --- | --- |
| Java基础 | java_foundation | foundation | 1 |
| JVM | jvm | foundation | 1 |
| 并发编程 | concurrency | foundation | 1 |
| 计算机网络 | computer_network | foundation | 1 |
| 数据库原理 | database_principle | foundation | 1 |
| 数据结构与算法 | data_structure_algorithm | foundation | 1 |

常见市场技能建议预置：

Spring Boot、Spring Cloud、MyBatis、MySQL、Redis、Kafka、RabbitMQ、Docker、Kubernetes、Linux、ElasticSearch、Nacos、Dubbo、Flink、Spark、Python、RAG、LangChain、向量数据库、微服务、分布式事务、系统设计。

## 6. 字段约束

- `current_level` 和 `target_level` 必须在 0-5 之间。
- `confidence` 必须在 0-1 之间。
- `priority_score` 和子分数必须在 0-100 之间。
- `week_no` 必须在 1-12 之间。
- `platform_id = 0` 在 `daily_skill_stat` 中表示全部平台聚合。
- `salary_min` 和 `salary_max` 存储解析后的人民币月薪金额，不存储原始单位值；原始平台薪资文本保留在 `salary_text`。
- `salary_min` 大于 `salary_max` 时，薪资解析结果视为无效，两个字段都写 `NULL`。
