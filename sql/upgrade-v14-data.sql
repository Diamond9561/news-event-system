-- ============================================================
-- v1.4 演示数据（可重复执行）
-- 覆盖 18-40 号新增表，并同步 news-037 图注与新闻阅读量。
-- 执行顺序：upgrade-v14.sql -> upgrade-v14-data.sql -> seed.sql
-- ============================================================

SET NAMES utf8mb4;
USE news_event;

-- 新闻阅读量与 news-037 图注
UPDATE news
SET view_count = CASE
  WHEN status = 'published' THEN 2200 + MOD(id * 7919, 9800)
  ELSE 120 + MOD(id * 97, 600)
END;
UPDATE news
SET image_caption = '喷灌机与滴灌农田（示意图）'
WHERE id = 106;

-- 18. 新闻评论
INSERT INTO news_comment
  (id, news_id, user_id, parent_id, reply_to_user_id, content, audit_status, like_count, reply_count, create_time, update_time)
VALUES
  (1, 82, 5, NULL, NULL, '光伏合作贴近当地用电需求，希望后续能看到运维和培训的跟踪报道。', 'approved', 2, 1, '2026-12-22 10:18:00', '2026-12-22 10:18:00'),
  (3, 87, 5, NULL, NULL, '县域商业补网点之后，冷链和售后同样值得持续关注。', 'approved', 1, 0, '2026-12-22 11:06:00', '2026-12-22 11:06:00'),
  (4, 70, 4, NULL, NULL, '班列数据把通道建设和产业联动放在一起看，信息量很足。', 'approved', 1, 0, '2026-12-22 11:32:00', '2026-12-22 11:32:00'),
  (5, 120, 5, NULL, NULL, '轨道上的京津冀，通勤和产业协作都能从这些里程里看出来。', 'approved', 2, 0, '2026-12-22 13:15:00', '2026-12-22 13:15:00'),
  (6, 64, 4, NULL, NULL, '湿地保护既要看面积，也要看水质和生物多样性，期待后续数据。', 'approved', 0, 0, '2026-12-22 14:08:00', '2026-12-22 14:08:00'),
  (7, 49, 5, NULL, NULL, '算力网络扩容很快，绿色电力和实际利用率同样重要。', 'approved', 0, 0, '2026-12-22 14:45:00', '2026-12-22 14:45:00'),
  (8, 20, 4, NULL, NULL, '空间站年度报告里的在轨项目数量，能看出实验节奏越来越稳定。', 'approved', 0, 0, '2026-12-22 15:20:00', '2026-12-22 15:20:00'),
  (9, 42, 5, NULL, NULL, '过境免签带动入境游，城市服务细节会直接影响体验。', 'approved', 0, 0, '2026-12-22 16:02:00', '2026-12-22 16:02:00'),
  (10, 128, 4, NULL, NULL, '智能工厂梯度培育很关键，中小企业改造门槛值得关注。', 'approved', 0, 0, '2026-12-22 16:30:00', '2026-12-22 16:30:00'),
  (11, 104, 5, NULL, NULL, '赛事进商圈把体育消费和城市生活连在了一起。', 'approved', 0, 0, '2026-12-22 17:10:00', '2026-12-22 17:10:00'),
  (12, 36, 4, NULL, NULL, '清淤护岸与卫生设施改善都需要长期维护，后续回访很有价值。', 'approved', 0, 0, '2026-12-22 17:42:00', '2026-12-22 17:42:00'),
  (13, 82, 5, NULL, NULL, '这条评论用于演示待审核状态，审核通过后将在前台显示。', 'pending', 0, 0, '2026-12-23 09:10:00', '2026-12-23 09:10:00'),
  (14, 87, 4, NULL, NULL, '该条评论演示驳回状态，不会在新闻详情页公开展示。', 'rejected', 0, 0, '2026-12-23 09:20:00', '2026-12-23 09:20:00')
ON DUPLICATE KEY UPDATE
  news_id = VALUES(news_id), user_id = VALUES(user_id), parent_id = VALUES(parent_id),
  reply_to_user_id = VALUES(reply_to_user_id), content = VALUES(content),
  audit_status = VALUES(audit_status), like_count = VALUES(like_count),
  reply_count = VALUES(reply_count), create_time = VALUES(create_time), update_time = VALUES(update_time);

INSERT INTO news_comment
  (id, news_id, user_id, parent_id, reply_to_user_id, content, audit_status, like_count, reply_count, create_time, update_time)
VALUES
  (2, 82, 4, 1, 5, '同意，后续可以补充当地运维培训和设备维护的公开信息。', 'approved', 0, 0, '2026-12-22 10:35:00', '2026-12-22 10:35:00')
ON DUPLICATE KEY UPDATE
  news_id = VALUES(news_id), user_id = VALUES(user_id), parent_id = VALUES(parent_id),
  reply_to_user_id = VALUES(reply_to_user_id), content = VALUES(content),
  audit_status = VALUES(audit_status), like_count = VALUES(like_count),
  reply_count = VALUES(reply_count), create_time = VALUES(create_time), update_time = VALUES(update_time);

-- 19. 点赞
REPLACE INTO user_like (id, user_id, target_type, target_id, create_time) VALUES
  (1, 4, 'NEWS', 82, '2026-12-22 10:20:00'),
  (2, 3, 'NEWS', 82, '2026-12-22 10:22:00'),
  (3, 5, 'NEWS', 87, '2026-12-22 11:08:00'),
  (4, 2, 'NEWS', 70, '2026-12-22 11:35:00'),
  (5, 4, 'NEWS', 120, '2026-12-22 13:18:00'),
  (6, 5, 'NEWS', 64, '2026-12-22 14:10:00'),
  (7, 4, 'NEWS', 49, '2026-12-22 14:47:00'),
  (8, 5, 'NEWS', 20, '2026-12-22 15:22:00'),
  (9, 2, 'NEWS', 42, '2026-12-22 16:04:00'),
  (10, 5, 'NEWS', 128, '2026-12-22 16:32:00'),
  (11, 4, 'NEWS', 104, '2026-12-22 17:12:00'),
  (12, 2, 'NEWS', 36, '2026-12-22 17:44:00'),
  (13, 4, 'COMMENT', 1, '2026-12-22 10:30:00'),
  (14, 3, 'COMMENT', 1, '2026-12-22 10:32:00'),
  (15, 4, 'COMMENT', 3, '2026-12-22 11:10:00'),
  (16, 5, 'COMMENT', 4, '2026-12-22 11:38:00'),
  (17, 4, 'COMMENT', 5, '2026-12-22 13:20:00'),
  (18, 2, 'COMMENT', 5, '2026-12-22 13:22:00');

-- 20. 事件时间线
REPLACE INTO event_timeline
  (id, event_id, title, description, event_time, node_type, related_news_id, sort_order, create_time)
VALUES
  (1, 4, '中国空间站进入常态化运营', '空间站转入应用与发展阶段，在轨实验项目持续增加。', '2024-01-01 09:00:00', 'background', NULL, 1, '2026-12-20 09:00:00'),
  (2, 4, '年度在轨项目达到265项', '年度报告披露生命科学与微重力等方向的最新进展。', '2026-01-20 09:15:00', 'progress', 20, 2, '2026-12-20 09:05:00'),
  (3, 4, '后续应用任务形成滚动计划', '围绕空间科学、技术验证和科普教育继续组织任务。', '2026-06-18 09:00:00', 'impact', NULL, 3, '2026-12-20 09:10:00'),
  (4, 8, '人工智能芯片需求快速增长', '全球算力投资加速，先进逻辑芯片与高带宽内存需求上升。', '2024-06-01 09:00:00', 'background', 49, 1, '2026-12-20 09:15:00'),
  (5, 8, '全国智能算力规模继续扩容', '1373万标准机架支撑159万PFlops智能算力。', '2026-01-15 10:00:00', 'progress', 49, 2, '2026-12-20 09:20:00'),
  (6, 8, '智能工厂与行业模型加快落地', '数字化转型从单点示范走向梯度培育。', '2026-06-20 10:00:00', 'impact', 128, 3, '2026-12-20 09:25:00'),
  (7, 10, '湿地保护体系持续完善', '全国湿地面积稳定在5635万公顷。', '2025-02-02 09:00:00', 'background', 64, 1, '2026-12-20 09:30:00'),
  (8, 10, '国家湿地公园达到903处', '湿地公园成为生态保护与公众自然教育的重要载体。', '2025-12-10 09:00:00', 'progress', 64, 2, '2026-12-20 09:35:00'),
  (9, 25, '算力枢纽布局持续完善', '八大枢纽加快承接非实时算力需求。', '2024-03-01 09:00:00', 'background', 130, 1, '2026-12-20 09:40:00'),
  (10, 25, '八大枢纽智算规模占比超过八成', '全国智算规模159万PFlops，区域协同进入运营阶段。', '2026-01-20 19:30:00', 'progress', 130, 2, '2026-12-20 09:45:00'),
  (11, 25, '绿色电力与算力协同成为重点', '关注上架率、绿电比例和实际算力成本。', '2026-08-18 09:00:00', 'impact', 130, 3, '2026-12-20 09:50:00'),
  (12, 23, '区域交通网络持续加密', '京津冀铁路与高速路里程均突破1.1万公里。', '2026-01-15 10:00:00', 'progress', 120, 1, '2026-12-20 09:55:00');

-- 21. 系统公告
REPLACE INTO sys_announcement
  (id, title, content, announcement_type, priority, status, publish_time, expire_time, create_by, create_time, update_time)
VALUES
  (1, 'v1.4 综合升级上线公告', '本次升级新增评论、点赞、事件时间线、积分、举报、AI 辅助与数据大屏等功能，欢迎体验并反馈。', 'NOTICE', 'high', 1, '2026-12-24 09:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (2, '新闻评论与举报规范提示', '请围绕事实和公共议题理性讨论。评论提交后进入审核，违规内容可被举报或驳回。', 'POLICY', 'normal', 1, '2026-12-24 09:10:00', NULL, 1, '2026-12-24 09:10:00', '2026-12-24 09:10:00'),
  (3, 'AI 助手试运行说明', 'AI 回答基于站内已发布新闻检索生成，未配置模型密钥时自动切换本地模拟；所有内容请人工核实。', 'NOTICE', 'high', 1, '2026-12-24 09:20:00', '2027-01-31 23:59:59', 1, '2026-12-24 09:20:00', '2026-12-24 09:20:00'),
  (4, '周末数据库备份窗口', '系统将于每周日 02:00 执行逻辑备份，期间管理端可能短暂只读，前台浏览不受影响。', 'MAINTENANCE', 'normal', 1, '2026-12-24 09:30:00', NULL, 1, '2026-12-24 09:30:00', '2026-12-24 09:30:00'),
  (5, '年度优质评论征集活动', '欢迎结合新闻事实分享有信息增量的观点，优秀评论将在个人中心积分明细中体现。', 'ACTIVITY', 'normal', 1, '2026-12-24 09:40:00', '2027-01-15 23:59:59', 1, '2026-12-24 09:40:00', '2026-12-24 09:40:00');

-- 22. 用户反馈
REPLACE INTO user_feedback
  (id, user_id, feedback_type, title, content, contact, status, reply_content, handled_by, reply_time, create_time, update_time)
VALUES
  (1, 5, 'SUGGESTION', '希望增加事件时间线导出', '事件详情页的信息较完整，希望研判报告可以导出 Markdown 文件。', 'user@news-event.local', 'replied', '已在 v1.4 事件研判报告中加入复制和导出功能。', 1, '2026-12-24 10:30:00', '2026-12-23 15:20:00', '2026-12-24 10:30:00'),
  (2, 4, 'CONTENT', '建议补充事件关联主体', '研判事件时需要快速识别相关国家、机构和人物立场。', 'analyst@news-event.local', 'replied', '事件详情页已增加关联主体板块，并支持在报告中引用。', 1, '2026-12-24 10:35:00', '2026-12-23 16:10:00', '2026-12-24 10:35:00'),
  (3, 2, 'BUG', '编辑器内图片下拉较长', '选择封面图时列表较长，建议后续支持搜索。', 'editor@news-event.local', 'processing', NULL, 1, NULL, '2026-12-24 08:45:00', '2026-12-24 09:15:00'),
  (4, 3, 'SUGGESTION', '审核意见支持模板', '希望常用审核意见可以一键填充，减少重复输入。', 'reviewer@news-event.local', 'pending', NULL, NULL, NULL, '2026-12-24 11:05:00', '2026-12-24 11:05:00');

-- 23. 数据字典
REPLACE INTO sys_dict
  (id, dict_type, dict_label, dict_value, theme_color, sort_order, status, remark, create_time, update_time)
VALUES
  (1, 'news_status', '已发布', 'published', '#2f855a', 1, 1, '公开可见', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (2, 'news_status', '待审核', 'pending', '#d97706', 2, 1, '等待审核编辑处理', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (3, 'news_status', '草稿', 'draft', '#64748b', 3, 1, '编辑未提交', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (4, 'news_status', '已驳回', 'rejected', '#dc2626', 4, 1, '退回编辑修改', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (5, 'news_status', '已下线', 'offline', '#475569', 5, 1, '前台不可见', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (6, 'comment_status', '待审核', 'pending', '#d97706', 1, 1, '新建评论默认状态', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (7, 'comment_status', '已通过', 'approved', '#2f855a', 2, 1, '前台公开展示', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (8, 'comment_status', '已驳回', 'rejected', '#dc2626', 3, 1, '仅提交者可见', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (9, 'feedback_status', '待处理', 'pending', '#d97706', 1, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (10, 'feedback_status', '处理中', 'processing', '#2563eb', 2, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (11, 'feedback_status', '已回复', 'replied', '#2f855a', 3, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (12, 'feedback_status', '已关闭', 'closed', '#64748b', 4, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (13, 'report_status', '待处理', 'pending', '#dc2626', 1, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (14, 'report_status', '处理中', 'processing', '#d97706', 2, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (15, 'report_status', '已处理', 'resolved', '#2f855a', 3, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (16, 'report_status', '不受理', 'rejected', '#64748b', 4, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (17, 'announcement_type', '通知', 'NOTICE', '#2563eb', 1, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (18, 'announcement_type', '维护', 'MAINTENANCE', '#d97706', 2, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (19, 'announcement_type', '活动', 'ACTIVITY', '#7c3aed', 3, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (20, 'announcement_type', '制度', 'POLICY', '#0f766e', 4, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (21, 'participant_type', '国家', 'country', '#c00000', 1, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (22, 'participant_type', '机构', 'org', '#1f4e79', 2, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (23, 'participant_type', '人物', 'person', '#7c3aed', 3, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (24, 'ai_task_type', 'AI 摘要', 'SUMMARY', '#2563eb', 1, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (25, 'ai_task_type', '要点提取', 'KEY_POINTS', '#0891b2', 2, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (26, 'ai_task_type', '分类标签推荐', 'RECOMMEND', '#7c3aed', 3, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (27, 'ai_task_type', '审核辅助', 'REVIEW_ASSIST', '#d97706', 4, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (28, 'ai_task_type', '研判报告', 'EVENT_REPORT', '#0f766e', 5, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (29, 'ai_task_type', '新闻问答', 'CHAT', '#c00000', 6, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (30, 'sensitive_level', '低风险', 'low', '#2f855a', 1, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (31, 'sensitive_level', '中风险', 'medium', '#d97706', 2, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (32, 'sensitive_level', '高风险', 'high', '#dc2626', 3, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (33, 'menu_type', '目录', 'DIR', '#64748b', 1, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (34, 'menu_type', '菜单', 'MENU', '#2563eb', 2, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (35, 'menu_type', '按钮', 'BUTTON', '#7c3aed', 3, 1, '', '2026-12-20 09:00:00', '2026-12-20 09:00:00');

-- 24. 新闻附件
REPLACE INTO news_attachment
  (id, news_id, file_name, file_url, file_type, file_size, uploader_id, create_time)
VALUES
  (1, 82, '中非光伏合作项目数据说明.txt', '/api/v14/attachments/1/download', 'text/plain', 2048, 2, '2026-12-18 09:15:00'),
  (2, 70, '中欧班列年度运行摘要.txt', '/api/v14/attachments/2/download', 'text/plain', 3584, 2, '2026-12-18 09:20:00'),
  (3, 64, '湿地保护关键指标表.csv', '/api/v14/attachments/3/download', 'text/csv', 4096, 2, '2026-12-18 09:25:00'),
  (4, 130, '全国算力枢纽布局说明.txt', '/api/v14/attachments/4/download', 'text/plain', 5120, 2, '2026-12-18 09:30:00');

-- 25. 搜索历史
REPLACE INTO search_history (id, user_id, keyword, result_count, create_time) VALUES
  (1, 5, '新能源', 8, '2026-12-22 09:10:00'),
  (2, 5, '中欧班列', 5, '2026-12-22 09:25:00'),
  (3, 5, '空间站', 4, '2026-12-22 09:40:00'),
  (4, 5, '湿地', 3, '2026-12-22 10:00:00'),
  (5, 4, '人工智能', 10, '2026-12-22 10:15:00'),
  (6, 4, '算力', 6, '2026-12-22 10:30:00'),
  (7, 4, '光伏', 5, '2026-12-22 10:45:00'),
  (8, 2, '县域商业', 2, '2026-12-22 11:00:00'),
  (9, 2, '机器人', 4, '2026-12-22 11:15:00'),
  (10, 5, '人工智能', 10, '2026-12-23 08:20:00'),
  (11, 4, '新能源', 8, '2026-12-23 08:40:00'),
  (12, 5, '中欧班列', 5, '2026-12-23 09:00:00');

-- 26. 事件关联主体
REPLACE INTO event_participant
  (id, event_id, participant_type, participant_name, role_desc, stance, avatar, sort_order, create_time)
VALUES
  (1, 1, 'country', '埃及', '苏伊士运河管理方', '关注运河收入与航运恢复，呼吁保障红海航道安全。', NULL, 1, '2026-12-20 10:00:00'),
  (2, 1, 'org', '联合国安理会', '决议协调机构', '通过第2722号决议，要求停止袭击商船。', NULL, 2, '2026-12-20 10:00:00'),
  (3, 1, 'org', '国际航运公会', '行业组织', '建议船公司根据保险和航线风险评估调整航程。', NULL, 3, '2026-12-20 10:00:00'),
  (4, 2, 'country', '中国', '主要消费与制造市场', '持续推进产业链供应链稳定和开放合作。', NULL, 1, '2026-12-20 10:05:00'),
  (5, 2, 'org', '美国半导体行业协会', '行业统计机构', '发布全球半导体销售和供应链数据。', NULL, 2, '2026-12-20 10:05:00'),
  (6, 2, 'org', '阿斯麦', '半导体设备企业', '在出口许可约束下调整区域收入预期。', NULL, 3, '2026-12-20 10:05:00'),
  (7, 4, 'org', '中国载人航天工程办公室', '空间站运营管理方', '发布年度在轨项目进展与应用计划。', NULL, 1, '2026-12-20 10:10:00'),
  (8, 4, 'org', '联合国外层空间事务厅', '国际合作机构', '推动空间科学数据共享和和平利用。', NULL, 2, '2026-12-20 10:10:00'),
  (9, 8, 'country', '中国', '人工智能与算力建设重点国家', '推进人工智能与实体经济深度融合。', NULL, 1, '2026-12-20 10:15:00'),
  (10, 8, 'org', '工业和信息化部', '产业主管部门', '推动智能工厂梯度培育和算力基础设施布局。', NULL, 2, '2026-12-20 10:15:00'),
  (11, 8, 'org', '国内主要算力企业', '基础设施提供方', '加快绿色数据中心和行业模型落地。', NULL, 3, '2026-12-20 10:15:00'),
  (12, 10, 'org', '国家林业和草原局', '湿地保护主管部门', '推进湿地保护修复和国家湿地公园建设。', NULL, 1, '2026-12-20 10:20:00'),
  (13, 10, 'org', '湿地保护科研机构', '技术支持机构', '开展生态监测、物种保护和科普教育。', NULL, 2, '2026-12-20 10:20:00'),
  (14, 25, 'country', '中国', '算力网络建设重点国家', '统筹算力与电力布局，推进全国一体化算力网。', NULL, 1, '2026-12-20 10:25:00'),
  (15, 25, 'org', '国家数据局', '数据要素主管部门', '推动数据基础设施和算力资源协同调度。', NULL, 2, '2026-12-20 10:25:00'),
  (16, 25, 'org', '国家能源局', '能源主管部门', '推动算力设施向绿色电力富集区布局。', NULL, 3, '2026-12-20 10:25:00');

-- 27. 数据备份记录
REPLACE INTO data_backup_record
  (id, backup_name, backup_path, file_size, status, operator_id, operation_log_id, remark, create_time, finish_time)
VALUES
  (1, 'news_event_20261222_020000.sql', '/app/backups/news_event_20261222_020000.sql', 8421376, 'success', 1, 1001, '每日例行备份，覆盖新闻、事件与用户数据。', '2026-12-22 02:00:00', '2026-12-22 02:02:13'),
  (2, 'news_event_20261223_020000.sql', '/app/backups/news_event_20261223_020000.sql', 8519680, 'success', 1, 1001, '每日例行备份，校验通过。', '2026-12-23 02:00:00', '2026-12-23 02:02:27'),
  (3, 'news_event_20261224_020000.sql', '/app/backups/news_event_20261224_020000.sql', 8617984, 'success', 1, 1002, '升级 v1.4 前自动备份。', '2026-12-24 02:00:00', '2026-12-24 02:02:41');

-- 28. 后台菜单（先目录、后子菜单）
REPLACE INTO sys_menu
  (id, parent_id, menu_code, menu_name, menu_path, menu_icon, menu_type, permission_code, sort_order, visible, status, create_time, update_time)
VALUES
  (1, NULL, 'dir_editorial', '内容采编', NULL, 'EditPen', 'DIR', 'menu:editorial', 1, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (2, NULL, 'dir_review_ops', '审核与运营', NULL, 'Checked', 'DIR', 'menu:review-ops', 2, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (3, NULL, 'dir_system', '系统管理', NULL, 'Setting', 'DIR', 'menu:system', 3, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (4, NULL, 'dir_analysis', '研判分析', NULL, 'DataAnalysis', 'DIR', 'menu:analysis', 4, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00');

REPLACE INTO sys_menu
  (id, parent_id, menu_code, menu_name, menu_path, menu_icon, menu_type, permission_code, sort_order, visible, status, create_time, update_time)
VALUES
  (101, 1, 'editor_workbench', '采编工作台', '/admin/editor', 'HomeFilled', 'MENU', 'news:write', 1, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (102, 1, 'editor_news', '新闻管理', '/admin/news', 'Document', 'MENU', 'news:write', 2, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (103, 1, 'editor_events', '事件管理', '/admin/events', 'Collection', 'MENU', 'event:manage', 3, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (201, 2, 'review_workbench', '审核工作台', '/admin/review', 'CircleCheck', 'MENU', 'review:write', 1, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (202, 2, 'operations_center', '运营管理', '/admin/operations', 'Bell', 'MENU', 'comment:moderate', 2, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (301, 3, 'admin_dashboard', '系统概览', '/admin/dashboard', 'Odometer', 'MENU', 'announcement:manage', 1, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (302, 3, 'admin_users', '用户管理', '/admin/users', 'User', 'MENU', 'permission:manage', 2, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (303, 3, 'admin_sources', '信源管理', '/admin/sources', 'Connection', 'MENU', 'dict:manage', 3, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (304, 3, 'admin_tags', '标签管理', '/admin/tags', 'PriceTag', 'MENU', 'dict:manage', 4, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (305, 3, 'admin_categories', '分类管理', '/admin/categories', 'Grid', 'MENU', 'dict:manage', 5, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (306, 3, 'admin_logs', '操作日志', '/admin/logs', 'Tickets', 'MENU', 'backup:manage', 6, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (307, 3, 'admin_access', '菜单与权限', '/admin/access', 'Lock', 'MENU', 'permission:manage', 7, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (308, 3, 'admin_ai_stats', 'AI 调用统计', '/admin/ai-stats', 'MagicStick', 'MENU', 'ai:stats', 8, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (401, 4, 'analyst_workbench', '研判工作台', '/admin/analytics', 'DataLine', 'MENU', 'analytics:read', 1, 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00');

-- 29. 角色菜单关联
REPLACE INTO sys_role_menu (id, role_id, menu_id, create_time) VALUES
  (1, 1, 2, '2026-12-20 09:10:00'), (2, 1, 202, '2026-12-20 09:10:00'),
  (3, 1, 3, '2026-12-20 09:10:00'), (4, 1, 301, '2026-12-20 09:10:00'),
  (5, 1, 302, '2026-12-20 09:10:00'), (6, 1, 303, '2026-12-20 09:10:00'),
  (7, 1, 304, '2026-12-20 09:10:00'), (8, 1, 305, '2026-12-20 09:10:00'),
  (9, 1, 306, '2026-12-20 09:10:00'), (10, 1, 307, '2026-12-20 09:10:00'),
  (11, 1, 308, '2026-12-20 09:10:00'),
  (12, 2, 1, '2026-12-20 09:10:00'), (13, 2, 101, '2026-12-20 09:10:00'),
  (14, 2, 102, '2026-12-20 09:10:00'), (15, 2, 103, '2026-12-20 09:10:00'),
  (16, 3, 2, '2026-12-20 09:10:00'), (17, 3, 201, '2026-12-20 09:10:00'),
  (18, 3, 202, '2026-12-20 09:10:00'),
  (19, 4, 4, '2026-12-20 09:10:00'), (20, 4, 401, '2026-12-20 09:10:00');

-- 30. 细粒度权限
REPLACE INTO sys_permission
  (id, permission_name, permission_code, module, http_method, api_pattern, description, status, create_time)
VALUES
  (1, '查看新闻', 'news:read', '新闻', 'GET', '/api/news/**', '读取公共及授权新闻列表与详情', 1, '2026-12-20 09:00:00'),
  (2, '编辑新闻', 'news:write', '新闻', 'POST/PUT', '/api/news/**', '新增、修改和提交稿件', 1, '2026-12-20 09:00:00'),
  (3, '删除新闻', 'news:delete', '新闻', 'DELETE', '/api/news/{id}', '删除草稿或驳回稿件并清理附件', 1, '2026-12-20 09:00:00'),
  (4, '管理附件', 'attachment:manage', '新闻', 'POST/DELETE', '/api/v14/news/{id}/attachments', '上传与删除新闻附件', 1, '2026-12-20 09:00:00'),
  (5, '查看版本', 'version:read', '新闻', 'GET', '/api/v14/news/{id}/versions', '查看新闻历史版本', 1, '2026-12-20 09:00:00'),
  (6, '回滚版本', 'version:rollback', '新闻', 'POST', '/api/v14/news/{id}/versions/{v}/rollback', '将稿件回滚至指定版本', 1, '2026-12-20 09:00:00'),
  (7, 'AI 摘要', 'ai:summary', 'AI', 'POST', '/api/ai/summary', '生成可编辑摘要', 1, '2026-12-20 09:00:00'),
  (8, 'AI 要点', 'ai:keypoints', 'AI', 'POST', '/api/ai/key-points', '提取三条要点', 1, '2026-12-20 09:00:00'),
  (9, 'AI 分类标签推荐', 'ai:recommend', 'AI', 'POST', '/api/ai/recommend', '推荐分类与标签', 1, '2026-12-20 09:00:00'),
  (10, '查看审核台', 'review:read', '审核', 'GET', '/api/review/**', '查看待审稿件与审核记录', 1, '2026-12-20 09:00:00'),
  (11, '执行审核', 'review:write', '审核', 'POST', '/api/review/**', '通过、驳回或下线稿件', 1, '2026-12-20 09:00:00'),
  (12, 'AI 审核辅助', 'ai:review', 'AI', 'POST', '/api/ai/review-assist', '生成审核建议面板', 1, '2026-12-20 09:00:00'),
  (13, '发表评论', 'comment:create', '互动', 'POST', '/api/v14/news/{id}/comments', '发表评论或回复', 1, '2026-12-20 09:00:00'),
  (14, '查看评论', 'comment:read', '互动', 'GET', '/api/v14/news/{id}/comments', '查看已审核评论', 1, '2026-12-20 09:00:00'),
  (15, '删除本人评论', 'comment:delete_own', '互动', 'DELETE', '/api/v14/comments/{id}', '删除本人评论或管理员处理', 1, '2026-12-20 09:00:00'),
  (16, '审核评论', 'comment:moderate', '互动', 'PUT', '/api/v14/comments/{id}/audit', '通过或驳回评论', 1, '2026-12-20 09:00:00'),
  (17, '点赞', 'like:toggle', '互动', 'POST', '/api/v14/likes/toggle', '新闻和评论点赞/取消', 1, '2026-12-20 09:00:00'),
  (18, '收藏事件', 'favorite:write', '互动', 'POST', '/api/favorites/**', '收藏或取消收藏事件', 1, '2026-12-20 09:00:00'),
  (19, '提交举报', 'report:create', '互动', 'POST', '/api/v14/reports', '举报新闻或评论', 1, '2026-12-20 09:00:00'),
  (20, '处理举报', 'report:handle', '互动', 'PUT', '/api/v14/reports/{id}/handle', '处理举报并通知举报人', 1, '2026-12-20 09:00:00'),
  (21, '提交反馈', 'feedback:create', '服务', 'POST', '/api/v14/feedback', '提交使用反馈', 1, '2026-12-20 09:00:00'),
  (22, '处理反馈', 'feedback:handle', '服务', 'PUT', '/api/v14/feedback/{id}/reply', '回复用户反馈', 1, '2026-12-20 09:00:00'),
  (23, '管理公告', 'announcement:manage', '内容', 'POST/PUT/DELETE', '/api/v14/announcements/**', '发布与维护系统公告', 1, '2026-12-20 09:00:00'),
  (24, '管理轮播', 'banner:manage', '内容', 'POST/PUT/DELETE', '/api/v14/banners/**', '配置首页轮播及排序', 1, '2026-12-20 09:00:00'),
  (25, '管理字典', 'dict:manage', '系统', 'POST/PUT/DELETE', '/api/v14/dicts/**', '维护数据字典', 1, '2026-12-20 09:00:00'),
  (26, '读取字典', 'dict:read', '系统', 'GET', '/api/v14/dicts/**', '读取下拉与标签字典', 1, '2026-12-20 09:00:00'),
  (27, '管理敏感词', 'sensitive:manage', '审核', 'POST/PUT/DELETE', '/api/v14/sensitive-words/**', '维护敏感词库', 1, '2026-12-20 09:00:00'),
  (28, '管理菜单', 'menu:manage', '权限', 'POST/PUT/DELETE', '/api/v14/menus/**', '维护后台菜单与角色菜单', 1, '2026-12-20 09:00:00'),
  (29, '管理权限', 'permission:manage', '权限', 'POST/PUT/DELETE', '/api/v14/permissions/**', '查看权限并分配角色权限', 1, '2026-12-20 09:00:00'),
  (30, '管理备份', 'backup:manage', '系统', 'GET/POST', '/api/v14/backups/**', '查看并触发数据备份记录', 1, '2026-12-20 09:00:00'),
  (31, 'AI 事件研判', 'ai:report', 'AI', 'POST', '/api/ai/event-report/{id}', '生成事件结构化研判报告', 1, '2026-12-20 09:00:00'),
  (32, '查看研判统计', 'analytics:read', '研判', 'GET', '/api/analytics/**', '访问研判数据大屏', 1, '2026-12-20 09:00:00'),
  (33, '查看 AI 统计', 'ai:stats', 'AI', 'GET', '/api/ai/stats', '查看 AI 任务调用统计', 1, '2026-12-20 09:00:00'),
  (34, '使用 AI 问答', 'chat:use', 'AI', 'POST', '/api/ai/chat/**', '使用新闻问答助手', 1, '2026-12-20 09:00:00'),
  (35, '记录搜索历史', 'search:history', '检索', 'GET/POST', '/api/v14/search-history/**', '查看、记录和清空搜索历史', 1, '2026-12-20 09:00:00'),
  (36, '查看积分', 'points:read', '互动', 'GET', '/api/v14/points/**', '查看个人积分与明细', 1, '2026-12-20 09:00:00'),
  (37, '管理事件', 'event:manage', '事件', 'POST/PUT/DELETE', '/api/events/**', '维护事件、时间线和主体', 1, '2026-12-20 09:00:00'),
  (38, '查看公告', 'announcement:read', '内容', 'GET', '/api/v14/announcements/**', '读取系统公告', 1, '2026-12-20 09:00:00'),
  (39, '下载附件', 'attachment:download', '新闻', 'GET', '/api/v14/attachments/{id}/download', '下载公开新闻附件', 1, '2026-12-20 09:00:00'),
  (40, '查看事件资料', 'event:read', '事件', 'GET', '/api/v14/events/**', '查看事件时间线与关联主体', 1, '2026-12-20 09:00:00');

-- 31. 角色权限关联（按权限编码分配，可重复执行）
DELETE FROM sys_role_permission;
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p
WHERE
  (r.role_code = 'ADMIN' AND p.permission_code IN (
    'news:read','version:read','comment:read','comment:moderate','report:handle','feedback:handle',
    'announcement:manage','announcement:read','banner:manage','dict:manage','dict:read',
    'sensitive:manage','menu:manage','permission:manage','backup:manage','ai:stats',
    'chat:use','search:history','points:read','attachment:download','event:read')
  ) OR
  (r.role_code = 'EDITOR' AND p.permission_code IN (
    'news:read','news:write','news:delete','attachment:manage','attachment:download',
    'version:read','version:rollback','ai:summary','ai:keypoints','ai:recommend',
    'comment:create','comment:read','comment:delete_own','like:toggle','report:create',
    'feedback:create','dict:read','chat:use','search:history','points:read',
    'announcement:read','event:manage','event:read')
  ) OR
  (r.role_code = 'REVIEWER' AND p.permission_code IN (
    'news:read','attachment:download','version:read','review:read','review:write','ai:review',
    'comment:create','comment:read','comment:delete_own','comment:moderate','like:toggle',
    'report:create','report:handle','feedback:create','dict:read','sensitive:manage',
    'chat:use','search:history','points:read','announcement:read','event:read')
  ) OR
  (r.role_code = 'ANALYST' AND p.permission_code IN (
    'news:read','attachment:download','comment:create','comment:read','comment:delete_own',
    'like:toggle','favorite:write','report:create','feedback:create','dict:read',
    'ai:report','analytics:read','chat:use','search:history','points:read',
    'announcement:read','event:read')
  ) OR
  (r.role_code = 'USER' AND p.permission_code IN (
    'news:read','attachment:download','comment:create','comment:read','comment:delete_own',
    'like:toggle','favorite:write','report:create','feedback:create','dict:read',
    'chat:use','search:history','points:read','announcement:read','event:read')
  );

-- 32. 新闻版本历史
REPLACE INTO news_version
  (id, news_id, version_no, title, summary, key_points, content, category_id, status, change_note, editor_id, create_time)
VALUES
  (1, 82, 1, '中国“非洲光带”向圣多美和普林西比提供3100套户用光伏', '项目以户用光伏改善当地用电条件，并配套运维培训。', '3100套户用光伏\n覆盖社区与公共机构\n强调本地运维能力建设', '项目以户用光伏改善当地用电条件，并配套运维培训。', 2, 'draft', '首次保存稿件版本', 2, '2026-12-16 09:00:00'),
  (2, 82, 2, '中国“非洲光带”向圣多美和普林西比提供3100套户用光伏', '补充项目规模、合作方式和后续运维安排，完善公开信息核验。', '3100套户用光伏\n清洁电力改善民生\n培训与维护保障长期运行', '补充项目规模、合作方式和后续运维安排，完善公开信息核验。', 2, 'pending', '补充数据来源与民生影响', 2, '2026-12-17 10:00:00'),
  (3, 70, 1, '中欧班列2025年开行20022列，对共建“一带一路”国家进出口占比提升', '2025年中欧班列保持稳定运行，通道能力与产业联动进一步增强。', '开行规模保持稳定\n重点口岸效率提升\n服务产业链供应链', '2025年中欧班列保持稳定运行，通道能力与产业联动进一步增强。', 1, 'pending', '提交审核前版本', 2, '2026-12-18 09:00:00'),
  (4, 128, 1, '3.5万余家基础级智能工厂，关键工序数控化率68.6%', '制造业数字化转型从示范走向梯度培育，关键指标持续改善。', '关键工序数控化率68.6%\n智能工厂形成梯度体系\n中小企业仍需降低改造门槛', '制造业数字化转型从示范走向梯度培育，关键指标持续改善。', 4, 'pending', '补充智能工厂梯度数据', 2, '2026-12-19 09:00:00');

-- 33. 敏感词（演示用无害样例）
REPLACE INTO sensitive_word (id, word, category, level, replacement, status, create_by, create_time, update_time) VALUES
  (1, '测试敏感词', 'demo', 'medium', '测试示例词', 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (2, '违禁示例词', 'demo', 'high', '合规示例词', 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (3, '不实传言样例', 'demo', 'high', '待核实信息', 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (4, '不当用语样例', 'demo', 'medium', '文明表达', 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (5, '夸张标题样例', 'demo', 'low', '准确标题', 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00'),
  (6, '无来源断言样例', 'demo', 'medium', '请补充来源', 1, 1, '2026-12-20 09:00:00', '2026-12-20 09:00:00');

-- 34. 用户积分与 35. 积分记录（余额与明细保持一致）
REPLACE INTO user_points (id, user_id, total_points, level, create_time, update_time) VALUES
  (1, 1, 120, '核心成员', '2026-12-20 09:00:00', '2026-12-24 09:00:00'),
  (2, 2, 98, '资深读者', '2026-12-20 09:00:00', '2026-12-24 09:00:00'),
  (3, 3, 89, '资深读者', '2026-12-20 09:00:00', '2026-12-24 09:00:00'),
  (4, 4, 138, '核心成员', '2026-12-20 09:00:00', '2026-12-24 09:00:00'),
  (5, 5, 55, '活跃读者', '2026-12-20 09:00:00', '2026-12-24 09:00:00');

REPLACE INTO points_record
  (id, user_id, change_points, reason_type, reason_desc, biz_type, biz_id, balance_after, create_time)
VALUES
  (1, 1, 120, 'ADMIN调整', '初始化管理员积分账户', 'POINTS', 1, 120, '2026-12-20 09:00:00'),
  (2, 2, 90, 'ADMIN调整', '初始化编辑积分账户', 'POINTS', 2, 90, '2026-12-20 09:00:00'),
  (3, 2, 5, 'LOGIN', '每日登录奖励', 'LOGIN', NULL, 95, '2026-12-24 08:01:00'),
  (4, 2, 3, 'COMMENT', '发表优质评论', 'NEWS', 82, 98, '2026-12-24 08:15:00'),
  (5, 3, 80, 'ADMIN调整', '初始化审核编辑积分账户', 'POINTS', 3, 80, '2026-12-20 09:00:00'),
  (6, 3, 5, 'LOGIN', '每日登录奖励', 'LOGIN', NULL, 85, '2026-12-24 08:02:00'),
  (7, 3, 1, 'LIKE', '点赞新闻', 'NEWS', 82, 86, '2026-12-24 08:18:00'),
  (8, 3, 3, 'COMMENT', '发表评论', 'NEWS', 84, 89, '2026-12-24 08:22:00'),
  (9, 4, 126, 'ADMIN调整', '初始化研判分析员积分账户', 'POINTS', 4, 126, '2026-12-20 09:00:00'),
  (10, 4, 5, 'LOGIN', '每日登录奖励', 'LOGIN', NULL, 131, '2026-12-24 08:03:00'),
  (11, 4, 1, 'LIKE', '点赞评论', 'COMMENT', 1, 132, '2026-12-24 08:26:00'),
  (12, 4, 2, 'FAVORITE', '收藏事件', 'EVENT', 4, 134, '2026-12-24 08:30:00'),
  (13, 4, 1, 'LIKE', '点赞新闻', 'NEWS', 120, 135, '2026-12-24 08:34:00'),
  (14, 4, 3, 'COMMENT', '发表评论', 'NEWS', 70, 138, '2026-12-24 08:38:00'),
  (15, 5, 31, 'ADMIN调整', '初始化普通用户积分账户', 'POINTS', 5, 31, '2026-12-20 09:00:00'),
  (16, 5, 5, 'LOGIN', '每日登录奖励', 'LOGIN', NULL, 36, '2026-12-24 08:04:00'),
  (17, 5, 3, 'COMMENT', '发表评论', 'NEWS', 82, 39, '2026-12-24 08:42:00'),
  (18, 5, 3, 'COMMENT', '发表回复', 'COMMENT', 1, 42, '2026-12-24 08:46:00'),
  (19, 5, 3, 'COMMENT', '发表评论', 'NEWS', 120, 45, '2026-12-24 08:50:00'),
  (20, 5, 1, 'LIKE', '点赞评论', 'COMMENT', 5, 46, '2026-12-24 08:54:00'),
  (21, 5, 1, 'LIKE', '点赞新闻', 'NEWS', 87, 47, '2026-12-24 08:58:00'),
  (22, 5, 2, 'FAVORITE', '收藏事件', 'EVENT', 10, 49, '2026-12-24 09:02:00'),
  (23, 5, 2, 'FAVORITE', '收藏事件', 'EVENT', 25, 51, '2026-12-24 09:06:00'),
  (24, 5, 2, 'FAVORITE', '收藏事件', 'EVENT', 4, 53, '2026-12-24 09:10:00'),
  (25, 5, 2, 'FAVORITE', '收藏事件', 'EVENT', 8, 55, '2026-12-24 09:14:00');

-- 36. 举报记录
REPLACE INTO report_record
  (id, reporter_id, target_type, target_id, reason_type, description, status, handler_id, handle_result, handle_time, create_time, update_time)
VALUES
  (1, 5, 'COMMENT', 14, 'ABUSE', '演示举报：该评论被标记为不适宜公开展示。', 'resolved', 3, '经复核，该评论维持驳回状态，不向前台展示。', '2026-12-23 10:30:00', '2026-12-23 09:30:00', '2026-12-23 10:30:00'),
  (2, 4, 'NEWS', 128, 'FALSE', '希望核对智能工厂关键指标的统计口径。', 'processing', 3, NULL, NULL, '2026-12-24 08:10:00', '2026-12-24 08:30:00'),
  (3, 5, 'NEWS', 87, 'OTHER', '建议补充县域商业网点改造的后续跟踪信息。', 'pending', NULL, NULL, NULL, '2026-12-24 09:05:00', '2026-12-24 09:05:00');

-- 37. 首页轮播图配置（当前 8 条）
REPLACE INTO carousel_banner
  (id, news_id, title, subtitle, image_url, source_name, sort_order, status, start_time, end_time, create_by, create_time, update_time)
VALUES
  (1, 82, '中国“非洲光带”向圣多美和普林西比提供3100套户用光伏', '清洁能源合作改善社区用电，带动当地运维能力建设。', '/images/demo/news-097.webp', '外交部公开信息', 1, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (2, 87, '县乡消费增速4.6%跑赢城区，县域商业三年行动补网点', '县域商业体系持续完善，冷链、配送与售后服务加快下沉。', '/images/demo/news-163.webp', '经济日报', 2, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (3, 70, '中欧班列2025年开行20022列，对共建“一带一路”国家进出口占比提升', '通道能力与产业联动进一步增强，重点口岸保持高效运行。', '/images/demo/news-007.webp', '中国新闻网', 3, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (4, 120, '京津冀铁路、高速路里程均破1.1万公里，所有地级市通高铁', '轨道上的京津冀加快形成，区域通勤与产业协作更紧密。', '/images/demo/news-022.webp', '新华社', 4, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (5, 64, '全国湿地面积稳定在5635万公顷，国家湿地公园已达903处', '湿地保护修复持续推进，生态空间质量稳步提升。', '/images/demo/news-086.webp', '国家林草局公开信息', 5, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (6, 130, '八大枢纽智算规模占全国超八成，“东数西算”把算力建到绿电旁', '算力网络从布局建设转向运营协同，绿色电力成为关键变量。', '/images/demo/news-101.webp', '中国新闻网', 6, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (7, 49, '全国算力网扩容：1373万标准机架支撑159万PFlops智能算力', '算力基础设施加快扩容，行业模型与智能应用同步落地。', '/images/demo/news-023.webp', '经济日报', 7, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00'),
  (8, 20, '中国空间站年度报告：265项在轨项目覆盖生命科学与微重力', '空间站常态化运营稳步推进，在轨实验持续产出新成果。', '/images/demo/news-019.webp', '中国载人航天工程办公室', 8, 1, '2026-12-20 00:00:00', '2027-03-31 23:59:59', 1, '2026-12-24 09:00:00', '2026-12-24 09:00:00');

-- 38. AI 任务记录（用于后台调用统计）
REPLACE INTO ai_task_record
  (id, user_id, task_type, provider, model, mode, success, duration_ms, prompt_tokens, completion_tokens, request_summary, response_summary, error_message, create_time)
VALUES
  (1, 2, 'SUMMARY', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 38, 420, 86, '生成新闻摘要', '已生成一段可编辑摘要', NULL, '2026-12-23 09:00:00'),
  (2, 2, 'KEY_POINTS', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 31, 510, 102, '提取三条要点', '已提取三条要点', NULL, '2026-12-23 09:05:00'),
  (3, 2, 'RECOMMEND', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 45, 360, 74, '推荐分类与标签', '推荐经济分类与三个标签', NULL, '2026-12-23 09:12:00'),
  (4, 3, 'REVIEW_ASSIST', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 52, 680, 118, '审核辅助建议', '低风险，建议核对来源后通过', NULL, '2026-12-23 10:00:00'),
  (5, 4, 'EVENT_REPORT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 86, 1240, 286, '生成事件研判报告', '已生成五段式研判报告', NULL, '2026-12-23 11:00:00'),
  (6, 5, 'CHAT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 64, 520, 148, '最近有哪些新能源新闻', '返回四条相关新闻及引用', NULL, '2026-12-23 12:00:00'),
  (7, 5, 'CHAT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 58, 450, 132, '算力枢纽有什么最新进展', '返回算力相关新闻与热度条形图', NULL, '2026-12-23 12:05:00'),
  (8, NULL, 'CHAT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 62, 510, 140, '游客询问中欧班列', '返回中欧班列新闻引用', NULL, '2026-12-23 12:10:00'),
  (9, 4, 'EVENT_REPORT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 0, 210, 980, 0, '生成事件研判报告', '', '演示：本次请求模拟重试前失败', '2026-12-23 13:00:00'),
  (10, 2, 'SUMMARY', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 41, 460, 92, '重新生成摘要', '已生成摘要', NULL, '2026-12-24 09:00:00'),
  (11, 2, 'RECOMMEND', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 47, 390, 81, '推荐标签', '已推荐标签', NULL, '2026-12-24 09:10:00'),
  (12, 3, 'REVIEW_ASSIST', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 55, 700, 123, '审核辅助建议', '中等风险，建议补充来源', NULL, '2026-12-24 09:20:00'),
  (13, 4, 'EVENT_REPORT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 91, 1360, 302, '生成事件研判报告', '已生成报告', NULL, '2026-12-24 09:30:00'),
  (14, 5, 'CHAT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 61, 540, 156, '县域商业有什么新闻', '返回相关新闻', NULL, '2026-12-24 10:00:00'),
  (15, 5, 'CHAT', 'local-rule-engine', 'local-v1', 'LOCAL_FALLBACK', 1, 66, 580, 168, '湿地保护进展', '返回湿地保护新闻', NULL, '2026-12-24 10:10:00');

-- 39. AI 问答会话与 40. 消息
REPLACE INTO ai_chat_session (id, user_id, title, mode, message_count, last_message_time, create_time, update_time) VALUES
  (1, 5, '新能源与绿色转型', 'LOCAL_FALLBACK', 4, '2026-12-23 12:04:00', '2026-12-23 12:00:00', '2026-12-23 12:04:00'),
  (2, 5, '算力枢纽最新进展', 'LOCAL_FALLBACK', 4, '2026-12-23 12:08:00', '2026-12-23 12:05:00', '2026-12-23 12:08:00'),
  (3, 4, '中欧班列研判资料', 'LOCAL_FALLBACK', 2, '2026-12-23 13:10:00', '2026-12-23 13:10:00', '2026-12-23 13:10:00');

REPLACE INTO ai_chat_message
  (id, session_id, user_id, role, content, citations_json, chart_json, feedback, mode, create_time)
VALUES
  (1, 1, 5, 'user', '最近有哪些新能源相关新闻？', NULL, NULL, 0, 'LOCAL_FALLBACK', '2026-12-23 12:00:00'),
  (2, 1, 5, 'assistant', '我检索到站内已发布的 3 条新能源相关新闻。可以重点关注新能源汽车产销规模、绿色低碳转型和光伏国际合作。回答仅依据站内新闻整理，请结合原文核实。', '[{"id":86,"title":"新能源汽车年产1662.6万辆，国内新车销量占比过半","coverImage":"/images/demo/news-099.webp","sourceName":"中国新闻网"},{"id":81,"title":"中国宣布2035年温室气体净排放较峰值下降7%-10%，COP30传递积极信号","coverImage":"/images/demo/news-002.webp","sourceName":"新华社"},{"id":82,"title":"中国“非洲光带”向圣多美和普林西比提供3100套户用光伏","coverImage":"/images/demo/news-097.webp","sourceName":"外交部公开信息"}]', NULL, 1, 'LOCAL_FALLBACK', '2026-12-23 12:00:03'),
  (3, 1, 5, 'user', '给我看看热度排行', NULL, NULL, 0, 'LOCAL_FALLBACK', '2026-12-23 12:04:00'),
  (4, 1, 5, 'assistant', '下面是当前已发布新闻阅读量 Top 5，可作为选题热度的参考。', '[]', '[{"name":"新能源汽车年产1662.6万辆","value":9820},{"name":"全国算力网扩容","value":8760},{"name":"县域商业三年行动","value":7630},{"name":"中欧班列开行20022列","value":6910},{"name":"湿地面积稳定在5635万公顷","value":6240}]', 0, 'LOCAL_FALLBACK', '2026-12-23 12:04:03'),
  (5, 2, 5, 'user', '算力枢纽有什么最新进展？', NULL, NULL, 0, 'LOCAL_FALLBACK', '2026-12-23 12:05:00'),
  (6, 2, 5, 'assistant', '站内关于算力枢纽的最新报道集中在“东数西算”八大枢纽：全国智算规模达到159万PFlops，八大枢纽占比超过八成，绿色电力与算力协同成为下一阶段重点。', '[{"id":130,"title":"八大枢纽智算规模占全国超八成，“东数西算”把算力建到绿电旁","coverImage":"/images/demo/news-101.webp","sourceName":"中国新闻网"},{"id":49,"title":"全国算力网扩容：1373万标准机架支撑159万PFlops智能算力","coverImage":"/images/demo/news-023.webp","sourceName":"经济日报"}]', NULL, 0, 'LOCAL_FALLBACK', '2026-12-23 12:05:04'),
  (7, 2, 5, 'assistant', '补充热度对比：全国算力网扩容与东数西算均进入近期阅读量前列。', '[]', '[{"name":"全国算力网扩容","value":8760},{"name":"东数西算八大枢纽","value":8240},{"name":"智能工厂梯度","value":7180}]', -1, 'LOCAL_FALLBACK', '2026-12-23 12:08:00'),
  (8, 3, 4, 'user', '中欧班列的最新数据是什么？', NULL, NULL, 0, 'LOCAL_FALLBACK', '2026-12-23 13:10:00'),
  (9, 3, 4, 'assistant', '根据站内已发布新闻，2025年中欧班列开行20022列，重点口岸保持高效运行，对共建“一带一路”国家进出口占比提升。该数据可用于后续研判，建议核对原文与统计口径。', '[{"id":70,"title":"中欧班列2025年开行20022列，对共建“一带一路”国家进出口占比提升","coverImage":"/images/demo/news-007.webp","sourceName":"中国新闻网"}]', NULL, 1, 'LOCAL_FALLBACK', '2026-12-23 13:10:04');

-- 保证 user_points 总分与最新一条 points_record 余额一致（可重复执行）。
UPDATE user_points up
JOIN (
  SELECT user_id, balance_after,
         ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY create_time DESC, id DESC) AS rn
  FROM points_record
) latest ON latest.user_id = up.user_id AND latest.rn = 1
SET up.total_points = latest.balance_after,
    up.level = CASE
      WHEN latest.balance_after >= 150 THEN '领军用户'
      WHEN latest.balance_after >= 100 THEN '核心成员'
      WHEN latest.balance_after >= 60 THEN '资深读者'
      WHEN latest.balance_after >= 30 THEN '活跃读者'
      ELSE '新锐读者'
    END;
