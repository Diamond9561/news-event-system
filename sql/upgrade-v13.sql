-- ============================================================
-- 已有数据库升级：分类主题页与个人中心（v1.2 -> v1.3）
-- 执行顺序：upgrade-v13.sql -> seed.sql
-- 说明：只新增表和“新闻资讯”分类，不删除现有业务数据。
-- ============================================================

SET NAMES utf8mb4;
USE news_event;

CREATE TABLE IF NOT EXISTS user_view_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '用户ID',
  target_type VARCHAR(16) NOT NULL COMMENT 'NEWS/EVENT',
  target_id BIGINT NOT NULL COMMENT '新闻或事件ID',
  view_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近浏览时间',
  UNIQUE KEY uk_view_user_target (user_id, target_type, target_id),
  KEY idx_view_time (view_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户浏览历史表';

CREATE TABLE IF NOT EXISTS user_follow (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '用户ID',
  target_type VARCHAR(16) NOT NULL COMMENT 'NEWS/EVENT/CATEGORY/TAG',
  target_id BIGINT NOT NULL COMMENT '关注对象ID',
  is_special TINYINT NOT NULL DEFAULT 0 COMMENT '1特别关注 0普通关注',
  last_read_time DATETIME DEFAULT NULL COMMENT '最近查看该关注对象的时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_follow_user_target (user_id, target_type, target_id),
  KEY idx_follow_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户关注表';

CREATE TABLE IF NOT EXISTS user_notification (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '接收用户ID',
  type VARCHAR(32) NOT NULL COMMENT 'NEWS_SUBMITTED/REVIEW_APPROVED/REVIEW_REJECTED/FOLLOW_UPDATE/SYSTEM/ABNORMAL',
  title VARCHAR(255) NOT NULL,
  content VARCHAR(1000) DEFAULT NULL,
  target_type VARCHAR(16) DEFAULT NULL COMMENT 'NEWS/EVENT/CATEGORY/TAG',
  target_id BIGINT DEFAULT NULL,
  is_read TINYINT NOT NULL DEFAULT 0 COMMENT '1已读 0未读',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_notification_user (user_id, is_read),
  KEY idx_notification_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知表';

CREATE TABLE IF NOT EXISTS news_import_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  editor_id BIGINT NOT NULL COMMENT '导入编辑ID',
  file_name VARCHAR(255) NOT NULL COMMENT '上传文件名',
  total_rows INT NOT NULL DEFAULT 0,
  valid_rows INT NOT NULL DEFAULT 0,
  duplicate_rows INT NOT NULL DEFAULT 0,
  invalid_rows INT NOT NULL DEFAULT 0,
  imported_rows INT NOT NULL DEFAULT 0,
  report_json LONGTEXT DEFAULT NULL COMMENT '逐行校验与导入报告JSON',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_import_editor (editor_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻批量导入记录表';

CREATE TABLE IF NOT EXISTS sys_login_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  username VARCHAR(64) NOT NULL,
  login_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ip VARCHAR(64) DEFAULT NULL,
  user_agent VARCHAR(500) DEFAULT NULL,
  KEY idx_login_user (user_id, login_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录记录表';

CREATE TABLE IF NOT EXISTS analyst_export_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  file_name VARCHAR(255) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_export_user (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='研判简报导出记录表';

-- 新增综合资讯频道“新闻资讯”，并确保顶部导航顺序为：
-- 首页、新闻资讯、时政、外交、国际、经济、科技、社会、文化、体育、生态、事件追踪
INSERT INTO news_category (id, category_code, category_name, sort_order, status)
VALUES (10, 'news', '新闻资讯', 0, 1)
ON DUPLICATE KEY UPDATE
  category_code = VALUES(category_code),
  category_name = VALUES(category_name),
  sort_order = VALUES(sort_order),
  status = VALUES(status);

UPDATE news_category
SET sort_order = CASE category_code
  WHEN 'politics' THEN 1
  WHEN 'diplomacy' THEN 2
  WHEN 'international' THEN 3
  WHEN 'economy' THEN 4
  WHEN 'technology' THEN 5
  WHEN 'society' THEN 6
  WHEN 'culture' THEN 7
  WHEN 'sports' THEN 8
  WHEN 'ecology' THEN 9
  ELSE sort_order
END
WHERE category_code IN ('politics','diplomacy','international','economy','technology','society','culture','sports','ecology');
