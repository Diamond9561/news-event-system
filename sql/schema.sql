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
  real_name VARCHAR(64) DEFAULT NULL COMMENT '真实姓名/显示昵称',
  avatar VARCHAR(255) NOT NULL DEFAULT '/images/avatar-default.svg' COMMENT '头像地址',
  department VARCHAR(128) DEFAULT NULL COMMENT '所属部门/业务方向',
  contact VARCHAR(128) DEFAULT NULL COMMENT '联系方式',
  bio VARCHAR(500) DEFAULT NULL COMMENT '个人简介',
  password_update_time DATETIME DEFAULT NULL COMMENT '最近一次修改密码时间',
  password_strength VARCHAR(16) NOT NULL DEFAULT 'weak' COMMENT '密码强度：weak/medium/strong',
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
  status VARCHAR(16) NOT NULL DEFAULT 'tracking' COMMENT 'tracking追踪中/phase_completed阶段性完成/ended已结束/paused暂停追踪',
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
  content_image_caption VARCHAR(255) DEFAULT NULL COMMENT '正文配图说明',
  content_image_credit VARCHAR(128) DEFAULT NULL COMMENT '正文配图署名',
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
  submit_time DATETIME DEFAULT NULL COMMENT '最近一次提交审核时间',
  create_by BIGINT DEFAULT NULL COMMENT '创建人ID',
  view_count INT NOT NULL DEFAULT 0 COMMENT '累计阅读量',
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
  result VARCHAR(16) NOT NULL DEFAULT '成功' COMMENT '操作结果',
  ip VARCHAR(64) DEFAULT NULL COMMENT '操作IP',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_log_operator (operator_id),
  KEY idx_log_action (action),
  KEY idx_log_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- 12. 用户浏览历史表（同一用户同一对象保留最近一次浏览时间）
CREATE TABLE IF NOT EXISTS user_view_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '用户ID',
  target_type VARCHAR(16) NOT NULL COMMENT 'NEWS/EVENT',
  target_id BIGINT NOT NULL COMMENT '新闻或事件ID',
  view_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近浏览时间',
  UNIQUE KEY uk_view_user_target (user_id, target_type, target_id),
  KEY idx_view_time (view_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户浏览历史表';

-- 13. 用户关注表（支持新闻、分类、事件、主题标签；is_special 为特别关注）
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

-- 14. 消息通知表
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

-- 15. 新闻批量导入记录表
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

-- 16. 用户最近登录记录表
CREATE TABLE IF NOT EXISTS sys_login_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  username VARCHAR(64) NOT NULL,
  login_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ip VARCHAR(64) DEFAULT NULL,
  user_agent VARCHAR(500) DEFAULT NULL,
  result VARCHAR(32) NOT NULL DEFAULT '成功' COMMENT '登录结果',
  KEY idx_login_user (user_id, login_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录记录表';

-- 17. 研判简报导出记录表
CREATE TABLE IF NOT EXISTS analyst_export_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  file_name VARCHAR(255) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_export_user (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='研判简报导出记录表';

-- ============================================================
-- v1.4 新增表（18-40）
-- ============================================================

-- 18. 新闻评论表
CREATE TABLE IF NOT EXISTS news_comment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '评论ID',
  news_id BIGINT NOT NULL COMMENT '新闻ID',
  user_id BIGINT NOT NULL COMMENT '评论用户ID',
  parent_id BIGINT DEFAULT NULL COMMENT '父评论ID，为空表示一级评论',
  reply_to_user_id BIGINT DEFAULT NULL COMMENT '被回复用户ID',
  content VARCHAR(1000) NOT NULL COMMENT '评论内容',
  audit_status VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending待审/approved通过/rejected驳回',
  like_count INT NOT NULL DEFAULT 0 COMMENT '评论点赞数',
  reply_count INT NOT NULL DEFAULT 0 COMMENT '回复数',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_comment_news_status (news_id, audit_status, create_time),
  KEY idx_comment_user (user_id, create_time),
  KEY idx_comment_parent (parent_id),
  CONSTRAINT fk_comment_news FOREIGN KEY (news_id) REFERENCES news(id) ON DELETE CASCADE,
  CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
  CONSTRAINT fk_comment_parent FOREIGN KEY (parent_id) REFERENCES news_comment(id) ON DELETE CASCADE,
  CONSTRAINT fk_comment_reply_user FOREIGN KEY (reply_to_user_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻评论表';

-- 19. 点赞表
CREATE TABLE IF NOT EXISTS user_like (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '点赞ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  target_type VARCHAR(16) NOT NULL COMMENT 'NEWS新闻/COMMENT评论',
  target_id BIGINT NOT NULL COMMENT '点赞对象ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  UNIQUE KEY uk_like_user_target (user_id, target_type, target_id),
  KEY idx_like_target (target_type, target_id),
  CONSTRAINT fk_like_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点赞表';

-- 20. 事件时间线表
CREATE TABLE IF NOT EXISTS event_timeline (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '时间线节点ID',
  event_id BIGINT NOT NULL COMMENT '事件ID',
  title VARCHAR(255) NOT NULL COMMENT '节点标题',
  description VARCHAR(1000) DEFAULT NULL COMMENT '节点说明',
  event_time DATETIME NOT NULL COMMENT '事件发生时间',
  node_type VARCHAR(24) NOT NULL DEFAULT 'progress' COMMENT 'background背景/progress进展/response响应/impact影响',
  related_news_id BIGINT DEFAULT NULL COMMENT '关联新闻ID',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  KEY idx_timeline_event_time (event_id, event_time, sort_order),
  KEY idx_timeline_news (related_news_id),
  CONSTRAINT fk_timeline_event FOREIGN KEY (event_id) REFERENCES event(id) ON DELETE CASCADE,
  CONSTRAINT fk_timeline_news FOREIGN KEY (related_news_id) REFERENCES news(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事件时间线表';

-- 21. 系统公告表
CREATE TABLE IF NOT EXISTS sys_announcement (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '公告ID',
  title VARCHAR(255) NOT NULL COMMENT '公告标题',
  content TEXT NOT NULL COMMENT '公告正文',
  announcement_type VARCHAR(24) NOT NULL DEFAULT 'NOTICE' COMMENT 'NOTICE通知/MAINTENANCE维护/ACTIVITY活动/POLICY制度',
  priority VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT 'normal普通/high重要/urgent紧急',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1已发布 0已下线 2草稿',
  publish_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  expire_time DATETIME DEFAULT NULL COMMENT '失效时间',
  create_by BIGINT DEFAULT NULL COMMENT '发布人ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_announcement_status_time (status, publish_time),
  CONSTRAINT fk_announcement_user FOREIGN KEY (create_by) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告表';

-- 22. 用户反馈表
CREATE TABLE IF NOT EXISTS user_feedback (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '反馈ID',
  user_id BIGINT NOT NULL COMMENT '提交用户ID',
  feedback_type VARCHAR(24) NOT NULL DEFAULT 'SUGGESTION' COMMENT 'SUGGESTION建议/BUG故障/CONTENT内容/OTHER其他',
  title VARCHAR(255) NOT NULL COMMENT '反馈标题',
  content VARCHAR(2000) NOT NULL COMMENT '反馈内容',
  contact VARCHAR(128) DEFAULT NULL COMMENT '联系方式',
  status VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending待处理/processing处理中/replied已回复/closed已关闭',
  reply_content VARCHAR(2000) DEFAULT NULL COMMENT '管理员回复',
  handled_by BIGINT DEFAULT NULL COMMENT '处理人ID',
  reply_time DATETIME DEFAULT NULL COMMENT '回复时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_feedback_user (user_id, create_time),
  KEY idx_feedback_status (status, create_time),
  CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
  CONSTRAINT fk_feedback_handler FOREIGN KEY (handled_by) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户反馈表';

-- 23. 数据字典表
CREATE TABLE IF NOT EXISTS sys_dict (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典ID',
  dict_type VARCHAR(64) NOT NULL COMMENT '字典类型编码',
  dict_label VARCHAR(128) NOT NULL COMMENT '字典显示名称',
  dict_value VARCHAR(128) NOT NULL COMMENT '字典值',
  theme_color VARCHAR(32) DEFAULT NULL COMMENT '主题色',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_dict_type_value (dict_type, dict_value),
  KEY idx_dict_type_sort (dict_type, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据字典表';

-- 24. 新闻附件表
CREATE TABLE IF NOT EXISTS news_attachment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '附件ID',
  news_id BIGINT NOT NULL COMMENT '新闻ID',
  file_name VARCHAR(255) NOT NULL COMMENT '原始文件名',
  file_url VARCHAR(512) NOT NULL COMMENT '下载地址',
  file_type VARCHAR(64) DEFAULT NULL COMMENT '文件类型',
  file_size BIGINT NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
  uploader_id BIGINT DEFAULT NULL COMMENT '上传人ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  KEY idx_attachment_news (news_id, create_time),
  CONSTRAINT fk_attachment_news FOREIGN KEY (news_id) REFERENCES news(id) ON DELETE CASCADE,
  CONSTRAINT fk_attachment_uploader FOREIGN KEY (uploader_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻附件表';

-- 25. 搜索历史表
CREATE TABLE IF NOT EXISTS search_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '搜索历史ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  keyword VARCHAR(128) NOT NULL COMMENT '搜索关键词',
  result_count INT NOT NULL DEFAULT 0 COMMENT '结果数量',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '搜索时间',
  KEY idx_search_user_time (user_id, create_time),
  KEY idx_search_keyword (keyword),
  CONSTRAINT fk_search_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='搜索历史表';

-- 26. 事件关联主体表
CREATE TABLE IF NOT EXISTS event_participant (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主体ID',
  event_id BIGINT NOT NULL COMMENT '事件ID',
  participant_type VARCHAR(24) NOT NULL COMMENT 'country国家/org机构/person人物',
  participant_name VARCHAR(128) NOT NULL COMMENT '主体名称',
  role_desc VARCHAR(255) DEFAULT NULL COMMENT '角色或身份说明',
  stance VARCHAR(500) DEFAULT NULL COMMENT '立场或态度',
  avatar VARCHAR(255) DEFAULT NULL COMMENT '图标或头像地址',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  KEY idx_participant_event (event_id, sort_order),
  CONSTRAINT fk_participant_event FOREIGN KEY (event_id) REFERENCES event(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事件关联主体表';

-- 27. 数据备份记录表
CREATE TABLE IF NOT EXISTS data_backup_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '备份记录ID',
  backup_name VARCHAR(255) NOT NULL COMMENT '备份名称',
  backup_path VARCHAR(512) DEFAULT NULL COMMENT '备份文件路径',
  file_size BIGINT NOT NULL DEFAULT 0 COMMENT '备份文件大小（字节）',
  status VARCHAR(16) NOT NULL DEFAULT 'success' COMMENT 'running进行中/success成功/failed失败',
  operator_id BIGINT DEFAULT NULL COMMENT '操作人ID',
  operation_log_id BIGINT DEFAULT NULL COMMENT '关联操作日志ID',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开始时间',
  finish_time DATETIME DEFAULT NULL COMMENT '完成时间',
  KEY idx_backup_time (create_time),
  KEY idx_backup_operator (operator_id),
  CONSTRAINT fk_backup_operator FOREIGN KEY (operator_id) REFERENCES sys_user(id) ON DELETE SET NULL,
  CONSTRAINT fk_backup_log FOREIGN KEY (operation_log_id) REFERENCES operation_log(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据备份记录表';

-- 28. 后台菜单表
CREATE TABLE IF NOT EXISTS sys_menu (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '菜单ID',
  parent_id BIGINT DEFAULT NULL COMMENT '父菜单ID',
  menu_code VARCHAR(64) NOT NULL COMMENT '菜单编码',
  menu_name VARCHAR(64) NOT NULL COMMENT '菜单名称',
  menu_path VARCHAR(128) DEFAULT NULL COMMENT '前端路由路径',
  menu_icon VARCHAR(64) DEFAULT NULL COMMENT '菜单图标标识',
  menu_type VARCHAR(16) NOT NULL DEFAULT 'MENU' COMMENT 'DIR目录/MENU菜单/BUTTON按钮',
  permission_code VARCHAR(128) DEFAULT NULL COMMENT '关联权限编码',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
  visible TINYINT NOT NULL DEFAULT 1 COMMENT '1显示 0隐藏',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_menu_code (menu_code),
  KEY idx_menu_parent (parent_id, sort_order),
  CONSTRAINT fk_menu_parent FOREIGN KEY (parent_id) REFERENCES sys_menu(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台菜单表';

-- 29. 角色菜单关联表
CREATE TABLE IF NOT EXISTS sys_role_menu (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '关联ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  menu_id BIGINT NOT NULL COMMENT '菜单ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  UNIQUE KEY uk_role_menu (role_id, menu_id),
  KEY idx_role_menu_menu (menu_id),
  CONSTRAINT fk_role_menu_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
  CONSTRAINT fk_role_menu_menu FOREIGN KEY (menu_id) REFERENCES sys_menu(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

-- 30. 权限表
CREATE TABLE IF NOT EXISTS sys_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '权限ID',
  permission_name VARCHAR(128) NOT NULL COMMENT '权限名称',
  permission_code VARCHAR(128) NOT NULL COMMENT '权限编码',
  module VARCHAR(64) NOT NULL COMMENT '所属模块',
  http_method VARCHAR(16) DEFAULT NULL COMMENT '主要HTTP方法',
  api_pattern VARCHAR(255) DEFAULT NULL COMMENT '接口路径模式',
  description VARCHAR(500) DEFAULT NULL COMMENT '权限说明',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY uk_permission_code (permission_code),
  KEY idx_permission_module (module)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

-- 31. 角色权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '关联ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  permission_id BIGINT NOT NULL COMMENT '权限ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  UNIQUE KEY uk_role_permission (role_id, permission_id),
  KEY idx_role_permission_perm (permission_id),
  CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
  CONSTRAINT fk_role_permission_perm FOREIGN KEY (permission_id) REFERENCES sys_permission(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- 32. 新闻版本历史表
CREATE TABLE IF NOT EXISTS news_version (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '版本ID',
  news_id BIGINT NOT NULL COMMENT '新闻ID',
  version_no INT NOT NULL COMMENT '版本序号',
  title VARCHAR(255) NOT NULL COMMENT '版本标题',
  summary VARCHAR(500) DEFAULT NULL COMMENT '版本摘要',
  key_points VARCHAR(1000) DEFAULT NULL COMMENT '版本要点',
  content TEXT DEFAULT NULL COMMENT '版本正文',
  category_id BIGINT DEFAULT NULL COMMENT '版本分类ID',
  status VARCHAR(16) NOT NULL COMMENT '保存时新闻状态',
  change_note VARCHAR(500) DEFAULT NULL COMMENT '变更说明',
  editor_id BIGINT DEFAULT NULL COMMENT '编辑人ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '保存时间',
  UNIQUE KEY uk_news_version (news_id, version_no),
  KEY idx_version_news_time (news_id, create_time),
  CONSTRAINT fk_version_news FOREIGN KEY (news_id) REFERENCES news(id) ON DELETE CASCADE,
  CONSTRAINT fk_version_category FOREIGN KEY (category_id) REFERENCES news_category(id) ON DELETE SET NULL,
  CONSTRAINT fk_version_editor FOREIGN KEY (editor_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻版本历史表';

-- 33. 敏感词表
CREATE TABLE IF NOT EXISTS sensitive_word (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '敏感词ID',
  word VARCHAR(128) NOT NULL COMMENT '词条',
  category VARCHAR(32) NOT NULL DEFAULT 'general' COMMENT '词条分类',
  level VARCHAR(16) NOT NULL DEFAULT 'medium' COMMENT 'low/medium/high',
  replacement VARCHAR(128) DEFAULT NULL COMMENT '建议替换词',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  create_by BIGINT DEFAULT NULL COMMENT '创建人ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_sensitive_word (word),
  KEY idx_sensitive_status (status, level),
  CONSTRAINT fk_sensitive_user FOREIGN KEY (create_by) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感词表';

-- 34. 用户积分表
CREATE TABLE IF NOT EXISTS user_points (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '积分账户ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  total_points INT NOT NULL DEFAULT 0 COMMENT '累计可用积分',
  level VARCHAR(32) NOT NULL DEFAULT '新锐读者' COMMENT '积分等级',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_points_user (user_id),
  CONSTRAINT fk_points_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户积分表';

-- 35. 积分记录表
CREATE TABLE IF NOT EXISTS points_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '积分记录ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  change_points INT NOT NULL COMMENT '积分变动值，正数增加负数扣减',
  reason_type VARCHAR(32) NOT NULL COMMENT 'LOGIN登录/COMMENT评论/LIKE点赞/FAVORITE收藏/ADMIN调整',
  reason_desc VARCHAR(255) DEFAULT NULL COMMENT '变动说明',
  biz_type VARCHAR(32) DEFAULT NULL COMMENT '关联业务类型',
  biz_id BIGINT DEFAULT NULL COMMENT '关联业务ID',
  balance_after INT NOT NULL COMMENT '变动后余额',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  KEY idx_points_record_user (user_id, create_time),
  CONSTRAINT fk_points_record_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分记录表';

-- 36. 举报记录表
CREATE TABLE IF NOT EXISTS report_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '举报ID',
  reporter_id BIGINT NOT NULL COMMENT '举报人ID',
  target_type VARCHAR(16) NOT NULL COMMENT 'NEWS新闻/COMMENT评论',
  target_id BIGINT NOT NULL COMMENT '被举报对象ID',
  reason_type VARCHAR(32) NOT NULL COMMENT 'FALSE不实/COPY侵权/ABUSE不当内容/OTHER其他',
  description VARCHAR(1000) DEFAULT NULL COMMENT '举报说明',
  status VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending待处理/processing处理中/resolved已处理/rejected不受理',
  handler_id BIGINT DEFAULT NULL COMMENT '处理人ID',
  handle_result VARCHAR(1000) DEFAULT NULL COMMENT '处理结果',
  handle_time DATETIME DEFAULT NULL COMMENT '处理时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_report_status (status, create_time),
  KEY idx_report_target (target_type, target_id),
  KEY idx_report_reporter (reporter_id),
  CONSTRAINT fk_report_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user(id) ON DELETE CASCADE,
  CONSTRAINT fk_report_handler FOREIGN KEY (handler_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报记录表';

-- 37. 首页轮播图配置表
CREATE TABLE IF NOT EXISTS carousel_banner (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '轮播ID',
  news_id BIGINT DEFAULT NULL COMMENT '关联新闻ID',
  title VARCHAR(255) NOT NULL COMMENT '轮播标题',
  subtitle VARCHAR(500) DEFAULT NULL COMMENT '副标题',
  image_url VARCHAR(255) NOT NULL COMMENT '轮播图片',
  source_name VARCHAR(128) DEFAULT NULL COMMENT '来源名称',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1上线 0下线',
  start_time DATETIME DEFAULT NULL COMMENT '上线时间',
  end_time DATETIME DEFAULT NULL COMMENT '下线时间',
  create_by BIGINT DEFAULT NULL COMMENT '创建人ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_banner_status_sort (status, sort_order),
  CONSTRAINT fk_banner_news FOREIGN KEY (news_id) REFERENCES news(id) ON DELETE SET NULL,
  CONSTRAINT fk_banner_user FOREIGN KEY (create_by) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='首页轮播图配置表';

-- 38. AI 任务记录表
CREATE TABLE IF NOT EXISTS ai_task_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '任务记录ID',
  user_id BIGINT DEFAULT NULL COMMENT '调用用户ID',
  task_type VARCHAR(32) NOT NULL COMMENT 'SUMMARY/KEY_POINTS/RECOMMEND/REVIEW_ASSIST/EVENT_REPORT/CHAT',
  provider VARCHAR(64) NOT NULL COMMENT '服务提供方',
  model VARCHAR(128) DEFAULT NULL COMMENT '模型名称',
  mode VARCHAR(24) NOT NULL DEFAULT 'LOCAL_FALLBACK' COMMENT 'MODEL在线模型/LOCAL_FALLBACK本地模拟',
  success TINYINT NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
  duration_ms BIGINT NOT NULL DEFAULT 0 COMMENT '耗时毫秒',
  prompt_tokens INT NOT NULL DEFAULT 0 COMMENT '输入Token估算',
  completion_tokens INT NOT NULL DEFAULT 0 COMMENT '输出Token估算',
  request_summary VARCHAR(1000) DEFAULT NULL COMMENT '请求摘要',
  response_summary VARCHAR(1000) DEFAULT NULL COMMENT '响应摘要',
  error_message VARCHAR(1000) DEFAULT NULL COMMENT '错误信息',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '调用时间',
  KEY idx_ai_task_type_time (task_type, create_time),
  KEY idx_ai_task_user (user_id, create_time),
  CONSTRAINT fk_ai_task_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 任务记录表';

-- 39. AI 问答会话表
CREATE TABLE IF NOT EXISTS ai_chat_session (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '会话ID',
  user_id BIGINT DEFAULT NULL COMMENT '登录用户ID，游客为空',
  title VARCHAR(255) NOT NULL DEFAULT '新对话' COMMENT '会话标题',
  mode VARCHAR(24) NOT NULL DEFAULT 'LOCAL_FALLBACK' COMMENT '最近回答模式',
  message_count INT NOT NULL DEFAULT 0 COMMENT '消息数量',
  last_message_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近消息时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_chat_session_user (user_id, last_message_time),
  CONSTRAINT fk_chat_session_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 问答会话表';

-- 40. AI 问答消息表
CREATE TABLE IF NOT EXISTS ai_chat_message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息ID',
  session_id BIGINT NOT NULL COMMENT '会话ID',
  user_id BIGINT DEFAULT NULL COMMENT '发送用户ID',
  role VARCHAR(16) NOT NULL COMMENT 'user用户/assistant助手',
  content LONGTEXT NOT NULL COMMENT '消息正文',
  citations_json TEXT DEFAULT NULL COMMENT '引用新闻JSON',
  chart_json TEXT DEFAULT NULL COMMENT '数据图表JSON',
  feedback TINYINT NOT NULL DEFAULT 0 COMMENT '0未评价 1点赞 -1点踩',
  mode VARCHAR(24) DEFAULT 'LOCAL_FALLBACK' COMMENT '回答模式',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '消息时间',
  KEY idx_chat_message_session (session_id, create_time),
  CONSTRAINT fk_chat_message_session FOREIGN KEY (session_id) REFERENCES ai_chat_session(id) ON DELETE CASCADE,
  CONSTRAINT fk_chat_message_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 问答消息表';
