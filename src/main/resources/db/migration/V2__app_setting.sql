CREATE TABLE app_setting (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  setting_key VARCHAR(64) NOT NULL COMMENT 'Setting key such as collector.real-enabled',
  setting_value VARCHAR(1000) NOT NULL DEFAULT '' COMMENT 'Setting value stored as text',
  created_at DATETIME NOT NULL COMMENT 'Created time',
  updated_at DATETIME NOT NULL COMMENT 'Updated time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_setting_key (setting_key)
) COMMENT='Runtime application settings editable from the admin console';
