-- ============================================================
-- 国际新闻事件管理系统 - 建库建表脚本
-- 字符集 utf8mb4，引擎 InnoDB
-- ============================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS news_event
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_general_ci;

USE news_event;

-- 1. 角色表
CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_code VARCHAR(32) NOT NULL COMMENT '角色编码',
  role_name VARCHAR(64) NOT NULL COMMENT '角色名称',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 2. 用户表
CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL COMMENT '用户名',
  password VARCHAR(64) NOT NULL COMMENT '密码MD5摘要',
  real_name VARCHAR(64) DEFAULT NULL COMMENT '真实姓名',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_username (username),
  KEY idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 3. 信源表
CREATE TABLE IF NOT EXISTS news_source (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  source_name VARCHAR(128) NOT NULL COMMENT '信源名称',
  source_type VARCHAR(32) DEFAULT NULL COMMENT 'official/media/agency',
  homepage VARCHAR(255) DEFAULT NULL COMMENT '主页',
  trust_level VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT 'normal/watch/high',
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_source_name (source_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信源表';

-- 4. 新闻分类表
CREATE TABLE IF NOT EXISTS news_category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_code VARCHAR(32) NOT NULL COMMENT '分类编码',
  category_name VARCHAR(64) NOT NULL COMMENT '分类名称',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_category_code (category_code),
  UNIQUE KEY uk_category_name (category_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻分类表';

-- 5. 事件表
CREATE TABLE IF NOT EXISTS event (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  event_name VARCHAR(255) NOT NULL COMMENT '事件名称',
  event_type VARCHAR(64) DEFAULT NULL COMMENT '事件类型',
  region VARCHAR(64) DEFAULT NULL COMMENT '地区',
  description TEXT NULL COMMENT '事件背景',
  latest_progress VARCHAR(500) DEFAULT NULL COMMENT '最新进展',
  cover_image VARCHAR(255) DEFAULT NULL COMMENT '事件封面图',
  image_caption VARCHAR(255) DEFAULT NULL COMMENT '图片说明',
  image_credit VARCHAR(128) DEFAULT NULL COMMENT '图片署名',
  start_time DATETIME DEFAULT NULL COMMENT '开始时间',
  end_time DATETIME DEFAULT NULL COMMENT '结束时间',
  focus_level VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT 'normal/watch/high',
  status VARCHAR(16) NOT NULL DEFAULT 'tracking' COMMENT 'tracking/archived',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_event_status (status),
  KEY idx_event_region (region)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事件表';

-- 6. 新闻表
CREATE TABLE IF NOT EXISTS news (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(255) NOT NULL COMMENT '标题',
  summary VARCHAR(500) DEFAULT NULL COMMENT '摘要',
  key_points VARCHAR(1000) DEFAULT NULL COMMENT '要点摘录',
  content TEXT NULL COMMENT '详细介绍',
  cover_image VARCHAR(255) DEFAULT NULL COMMENT '封面图',
  content_image VARCHAR(255) DEFAULT NULL COMMENT '正文配图',
  image_caption VARCHAR(255) DEFAULT NULL COMMENT '图片说明',
  image_credit VARCHAR(128) DEFAULT NULL COMMENT '图片署名',
  source_id BIGINT DEFAULT NULL COMMENT '信源ID',
  source_url VARCHAR(512) NOT NULL COMMENT '原文链接',
  publish_time DATETIME DEFAULT NULL COMMENT '发布时间',
  event_id BIGINT DEFAULT NULL COMMENT '所属事件ID',
  category_id BIGINT DEFAULT NULL COMMENT '新闻分类ID',
  region VARCHAR(64) DEFAULT NULL COMMENT '地区',
  status VARCHAR(16) NOT NULL DEFAULT 'draft' COMMENT 'draft/pending/published/rejected/offline',
  reviewer_id BIGINT DEFAULT NULL COMMENT '审核人ID',
  create_by BIGINT DEFAULT NULL COMMENT '创建人ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_source_url (source_url),
  KEY idx_news_event (event_id),
  KEY idx_news_category (category_id),
  KEY idx_news_status (status),
  KEY idx_news_publish_time (publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻表';

-- 7. 标签表
CREATE TABLE IF NOT EXISTS tag (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tag_name VARCHAR(64) NOT NULL COMMENT '标签名',
  tag_type VARCHAR(32) DEFAULT NULL COMMENT '标签类型',
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_tag_name (tag_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签表';

-- 8. 审核记录表
CREATE TABLE IF NOT EXISTS review_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  news_id BIGINT NOT NULL COMMENT '新闻ID',
  reviewer_id BIGINT NOT NULL COMMENT '审核人ID',
  action VARCHAR(16) NOT NULL COMMENT 'approve/reject/offline',
  comment VARCHAR(500) DEFAULT NULL COMMENT '审核意见',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_review_news (news_id),
  KEY idx_review_reviewer (reviewer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审核记录表';

-- 9. 新闻-标签关联表
CREATE TABLE IF NOT EXISTS news_tag (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  news_id BIGINT NOT NULL,
  tag_id BIGINT NOT NULL,
  UNIQUE KEY uk_news_tag (news_id, tag_id),
  KEY idx_news_tag_tag (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻标签关联表';

-- 10. 用户收藏事件表
CREATE TABLE IF NOT EXISTS user_favorite_event (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  event_id BIGINT NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_event (user_id, event_id),
  KEY idx_favorite_event (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收藏事件表';

-- 11. 操作日志表
CREATE TABLE IF NOT EXISTS operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  operator_id BIGINT NOT NULL COMMENT '操作人ID',
  operator_name VARCHAR(64) NOT NULL COMMENT '操作人账号',
  action VARCHAR(32) NOT NULL COMMENT 'LOGIN/NEWS_SUBMIT/REVIEW_APPROVE/REVIEW_REJECT/NEWS_PUBLISH/NEWS_OFFLINE',
  target_type VARCHAR(32) DEFAULT NULL COMMENT '对象类型：USER/NEWS',
  target_id BIGINT DEFAULT NULL COMMENT '对象ID',
  target_name VARCHAR(255) DEFAULT NULL COMMENT '对象名称',
  detail VARCHAR(500) DEFAULT NULL COMMENT '操作详情',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_log_operator (operator_id),
  KEY idx_log_action (action),
  KEY idx_log_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';