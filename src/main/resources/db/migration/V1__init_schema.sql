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

INSERT INTO job_platform (code, name, base_url, enabled, sort_order, created_at, updated_at) VALUES
('boss', 'BOSS直聘', 'https://www.zhipin.com', 1, 10, NOW(), NOW()),
('zhaopin', '智联招聘', 'https://www.zhaopin.com', 1, 20, NOW(), NOW()),
('job51', '51job', 'https://www.51job.com', 1, 30, NOW(), NOW()),
('liepin', '猎聘', 'https://www.liepin.com', 1, 40, NOW(), NOW()),
('lagou', '拉勾', 'https://www.lagou.com', 1, 50, NOW(), NOW()),
('maimai', '脉脉招聘', 'https://maimai.cn', 1, 60, NOW(), NOW());

INSERT INTO job_direction (code, name, description, enabled, sort_order, created_at, updated_at) VALUES
('java_backend', 'Java后端', 'Java后端开发岗位方向', 1, 10, NOW(), NOW()),
('ai_application', 'AI应用/大模型', 'AI应用与大模型工程岗位方向', 1, 20, NOW(), NOW()),
('architect', '架构师', '后端架构师与技术专家岗位方向', 1, 30, NOW(), NOW()),
('devops_cloud', 'DevOps/云原生', 'DevOps、SRE 与云原生岗位方向', 1, 40, NOW(), NOW()),
('data_engineer', '数据开发', '数据开发与大数据岗位方向', 1, 50, NOW(), NOW());

INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'Java后端', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'java_backend';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'Spring Boot', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'java_backend';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, '微服务', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'java_backend';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'AI应用开发', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'ai_application';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, '大模型应用', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'ai_application';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'RAG', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'ai_application';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'Java架构师', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'architect';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, '后端架构师', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'architect';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'DevOps', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'devops_cloud';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'Kubernetes', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'devops_cloud';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, '数据开发', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'data_engineer';
INSERT INTO search_condition (direction_id, keyword, city_scope, city_name, experience, salary_range, enabled, created_at, updated_at)
SELECT id, 'Flink', 'NATIONAL', '', '', '', 1, NOW(), NOW() FROM job_direction WHERE code = 'data_engineer';

INSERT INTO skill_catalog (name, normalized_name, category, foundation_weight, description, enabled, created_at, updated_at) VALUES
('Java基础', 'java_foundation', 'foundation', 1, 'Java language foundation', 1, NOW(), NOW()),
('JVM', 'jvm', 'foundation', 1, 'Java Virtual Machine', 1, NOW(), NOW()),
('并发编程', 'concurrency', 'foundation', 1, 'Concurrent programming foundation', 1, NOW(), NOW()),
('计算机网络', 'computer_network', 'foundation', 1, 'Computer network foundation', 1, NOW(), NOW()),
('数据库原理', 'database_principle', 'foundation', 1, 'Database principle foundation', 1, NOW(), NOW()),
('数据结构与算法', 'data_structure_algorithm', 'foundation', 1, 'Data structures and algorithms', 1, NOW(), NOW()),
('Spring Boot', 'spring_boot', 'backend', 0, 'Spring Boot backend framework', 1, NOW(), NOW()),
('Spring Cloud', 'spring_cloud', 'backend', 0, 'Spring Cloud microservice stack', 1, NOW(), NOW()),
('MyBatis', 'mybatis', 'backend', 0, 'MyBatis persistence framework', 1, NOW(), NOW()),
('MySQL', 'mysql', 'database', 0, 'MySQL database', 1, NOW(), NOW()),
('Redis', 'redis', 'middleware', 0, 'Redis cache and data structure store', 1, NOW(), NOW()),
('Kafka', 'kafka', 'middleware', 0, 'Kafka message streaming platform', 1, NOW(), NOW()),
('RabbitMQ', 'rabbitmq', 'middleware', 0, 'RabbitMQ message queue', 1, NOW(), NOW()),
('Docker', 'docker', 'cloud_native', 0, 'Docker container platform', 1, NOW(), NOW()),
('Kubernetes', 'kubernetes', 'cloud_native', 0, 'Kubernetes orchestration platform', 1, NOW(), NOW()),
('Linux', 'linux', 'foundation', 1, 'Linux operating system usage', 1, NOW(), NOW()),
('ElasticSearch', 'elasticsearch', 'middleware', 0, 'Search and analytics engine', 1, NOW(), NOW()),
('Nacos', 'nacos', 'middleware', 0, 'Service discovery and configuration', 1, NOW(), NOW()),
('Dubbo', 'dubbo', 'backend', 0, 'RPC framework', 1, NOW(), NOW()),
('Flink', 'flink', 'data', 0, 'Stream processing framework', 1, NOW(), NOW()),
('Spark', 'spark', 'data', 0, 'Batch and distributed processing framework', 1, NOW(), NOW()),
('Python', 'python', 'ai', 0, 'Python programming language', 1, NOW(), NOW()),
('RAG', 'rag', 'ai', 0, 'Retrieval augmented generation', 1, NOW(), NOW()),
('LangChain', 'langchain', 'ai', 0, 'LLM application framework', 1, NOW(), NOW()),
('向量数据库', 'vector_database', 'ai', 0, 'Vector database for embeddings', 1, NOW(), NOW()),
('微服务', 'microservice', 'architecture', 0, 'Microservice architecture', 1, NOW(), NOW()),
('分布式事务', 'distributed_transaction', 'architecture', 0, 'Distributed transaction pattern', 1, NOW(), NOW()),
('系统设计', 'system_design', 'architecture', 0, 'System design capability', 1, NOW(), NOW());
