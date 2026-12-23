-- ============================================================
-- 国际新闻事件管理系统 - 初始化数据（可重复执行）
-- 所有测试账号密码均为 123456，MD5 摘要：e10adc3949ba59abbe56e057f20f883e
-- 说明：使用固定主键和 ON DUPLICATE KEY UPDATE id = id，
--       重复执行时不会修改已存在的数据，也不会新增重复记录。
-- ============================================================

SET NAMES utf8mb4;

USE news_event;

-- 1. 角色（5 个）
INSERT INTO sys_role (id, role_code, role_name) VALUES
(1, 'ADMIN',    '系统管理员'),
(2, 'EDITOR',   '新闻编辑'),
(3, 'REVIEWER', '审核编辑'),
(4, 'ANALYST',  '研判分析员'),
(5, 'USER',     '普通用户')
ON DUPLICATE KEY UPDATE id = id;

-- 2. 测试账号（5 个），密码统一 123456
INSERT INTO sys_user (id, username, password, real_name, role_id, status) VALUES
(1, 'admin',    MD5('123456'), '系统管理员', 1, 1),
(2, 'editor',   MD5('123456'), '新闻编辑',   2, 1),
(3, 'reviewer', MD5('123456'), '审核编辑',   3, 1),
(4, 'analyst',  MD5('123456'), '研判分析员', 4, 1),
(5, 'user',     MD5('123456'), '普通用户',   5, 1)
ON DUPLICATE KEY UPDATE id = id;

-- 3. 信源（5 个）
INSERT INTO news_source (id, source_name, source_type, homepage, trust_level, status) VALUES
(1, '央视网',     'official', 'https://www.cctv.com',        'high',   1),
(2, '新华社',     'official', 'https://www.news.cn',         'high',   1),
(3, '路透社',     'agency',   'https://www.reuters.com',     'high',   1),
(4, 'BBC',        'media',    'https://www.bbc.com',         'watch',  1),
(5, '半岛电视台', 'media',    'https://www.aljazeera.com',   'watch',  1)
ON DUPLICATE KEY UPDATE id = id;

-- 4. 标签（5 个）
INSERT INTO tag (id, tag_name, tag_type, status) VALUES
(1, '地缘政治', 'topic', 1),
(2, '经济贸易', 'topic', 1),
(3, '科技',     'topic', 1),
(4, '能源',     'topic', 1),
(5, '人道主义', 'topic', 1)
ON DUPLICATE KEY UPDATE id = id;

-- 5. 事件（3 个）
INSERT INTO event (id, event_name, event_type, region, start_time, end_time, focus_level, status) VALUES
(1, '红海航运安全局势',   '安全', '中东', '2024-01-01 00:00:00', NULL, 'high',   'tracking'),
(2, '全球芯片供应链调整', '经济', '全球', '2024-03-01 00:00:00', NULL, 'watch',  'tracking'),
(3, '欧洲能源转型进程',   '能源', '欧洲', '2024-02-01 00:00:00', NULL, 'normal', 'tracking')
ON DUPLICATE KEY UPDATE id = id;

-- 6. 样例新闻（12 条）
INSERT INTO news (id, title, summary, source_id, source_url, publish_time, event_id, region, status, reviewer_id, create_by) VALUES
(1,  '红海航线安全风险上升 多家航运公司调整路线', '多家国际航运公司宣布绕行好望角，红海航线保费明显上涨。', 1, 'https://example.com/news/1',  '2024-01-15 09:00:00', 1, '中东', 'published', 3, 2),
(2,  '红海危机推动亚欧供应链重新评估',           '分析人士认为，绕行将增加运输时间和成本，推动企业重新评估库存策略。', 3, 'https://example.com/news/2',  '2024-01-18 10:30:00', 1, '中东', 'published', 3, 2),
(3,  '多国呼吁保障红海航道安全',                 '联合国及多国政府呼吁各方保持克制，保障民用航运安全。',             2, 'https://example.com/news/3',  '2024-01-20 14:00:00', 1, '中东', 'published', 3, 2),
(4,  '全球芯片供应链进入调整期',                 '主要经济体加大本土芯片制造投入，供应链区域化趋势明显。',           3, 'https://example.com/news/4',  '2024-03-05 08:00:00', 2, '全球', 'published', 3, 2),
(5,  '芯片设备出口管制影响持续显现',             '部分设备厂商下调预期，行业关注后续政策变化。',                     4, 'https://example.com/news/5',  '2024-03-10 11:00:00', 2, '全球', 'published', 3, 2),
(6,  '欧洲能源转型加速 可再生能源占比提升',       '欧盟数据显示可再生能源发电占比继续上升。',                         5, 'https://example.com/news/6',  '2024-02-12 09:30:00', 3, '欧洲', 'published', 3, 2),
(7,  '欧洲多国推进电网改造计划',                 '电网投资成为能源转型的关键瓶颈。',                                 3, 'https://example.com/news/7',  '2024-02-20 16:00:00', 3, '欧洲', 'pending',   NULL, 2),
(8,  '红海航运保险成本上升引发关注',             '保险机构上调风险评估，部分航线保费翻倍。',                         1, 'https://example.com/news/8',  '2024-01-22 09:00:00', 1, '中东', 'pending',   NULL, 2),
(9,  '芯片设计企业加大研发投入',                 '多家芯片设计企业公布研发计划。',                                   4, 'https://example.com/news/9',  '2024-03-12 10:00:00', 2, '全球', 'draft',     NULL, 2),
(10, '欧洲能源价格波动影响工业成本',             '能源价格波动对制造业成本形成压力。',                               5, 'https://example.com/news/10', '2024-02-25 13:00:00', 3, '欧洲', 'draft',     NULL, 2),
(11, '红海航线恢复时间仍不确定',                 '航运公司表示将根据安全形势动态调整。',                             3, 'https://example.com/news/11', '2024-01-25 15:00:00', 1, '中东', 'rejected',  3, 2),
(12, '全球芯片供应链区域化趋势明显',             '多国推动本土化生产。',                                             4, 'https://example.com/news/12', '2024-03-15 09:00:00', 2, '全球', 'offline',   3, 2)
ON DUPLICATE KEY UPDATE id = id;

-- 7. 新闻-标签关联
INSERT INTO news_tag (news_id, tag_id) VALUES
(1, 1), (1, 2),
(2, 2),
(3, 1), (3, 5),
(4, 2), (4, 3),
(5, 3),
(6, 4),
(7, 4),
(8, 1), (8, 2),
(9, 3),
(10, 4),
(11, 1),
(12, 3)
ON DUPLICATE KEY UPDATE news_id = news_id;
