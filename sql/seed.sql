-- ============================================================
-- 国际新闻事件管理系统 - 初始化数据（可重复执行）
-- 所有测试账号密码均为 123456，MD5 摘要：e10adc3949ba59abbe56e057f20f883e
-- 说明：使用固定主键和 ON DUPLICATE KEY UPDATE，重复执行不会新增重复数据。
-- 新扩充数据使用 new primary key 区间：事件 4-10、新闻 14-68、
-- 信源 6-12、标签 6-15、审核记录/收藏/日志 1001+。
-- source_url 使用信源主页 + #demo-news-<id> 作为演示数据定位片段，
-- 不代表具体文章链接；详见仓库 README 中的数据说明。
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

-- 3. 信源（12 个）
INSERT INTO news_source (id, source_name, source_type, homepage, trust_level, status) VALUES
(1, '央视网', 'official', 'https://www.cctv.com', 'high', 1),
(2, '新华社', 'official', 'https://www.news.cn', 'high', 1),
(3, '路透社', 'agency', 'https://www.reuters.com', 'high', 1),
(4, 'BBC', 'media', 'https://www.bbc.com', 'watch', 1),
(5, '半岛电视台', 'media', 'https://www.aljazeera.com', 'watch', 1),
(6, '联合国新闻', 'official', 'https://news.un.org', 'high', 1),
(7, '世界银行', 'official', 'https://www.worldbank.org', 'high', 1),
(8, '国际能源署', 'official', 'https://www.iea.org', 'watch', 1),
(9, '世界气象组织', 'official', 'https://wmo.int', 'high', 1),
(10, '美联社', 'agency', 'https://apnews.com', 'high', 1),
(11, '法新社', 'agency', 'https://www.afp.com', 'watch', 1),
(12, '欧盟委员会', 'official', 'https://commission.europa.eu', 'normal', 1)
ON DUPLICATE KEY UPDATE id = id;

-- 4. 标签（15 个）
INSERT INTO tag (id, tag_name, tag_type, status) VALUES
(1, '地缘政治', 'topic', 1),
(2, '经济贸易', 'topic', 1),
(3, '科技', 'topic', 1),
(4, '能源', 'topic', 1),
(5, '人道主义', 'topic', 1),
(6, '中东', 'region', 1),
(7, '欧洲', 'region', 1),
(8, '亚太', 'region', 1),
(9, '美洲', 'region', 1),
(10, '全球', 'region', 1),
(11, '联合国', 'organization', 1),
(12, '欧盟', 'organization', 1),
(13, '供应链', 'topic', 1),
(14, '气候', 'topic', 1),
(15, '安全', 'topic', 1)
ON DUPLICATE KEY UPDATE id = id;

-- 5. 事件（10 个，新事件为 4-10）
INSERT INTO event (id, event_name, event_type, region, description, latest_progress, start_time, end_time, focus_level, status) VALUES
(1, '红海航运安全局势', '安全', '中东', '红海及周边海域航运安全风险上升，多家国际航运企业调整航线并重新评估保险与运力安排，相关变化对亚欧供应链和能源运输成本产生影响。', '近期多国加强海上护航与航运安全协调，部分航运公司延长绕行安排，市场持续关注航线恢复时间。', '2024-01-01 00:00:00', NULL, 'high', 'tracking'),
(2, '全球芯片供应链调整', '经济', '全球', '主要经济体加大本土芯片制造和研发投入，芯片设计、设备、材料等环节的供应链布局出现区域化调整，产业政策与出口管制成为影响供需的重要因素。', '多家芯片企业公布扩产和研发计划，行业机构关注设备交付周期、库存水平及关键材料供应变化。', '2024-03-01 00:00:00', NULL, 'watch', 'tracking'),
(3, '欧洲能源转型进程', '能源', '欧洲', '欧洲持续推进可再生能源部署、电网改造和能源结构调整，能源价格波动、基础设施更新与成员国政策差异给转型节奏带来不确定性。', '欧洲多国加快电网互联和储能项目审批，可再生能源发电占比继续提升，冬季能源保供仍是政策重点。', '2024-02-01 00:00:00', NULL, 'normal', 'tracking'),
(4, '亚太海上通道安全合作', '安全', '亚太', '亚太地区围绕重要海上通道的航行安全和应急协作加强沟通，相关议题涉及航运秩序、海上搜救、港口基础设施和地区安全合作。', '近期地区多国开展海上安全对话，讨论信息共享和应急响应机制，部分港口提升安保与物流调度能力。', DATE_SUB(NOW(), INTERVAL 70 DAY), NULL, 'watch', 'tracking'),
(5, '全球极端天气与气候应对', '气候', '全球', '全球多地出现极端高温、强降雨、干旱和热带气旋等天气事件，粮食生产、基础设施、保险和公共卫生系统面临压力，气候适应与减灾合作受到关注。', '多国气象机构发布季节预测和灾害预警，国际组织呼吁加强早期预警、基础设施韧性和气候融资支持。', DATE_SUB(NOW(), INTERVAL 65 DAY), NULL, 'high', 'tracking'),
(6, '加沙人道主义救援协调', '人道主义', '中东', '加沙地区人道主义救援需求持续，医疗、饮水、食品和临时安置物资供应紧张，国际机构与多国政府围绕救援通道和物资分发开展协调。', '联合国及人道伙伴继续呼吁扩大安全救援通道，并强调保护平民和民用基础设施的重要性。', DATE_SUB(NOW(), INTERVAL 60 DAY), NULL, 'high', 'tracking'),
(7, '美洲新能源产业链重构', '能源', '美洲', '美洲地区围绕新能源汽车、电池、光伏和储能产业加大投资，矿产供应、制造本地化与贸易规则调整推动区域产业链重新布局。', '多国推出产业激励和供应链审查措施，企业加快电池材料与关键矿产项目的投资决策。', DATE_SUB(NOW(), INTERVAL 58 DAY), NULL, 'watch', 'tracking'),
(8, '欧洲数据治理与人工智能监管', '科技', '欧洲', '欧洲围绕数据共享、平台责任和人工智能应用推进监管框架落地，企业需要适应透明度、风险评估和合规审计等要求。', '监管机构发布人工智能治理实施指引，行业关注高风险场景的分类标准与跨境数据流动规则。', DATE_SUB(NOW(), INTERVAL 55 DAY), NULL, 'watch', 'tracking'),
(9, '亚太供应链与贸易韧性', '经济', '亚太', '亚太地区在电子、汽车、纺织和农产品等领域强化供应链韧性，企业通过多元采购、区域合作和物流通道建设降低外部冲击影响。', '区域贸易协定和产业合作项目持续推进，企业关注航运成本、关税政策及关键零部件供应稳定性。', DATE_SUB(NOW(), INTERVAL 50 DAY), NULL, 'normal', 'tracking'),
(10, '全球航空碳减排机制', '气候', '全球', '国际航空业推进碳减排目标和可持续航空燃料应用，相关机制涉及碳排放核算、抵消安排、技术投入和行业成本分担。', '国际民航组织及行业协会讨论阶段性减排目标，航空公司和燃料供应商加快可持续航空燃料试点。', DATE_SUB(NOW(), INTERVAL 80 DAY), DATE_SUB(NOW(), INTERVAL 20 DAY), 'normal', 'archived')
ON DUPLICATE KEY UPDATE id = id, description = COALESCE(description, VALUES(description)), latest_progress = COALESCE(latest_progress, VALUES(latest_progress));

-- 6. 新闻（67 条种子数据：原有 1-12，新数据 14-68）
INSERT INTO news (id, title, summary, key_points, source_id, source_url, publish_time, event_id, region, status, reviewer_id, create_by) VALUES
(1, '红海航线安全风险上升 多家航运公司调整路线', '多家国际航运公司宣布绕行好望角，红海航线保费明显上涨。', '多家航运公司调整航线
红海航线保险与运输成本上升
亚欧供应链受到关注', 1, 'https://www.cctv.com/#demo-news-1', '2024-01-15 09:00:00', 1, '中东', 'published', 3, 2),
(2, '红海危机推动亚欧供应链重新评估', '分析人士认为，绕行将增加运输时间和成本，推动企业重新评估库存策略。', '绕行增加运输时间和成本
企业重估库存和采购策略
供应链区域化讨论升温', 3, 'https://www.reuters.com/#demo-news-2', '2024-01-18 10:30:00', 1, '中东', 'published', 3, 2),
(3, '多国呼吁保障红海航道安全', '联合国及多国政府呼吁各方保持克制，保障民用航运安全。', '多国呼吁保障民用航运安全
联合国强调保持克制
护航与国际协调受到关注', 2, 'https://www.news.cn/#demo-news-3', '2024-01-20 14:00:00', 1, '中东', 'published', 3, 2),
(4, '全球芯片供应链进入调整期', '主要经济体加大本土芯片制造投入，供应链区域化趋势明显。', '本土芯片制造投入增加
供应链区域化趋势明显
设备与材料配套受关注', 3, 'https://www.reuters.com/#demo-news-4', '2024-03-05 08:00:00', 2, '全球', 'published', 3, 2),
(5, '芯片设备出口管制影响持续显现', '部分设备厂商下调预期，行业关注后续政策变化。', '设备厂商下调预期
出口管制影响持续
行业关注后续政策变化', 4, 'https://www.bbc.com/#demo-news-5', '2024-03-10 11:00:00', 2, '全球', 'published', 3, 2),
(6, '欧洲能源转型加速 可再生能源占比提升', '欧盟数据显示可再生能源发电占比继续上升。', '可再生能源发电占比上升
风电光伏贡献扩大
电网与储能配套仍需完善', 5, 'https://www.aljazeera.com/#demo-news-6', '2024-02-12 09:30:00', 3, '欧洲', 'published', 3, 2),
(7, '欧洲多国推进电网改造计划', '电网投资成为能源转型的关键瓶颈。', '电网改造成为关键瓶颈
投资和审批节奏受关注
跨境互联需求上升', 3, 'https://www.reuters.com/#demo-news-7', '2024-02-20 16:00:00', 3, '欧洲', 'pending', NULL, 2),
(8, '红海航运保险成本上升引发关注', '保险机构上调风险评估，部分航线保费翻倍。', '保险风险评估上调
部分航线保费翻倍
风险溢价向货主传导', 1, 'https://www.cctv.com/#demo-news-8', '2024-01-22 09:00:00', 1, '中东', 'pending', NULL, 2),
(9, '芯片设计企业加大研发投入', '多家芯片设计企业公布研发计划。', '设计企业加大研发投入
先进制程与工具链受关注
研发成果转化仍需时间', 4, 'https://www.bbc.com/#demo-news-9', '2024-03-12 10:00:00', 2, '全球', 'draft', NULL, 2),
(10, '欧洲能源价格波动影响工业成本', '能源价格波动对制造业成本形成压力。', '能源价格波动影响工业成本
制造业利润承压
企业关注供应稳定性', 5, 'https://www.aljazeera.com/#demo-news-10', '2024-02-25 13:00:00', 3, '欧洲', 'draft', NULL, 2),
(11, '红海航线恢复时间仍不确定', '航运公司表示将根据安全形势动态调整。', '航线恢复时间不确定
航运公司动态调整
市场关注安全形势', 3, 'https://www.reuters.com/#demo-news-11', '2024-01-25 15:00:00', 1, '中东', 'rejected', 3, 2),
(12, '全球芯片供应链区域化趋势明显', '多国推动本土化生产。', '供应链区域化趋势明显
本土化生产投入增加
全球协作与成本平衡受关注', 4, 'https://www.bbc.com/#demo-news-12', '2024-03-15 09:00:00', 2, '全球', 'offline', 3, 2),
(14, '红海航线风险溢价继续影响亚欧运输安排', '航运市场持续评估红海航线风险溢价，部分承运人延长绕航安排，亚欧航线运价和保险成本仍处高位。', '多家航运公司维持绕航
能源与集装箱运输成本承压
市场关注航线恢复与护航安排', 3, 'https://www.reuters.com/#demo-news-14', DATE_SUB(NOW(), INTERVAL 1 DAY), 1, '中东', 'published', 3, 2),
(15, '多国加快芯片制造本土化布局', '主要经济体通过补贴、税收优惠和产业园区建设推动芯片制造本土化，全球半导体投资呈现区域化趋势。', '制造环节投资向多地分散
设备与材料供应仍是关键约束
政策补贴改变企业选址与扩产节奏', 4, 'https://www.bbc.com/#demo-news-15', DATE_SUB(NOW(), INTERVAL 2 DAY), 2, '全球', 'published', 3, 2),
(16, '芯片设备交付周期仍受供应链制约', '半导体设备厂商表示关键部件交付周期仍偏长，客户扩产计划受到一定影响，行业密切关注后续产能释放。', '设备交付周期尚未完全恢复
部分厂商调整扩产节奏
零部件供应稳定性成为关注焦点', 10, 'https://apnews.com/#demo-news-16', DATE_SUB(NOW(), INTERVAL 1 DAY), 2, '全球', 'pending', NULL, 2),
(17, '欧洲电网改造投资进入加速期', '欧洲多国公布电网升级和跨境互联项目计划，电网投资被视为可再生能源消纳和能源安全的关键环节。', '电网投资规模扩大
跨境互联和储能项目提速
审批与建设周期仍需协调', 8, 'https://www.iea.org/#demo-news-17', DATE_SUB(NOW(), INTERVAL 5 DAY), 3, '欧洲', 'published', 3, 2),
(18, '欧洲可再生能源发电占比继续提升', '欧盟最新数据显示可再生能源发电占比继续上升，风电和光伏增长较快，但区域间消纳能力仍不均衡。', '可再生能源占比提升
风电光伏贡献扩大
消纳和储能配套仍需完善', 12, 'https://commission.europa.eu/#demo-news-18', DATE_SUB(NOW(), INTERVAL 12 DAY), 3, '欧洲', 'published', 3, 2),
(19, '欧洲能源价格波动引发电网调度关注', '欧洲部分能源市场价格波动加大，电网调度机构关注供需平衡和备用容量安排，工业用户对成本变化保持敏感。', '能源价格波动加大
电网调度强调供需平衡
工业企业关注成本传导', 3, 'https://www.reuters.com/#demo-news-19', DATE_SUB(NOW(), INTERVAL 3 DAY), 3, '欧洲', 'draft', NULL, 2),
(20, '亚太多国启动海上安全对话机制', '亚太多国举行海上安全对话，讨论航行信息共享、海上搜救和应急通讯等合作议题。', '多国探索海上安全对话机制
信息共享与搜救协作是重点
地区航运秩序受到关注', 10, 'https://apnews.com/#demo-news-20', DATE_SUB(NOW(), INTERVAL 0 DAY), 4, '亚太', 'published', 3, 2),
(21, '重要海上通道联合演练提升应急响应能力', '地区多国开展海上联合演练，重点检验搜救、医疗转运和通信协调，观察人士关注互信建设进展。', '联合演练聚焦应急响应
搜救与通信协调受到检验
地区互信建设仍需时间', 3, 'https://www.reuters.com/#demo-news-21', DATE_SUB(NOW(), INTERVAL 1 DAY), 4, '亚太', 'published', 3, 2),
(22, '亚太港口安保和信息共享合作提速', '亚太部分主要港口加强安保检查和船舶信息共享，港口运营方与航运企业就高风险航线建立沟通机制。', '港口安保检查趋严
船舶信息共享机制扩展
航运企业调整风险预案', 11, 'https://www.afp.com/#demo-news-22', DATE_SUB(NOW(), INTERVAL 8 DAY), 4, '亚太', 'published', 3, 2),
(23, '海上通道安全风险推高区域保险成本', '部分海上运输保险机构上调亚太高风险航线的风险评估，货主和航运公司关注保费变化及绕航影响。', '风险溢价上升
保险和绕航成本向货主传导
企业加快供应链多元化', 4, 'https://www.bbc.com/#demo-news-23', DATE_SUB(NOW(), INTERVAL 15 DAY), 4, '亚太', 'published', 3, 2),
(24, '亚太航运企业评估绕行与准班率影响', '航运企业评估安全风险对班期和燃油成本的影响，部分企业增加备用运力和港口衔接安排。', '班期稳定性承压
燃油和营运成本上升
企业增加运力调度弹性', 3, 'https://www.reuters.com/#demo-news-24', DATE_SUB(NOW(), INTERVAL 30 DAY), 4, '亚太', 'published', 3, 2),
(25, '港口基础设施升级成为安全合作重点', '亚洲开发金融机构和港口运营商关注码头数字化、航道疏浚和安全监测能力建设，以提升区域物流韧性。', '港口数字化与安全监测投资增加
航道与码头能力建设受到重视
融资机制成为合作重点', 7, 'https://www.worldbank.org/#demo-news-25', DATE_SUB(NOW(), INTERVAL 45 DAY), 4, '亚太', 'published', 3, 2),
(26, '亚太海上风险与供应链修复仍存不确定性', '分析人士认为，海上风险、港口拥堵和保险成本变化仍可能反复影响区域供应链，企业需要保持多渠道预案。', '海上风险仍有反复可能
港口与保险成本影响修复节奏
多渠道供应链预案更受重视', 11, 'https://www.afp.com/#demo-news-26', DATE_SUB(NOW(), INTERVAL 2 DAY), 4, '亚太', 'offline', 3, 2),
(27, '全球多地遭遇极端高温与强降雨', '世界气象组织监测显示，全球多地出现极端高温、强降雨和干旱天气，农业、电力和交通系统受到不同程度影响。', '极端高温与强降雨并发
农业和电力系统承压
多国发布灾害预警', 9, 'https://wmo.int/#demo-news-27', DATE_SUB(NOW(), INTERVAL 0 DAY), 5, '全球', 'published', 3, 2),
(28, '气候适应投资成为多国基础设施重点', '多国政府和开发金融机构增加气候适应投资，重点支持防洪、抗旱、早期预警和韧性基础设施建设。', '气候适应投资增加
防洪抗旱和预警系统受关注
融资与项目落地仍需协调', 7, 'https://www.worldbank.org/#demo-news-28', DATE_SUB(NOW(), INTERVAL 2 DAY), 5, '全球', 'published', 3, 2),
(29, '极端天气对全球粮食生产影响加大', '联合国机构关注极端天气对主要产区粮食生产的影响，呼吁加强农业气象服务和粮食储备合作。', '粮食产区面临天气冲击
农业气象服务需求上升
粮食储备与国际协作受关注', 6, 'https://news.un.org/#demo-news-29', DATE_SUB(NOW(), INTERVAL 9 DAY), 5, '全球', 'published', 3, 2),
(30, '保险业评估气候灾害损失上升趋势', '保险机构关注极端天气造成的财产损失和基础设施中断，部分市场提高高风险地区承保条件。', '气候灾害损失上升
高风险地区承保条件趋严
保险业推动风险减量服务', 11, 'https://www.afp.com/#demo-news-30', DATE_SUB(NOW(), INTERVAL 18 DAY), 5, '全球', 'published', 3, 2),
(31, '城市热岛与供水压力考验地方治理', '快速城市化地区面临高温、用水需求和排水系统压力，地方政府探索绿色基础设施和节水管理措施。', '城市高温和供水压力上升
绿色基础设施受到重视
地方治理能力面临考验', 4, 'https://www.bbc.com/#demo-news-31', DATE_SUB(NOW(), INTERVAL 32 DAY), 5, '全球', 'published', 3, 2),
(32, '国际社会推动早期预警系统覆盖', '国际组织和多国气象部门推动早期预警系统扩大覆盖，强调将气象信息转化为社区可用的行动建议。', '早期预警系统扩大覆盖
气象信息与社区行动衔接
跨部门协作机制逐步建立', 9, 'https://wmo.int/#demo-news-32', DATE_SUB(NOW(), INTERVAL 50 DAY), 5, '全球', 'published', 3, 2),
(33, '气候融资缺口成为谈判焦点', '气候适应和损失损害相关融资需求上升，发展中国家与多边机构关注资金规模、渠道和使用效率。', '适应资金需求扩大
融资渠道与效率受关注
损失损害支持机制仍需细化', 6, 'https://news.un.org/#demo-news-33', DATE_SUB(NOW(), INTERVAL 4 DAY), 5, '全球', 'draft', NULL, 2),
(34, '加沙医疗系统承压 救援机构扩大支援', '加沙医疗机构面临设备、药品和人员不足，联合国及人道伙伴扩大医疗物资和移动医疗支持。', '医疗资源紧张
人道机构扩大医疗支援
物资运输和分发仍受限制', 6, 'https://news.un.org/#demo-news-34', DATE_SUB(NOW(), INTERVAL 1 DAY), 6, '中东', 'published', 3, 2),
(35, '饮水与食品供应成为救援重点', '人道组织重点保障饮用水、食品和卫生用品供应，呼吁确保运输通道稳定和安全分发。', '饮水食品供应紧张
卫生用品需求上升
运输通道和分发安全是关键', 11, 'https://www.afp.com/#demo-news-35', DATE_SUB(NOW(), INTERVAL 5 DAY), 6, '中东', 'published', 3, 2),
(36, '临时安置与冬季物资需求上升', '加沙临时安置点需求增加，帐篷、取暖和卫生设施等物资短缺，救援机构评估冬季风险。', '临时安置需求上升
冬季物资短缺
卫生设施不足增加疾病风险', 5, 'https://www.aljazeera.com/#demo-news-36', DATE_SUB(NOW(), INTERVAL 3 DAY), 6, '中东', 'published', 3, 2),
(37, '联合国呼吁扩大安全人道通道', '联合国机构继续呼吁扩大安全、可持续的人道物资通道，强调保护平民和民用基础设施。', '呼吁扩大安全通道
保护平民和民用设施
救援行动需要持续保障', 6, 'https://news.un.org/#demo-news-37', DATE_SUB(NOW(), INTERVAL 11 DAY), 6, '中东', 'published', 3, 2),
(38, '人道物资运输与分发协调机制待完善', '救援机构与地方协调方讨论物资运输、仓储和分发安排，效率与安全仍是主要挑战。', '运输和仓储调度复杂
分发效率受到影响
多方协调机制仍需完善', 3, 'https://www.reuters.com/#demo-news-38', DATE_SUB(NOW(), INTERVAL 20 DAY), 6, '中东', 'published', 3, 2),
(39, '医疗、供水与电力共同构成救援瓶颈', '分析人士指出，医疗、供水和电力等基础服务相互关联，单一环节受限会影响整体救援效果。', '基础服务相互依赖
电力供水不足影响医疗
需要综合式人道响应', 5, 'https://www.aljazeera.com/#demo-news-39', DATE_SUB(NOW(), INTERVAL 34 DAY), 6, '中东', 'published', 3, 2),
(40, '人道救援资金缺口影响持续响应能力', '人道机构警告，资金缺口可能影响食品、医疗和安置项目的连续性，呼吁国际社会提供灵活资金支持。', '资金缺口加大
核心救援项目面临连续性风险
灵活资金支持受到关注', 6, 'https://news.un.org/#demo-news-40', DATE_SUB(NOW(), INTERVAL 6 DAY), 6, '中东', 'rejected', 3, 2),
(41, '美洲加快电池材料项目建设', '美洲多国推进锂、镍等电池材料项目，企业关注资源开发、加工能力和环境许可进度。', '电池材料项目加快
资源加工能力受关注
环境许可与社区沟通影响进度', 7, 'https://www.worldbank.org/#demo-news-41', DATE_SUB(NOW(), INTERVAL 2 DAY), 7, '美洲', 'published', 3, 2),
(42, '新能源汽车产业链本地化趋势增强', '多国通过产业激励政策吸引新能源汽车和电池制造投资，区域供应链配套能力成为竞争重点。', '产业激励政策吸引投资
本地配套能力待提升
贸易规则影响供应链布局', 3, 'https://www.reuters.com/#demo-news-42', DATE_SUB(NOW(), INTERVAL 4 DAY), 7, '美洲', 'published', 3, 2),
(43, '光伏与储能项目投资继续增长', '美洲光伏和储能项目投资保持增长，电网接入和项目融资成为影响落地速度的重要因素。', '光伏储能投资增长
电网接入和融资是关键
项目成本受供应链影响', 8, 'https://www.iea.org/#demo-news-43', DATE_SUB(NOW(), INTERVAL 10 DAY), 7, '美洲', 'published', 3, 2),
(44, '关键矿产供应与加工瓶颈受关注', '行业报告指出，关键矿产开采和加工集中度较高，下游企业关注供应的稳定性和价格波动。', '矿产供应集中度较高
加工能力瓶颈突出
价格波动影响企业投资决策', 7, 'https://www.worldbank.org/#demo-news-44', DATE_SUB(NOW(), INTERVAL 22 DAY), 7, '美洲', 'published', 3, 2),
(45, '贸易规则调整影响新能源供应链布局', '区域贸易规则和原产地要求变化推动企业重新评估采购和制造布局，合规成本成为关注点。', '原产地和贸易规则变化
企业调整采购与制造布局
合规成本需要评估', 11, 'https://www.afp.com/#demo-news-45', DATE_SUB(NOW(), INTERVAL 36 DAY), 7, '美洲', 'published', 3, 2),
(46, '新能源项目融资与社区沟通仍具挑战', '新能源项目在融资成本、土地使用和社区沟通方面仍面临挑战，项目开发周期可能受到影响。', '融资成本影响项目推进
土地使用和社区沟通复杂
开发周期存在不确定性', 10, 'https://apnews.com/#demo-news-46', DATE_SUB(NOW(), INTERVAL 55 DAY), 7, '美洲', 'published', 3, 2),
(47, '新能源产业链风险清单持续更新', '开发机构和行业组织更新美洲新能源产业链风险评估，梳理矿产、制造、物流和政策等环节的风险点。', '产业链风险清单更新
矿产制造物流环节受关注
政策变化加大不确定性', 7, 'https://www.worldbank.org/#demo-news-47', DATE_SUB(NOW(), INTERVAL 3 DAY), 7, '美洲', 'pending', NULL, 2),
(48, '欧盟发布人工智能治理实施指引', '欧盟委员会发布人工智能治理实施指引，对高风险应用的风险评估、透明度和人工监督提出操作要求。', '实施指引导出
高风险应用要求更具体
企业需要完善合规流程', 12, 'https://commission.europa.eu/#demo-news-48', DATE_SUB(NOW(), INTERVAL 0 DAY), 8, '欧洲', 'published', 3, 2),
(49, '高风险人工智能场景分类标准引发讨论', '监管机构、行业组织和企业就高风险人工智能场景的分类边界展开讨论，关注创新与安全之间的平衡。', '高风险场景边界待明确
行业关注合规成本
创新与安全平衡是焦点', 4, 'https://www.bbc.com/#demo-news-49', DATE_SUB(NOW(), INTERVAL 3 DAY), 8, '欧洲', 'published', 3, 2),
(50, '跨境数据流动规则影响企业运营', '企业关注跨境数据流动的合规条件与数据传输机制，法律团队加快评估现有数据架构。', '跨境数据规则趋细
数据传输合规要求提高
企业调整数据治理架构', 11, 'https://www.afp.com/#demo-news-50', DATE_SUB(NOW(), INTERVAL 6 DAY), 8, '欧洲', 'published', 3, 2),
(51, '平台透明度与算法审计要求提升', '欧洲监管框架强化平台透明度和算法审计要求，企业需要保存模型说明、风险评估和处置记录。', '平台透明度要求提高
算法审计材料需求增加
模型记录与版本管理受重视', 3, 'https://www.reuters.com/#demo-news-51', DATE_SUB(NOW(), INTERVAL 14 DAY), 8, '欧洲', 'published', 3, 2),
(52, '企业对人工智能合规成本进行测算', '多行业企业评估人工智能合规带来的流程改造、人员培训和审计成本，关注监管协同与实施节奏。', '合规成本纳入预算
流程与人员培训需求上升
企业关注监管执行节奏', 12, 'https://commission.europa.eu/#demo-news-52', DATE_SUB(NOW(), INTERVAL 28 DAY), 8, '欧洲', 'published', 3, 2),
(53, '人工智能安全评估工具加快开发', '技术企业和研究机构开发人工智能安全评估工具，帮助用户测试模型输出、偏差和风险控制能力。', '安全评估工具加快开发
模型测试与风险监测需求上升
标准化仍是挑战', 3, 'https://www.reuters.com/#demo-news-53', DATE_SUB(NOW(), INTERVAL 42 DAY), 8, '欧洲', 'published', 3, 2),
(54, '数据治理人才与组织能力建设受重视', '企业和公共机构加强数据治理与人工智能合规团队建设，复合型人才需求上升。', '数据治理人才需求上升
合规团队建设加快
跨部门协作能力受重视', 12, 'https://commission.europa.eu/#demo-news-54', DATE_SUB(NOW(), INTERVAL 5 DAY), 8, '欧洲', 'draft', NULL, 2),
(55, '亚太电子产业链优化多元布局', '亚太电子企业通过多地生产和采购分散风险，区域产业配套和物流效率成为关键因素。', '电子产业链多元布局
区域配套与物流效率关键
企业评估库存和交付风险', 10, 'https://apnews.com/#demo-news-55', DATE_SUB(NOW(), INTERVAL 1 DAY), 9, '亚太', 'published', 3, 2),
(56, '区域贸易合作强化供应链韧性', '亚太地区贸易协定和产业合作项目持续推进，企业关注关税、原产地规则和通关便利化安排。', '区域贸易合作推进
原产地与通关规则受到关注
企业多元化采购', 2, 'https://www.news.cn/#demo-news-56', DATE_SUB(NOW(), INTERVAL 6 DAY), 9, '亚太', 'published', 3, 2),
(57, '港口物流效率成为贸易恢复关键', '港口拥堵、运价波动和航线调整影响区域贸易节奏，物流企业和货主加强运力与仓储协调。', '港口效率影响交付
运价波动加大
企业加强仓储和运力调度', 3, 'https://www.reuters.com/#demo-news-57', DATE_SUB(NOW(), INTERVAL 13 DAY), 9, '亚太', 'published', 3, 2),
(58, '纺织与汽车零部件供应链面临调整', '部分纺织和汽车零部件企业调整供应商结构，关注成本、交付稳定性和区域配套能力。', '供应商结构优化
交付稳定性和成本并重
区域配套能力受关注', 4, 'https://www.bbc.com/#demo-news-58', DATE_SUB(NOW(), INTERVAL 21 DAY), 9, '亚太', 'published', 3, 2),
(59, '亚太农产品贸易与粮食供应受关注', '极端天气和运输成本变化影响部分农产品供应，区域合作关注粮食贸易和库存信息共享。', '天气和运输成本冲击供应
粮食贸易与库存信息受关注
区域合作空间扩大', 5, 'https://www.aljazeera.com/#demo-news-59', DATE_SUB(NOW(), INTERVAL 35 DAY), 9, '亚太', 'published', 3, 2),
(60, '企业加大供应链数字化投入', '企业通过数字化平台提升订单、库存和物流可视化水平，以应对供应链中断和市场波动。', '供应链数字化投入增加
库存和物流可视化提升
中小企业仍面临成本门槛', 7, 'https://www.worldbank.org/#demo-news-60', DATE_SUB(NOW(), INTERVAL 52 DAY), 9, '亚太', 'published', 3, 2),
(61, '亚太贸易韧性评估报告发布', '机构报告认为，亚太贸易韧性有所提升，但关键零部件、能源和物流成本仍可能带来冲击。', '贸易韧性有所提升
关键零部件和能源仍是风险点
物流成本影响企业利润', 11, 'https://www.afp.com/#demo-news-61', DATE_SUB(NOW(), INTERVAL 4 DAY), 9, '亚太', 'rejected', 3, 2),
(62, '国际航空碳减排目标讨论升温', '国际航空业围绕碳减排目标、抵消机制和可持续航空燃料应用展开讨论，行业关注成本和执行节奏。', '减排目标讨论升温
抵消机制与燃料替代受关注
成本分担和节奏是关键', 3, 'https://www.reuters.com/#demo-news-62', DATE_SUB(NOW(), INTERVAL 3 DAY), 10, '全球', 'published', 3, 2),
(63, '可持续航空燃料试点项目扩大', '航空公司和燃料供应商扩大可持续航空燃料试点，原料供应、生产成本和认证体系仍是推广难点。', '可持续航空燃料试点扩大
原料与成本是瓶颈
认证和供应体系待完善', 8, 'https://www.iea.org/#demo-news-63', DATE_SUB(NOW(), INTERVAL 7 DAY), 10, '全球', 'published', 3, 2),
(64, '航空公司评估碳成本对票价影响', '航空公司评估碳成本、燃料价格和运营效率对票价和航线安排的影响，行业呼吁政策协调。', '碳成本影响票价预期
燃料价格与效率受关注
国际政策协调需求上升', 3, 'https://www.reuters.com/#demo-news-64', DATE_SUB(NOW(), INTERVAL 16 DAY), 10, '全球', 'published', 3, 2),
(65, '航空碳排放核算方法走向统一', '国际组织和行业机构推动航空碳排放核算方法统一，企业关注数据质量、核验流程与报告要求。', '核算方法趋于统一
数据质量和核验受关注
报告要求提高', 6, 'https://news.un.org/#demo-news-65', DATE_SUB(NOW(), INTERVAL 24 DAY), 10, '全球', 'published', 3, 2),
(66, '机场与航空业推进绿色基础设施', '机场和航空公司推进节能改造、地面设备电动化和绿色燃料保障，基础设施投资需求增加。', '机场节能和电动化提速
绿色燃料保障受关注
基础设施投资需求上升', 3, 'https://www.reuters.com/#demo-news-66', DATE_SUB(NOW(), INTERVAL 40 DAY), 10, '全球', 'published', 3, 2),
(67, '航空减排政策协调仍面临分歧', '不同国家和地区在航空减排目标、资金支持和技术路线上存在差异，国际协调仍面临挑战。', '减排目标与资金分歧
技术路线存在差异
国际协调机制有待强化', 4, 'https://www.bbc.com/#demo-news-67', DATE_SUB(NOW(), INTERVAL 80 DAY), 10, '全球', 'published', 3, 2),
(68, '航空业碳减排进展评估报告发布', '行业评估报告梳理航空业碳减排进展，认为技术创新、燃料替代和政策支持需要协同推进。', '减排进展不及预期
技术创新和燃料替代需协同
政策支持仍不可少', 6, 'https://news.un.org/#demo-news-68', DATE_SUB(NOW(), INTERVAL 10 DAY), 10, '全球', 'offline', 3, 2)
ON DUPLICATE KEY UPDATE id = id, source_url = IF(source_url LIKE 'https://example.com/news/%', VALUES(source_url), source_url), key_points = COALESCE(key_points, VALUES(key_points));

-- 7. 新闻-标签关联（原有 16 条 + 扩充关联）
INSERT INTO news_tag (id, news_id, tag_id) VALUES
(1, 1, 1),
(2, 1, 2),
(3, 2, 2),
(4, 3, 1),
(5, 3, 5),
(6, 4, 2),
(7, 4, 3),
(8, 5, 3),
(9, 6, 4),
(10, 7, 4),
(11, 8, 1),
(12, 8, 2),
(13, 9, 3),
(14, 10, 4),
(15, 11, 1),
(16, 12, 3),
(1001, 14, 1),
(1002, 14, 4),
(1003, 14, 13),
(1004, 15, 3),
(1005, 15, 10),
(1006, 15, 13),
(1007, 16, 3),
(1008, 16, 13),
(1009, 17, 4),
(1010, 17, 7),
(1011, 17, 12),
(1012, 18, 4),
(1013, 18, 14),
(1014, 18, 7),
(1015, 19, 4),
(1016, 19, 7),
(1017, 20, 15),
(1018, 20, 8),
(1019, 20, 1),
(1020, 21, 15),
(1021, 21, 8),
(1022, 22, 15),
(1023, 22, 13),
(1024, 22, 8),
(1025, 23, 13),
(1026, 23, 15),
(1027, 23, 8),
(1028, 24, 13),
(1029, 24, 8),
(1030, 25, 15),
(1031, 25, 8),
(1032, 25, 13),
(1033, 26, 13),
(1034, 26, 15),
(1035, 27, 14),
(1036, 27, 10),
(1037, 28, 14),
(1038, 28, 10),
(1039, 29, 14),
(1040, 29, 5),
(1041, 29, 10),
(1042, 30, 14),
(1043, 30, 10),
(1044, 31, 14),
(1045, 31, 10),
(1046, 32, 14),
(1047, 32, 11),
(1048, 32, 10),
(1049, 33, 14),
(1050, 33, 11),
(1051, 33, 5),
(1052, 34, 5),
(1053, 34, 6),
(1054, 34, 11),
(1055, 35, 5),
(1056, 35, 6),
(1057, 36, 5),
(1058, 36, 6),
(1059, 37, 5),
(1060, 37, 6),
(1061, 37, 11),
(1062, 38, 5),
(1063, 38, 6),
(1064, 38, 13),
(1065, 39, 5),
(1066, 39, 6),
(1067, 40, 5),
(1068, 40, 11),
(1069, 41, 4),
(1070, 41, 9),
(1071, 41, 13),
(1072, 42, 4),
(1073, 42, 9),
(1074, 42, 13),
(1075, 43, 4),
(1076, 43, 9),
(1077, 43, 14),
(1078, 44, 4),
(1079, 44, 13),
(1080, 44, 9),
(1081, 45, 2),
(1082, 45, 4),
(1083, 45, 9),
(1084, 46, 4),
(1085, 46, 9),
(1086, 47, 9),
(1087, 47, 2),
(1088, 48, 3),
(1089, 48, 7),
(1090, 48, 12),
(1091, 49, 3),
(1092, 49, 7),
(1093, 50, 3),
(1094, 50, 7),
(1095, 50, 2),
(1096, 51, 3),
(1097, 51, 7),
(1098, 51, 12),
(1099, 52, 3),
(1100, 52, 7),
(1101, 53, 3),
(1102, 53, 7),
(1103, 54, 3),
(1104, 54, 7),
(1105, 55, 13),
(1106, 55, 8),
(1107, 55, 3),
(1108, 56, 2),
(1109, 56, 8),
(1110, 56, 13),
(1111, 57, 13),
(1112, 57, 8),
(1113, 58, 13),
(1114, 58, 8),
(1115, 58, 2),
(1116, 59, 2),
(1117, 59, 8),
(1118, 59, 5),
(1119, 60, 13),
(1120, 60, 8),
(1121, 60, 3),
(1122, 61, 2),
(1123, 61, 8),
(1124, 62, 14),
(1125, 62, 2),
(1126, 62, 10),
(1127, 63, 4),
(1128, 63, 14),
(1129, 63, 10),
(1130, 64, 14),
(1131, 64, 10),
(1132, 64, 2),
(1133, 65, 14),
(1134, 65, 10),
(1135, 65, 11),
(1136, 66, 4),
(1137, 66, 14),
(1138, 66, 10),
(1139, 67, 14),
(1140, 67, 10),
(1141, 68, 14),
(1142, 68, 11),
(1143, 68, 10)
ON DUPLICATE KEY UPDATE id = id;

-- 8. 审核记录（新主键 1001+）
INSERT INTO review_record (id, news_id, reviewer_id, action, comment, create_time) VALUES
(1001, 14, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1002, 15, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1003, 17, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(1004, 20, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1005, 27, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1006, 34, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1007, 41, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1008, 48, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1009, 55, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1010, 62, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(1011, 40, 3, 'reject', '公开信息不足，退回补充信源和要点。', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(1012, 61, 3, 'reject', '数据口径需核对，退回补充。', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1013, 26, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1014, 26, 3, 'offline', '阶段性下线复核', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1015, 68, 3, 'approve', '审核通过', DATE_SUB(NOW(), INTERVAL 11 DAY)),
(1016, 68, 3, 'offline', '阶段性下线复核', DATE_SUB(NOW(), INTERVAL 2 DAY))
ON DUPLICATE KEY UPDATE id = id;

-- 9. 用户收藏（user 账号收藏 4 个事件，新主键 1001+）
INSERT INTO user_favorite_event (id, user_id, event_id, create_time) VALUES
(1001, 5, 2, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1002, 5, 3, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(1003, 5, 4, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1004, 5, 1, DATE_SUB(NOW(), INTERVAL 2 DAY))
ON DUPLICATE KEY UPDATE id = id;

-- 10. 操作日志（登录、提交、审核、发布、驳回、下线，新主键 1001+）
INSERT INTO operation_log (id, operator_id, operator_name, action, target_type, target_id, target_name, detail, create_time) VALUES
(1001, 1, 'admin', 'LOGIN', 'USER', 1, 'admin', '用户登录系统', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1002, 2, 'editor', 'LOGIN', 'USER', 2, 'editor', '用户登录系统', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1003, 3, 'reviewer', 'LOGIN', 'USER', 3, 'reviewer', '用户登录系统', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1004, 4, 'analyst', 'LOGIN', 'USER', 4, 'analyst', '用户登录系统', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1005, 5, 'user', 'LOGIN', 'USER', 5, 'user', '用户登录系统', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1006, 2, 'editor', 'NEWS_SUBMIT', 'NEWS', 16, '芯片设备交付周期仍受供应链制约', '提交新闻审核', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1007, 2, 'editor', 'NEWS_SUBMIT', 'NEWS', 47, '新能源产业链风险清单持续更新', '提交新闻审核', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1008, 3, 'reviewer', 'REVIEW_APPROVE', 'NEWS', 14, '红海航线风险溢价继续影响亚欧运输安排', '审核通过', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1009, 3, 'reviewer', 'NEWS_PUBLISH', 'NEWS', 14, '红海航线风险溢价继续影响亚欧运输安排', '新闻发布', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1010, 3, 'reviewer', 'REVIEW_REJECT', 'NEWS', 40, '人道救援资金缺口影响持续响应能力', '公开信息不足，退回补充信源和要点。', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(1011, 3, 'reviewer', 'NEWS_OFFLINE', 'NEWS', 26, '亚太海上风险与供应链修复仍存不确定性', '阶段性下线复核', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1012, 3, 'reviewer', 'REVIEW_APPROVE', 'NEWS', 68, '航空业碳减排进展评估报告发布', '审核通过', DATE_SUB(NOW(), INTERVAL 11 DAY)),
(1013, 3, 'reviewer', 'NEWS_PUBLISH', 'NEWS', 68, '航空业碳减排进展评估报告发布', '新闻发布', DATE_SUB(NOW(), INTERVAL 11 DAY)),
(1014, 3, 'reviewer', 'NEWS_OFFLINE', 'NEWS', 68, '航空业碳减排进展评估报告发布', '阶段性下线复核', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1015, 3, 'reviewer', 'REVIEW_APPROVE', 'NEWS', 15, '多国加快芯片制造本土化布局', '审核通过', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1016, 3, 'reviewer', 'NEWS_PUBLISH', 'NEWS', 15, '多国加快芯片制造本土化布局', '新闻发布', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1017, 3, 'reviewer', 'REVIEW_REJECT', 'NEWS', 61, '亚太贸易韧性评估报告发布', '数据口径需核对，退回补充。', DATE_SUB(NOW(), INTERVAL 5 DAY))
ON DUPLICATE KEY UPDATE id = id;
