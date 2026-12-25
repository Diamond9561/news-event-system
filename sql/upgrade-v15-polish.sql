-- ============================================================
-- v1.5 细节修复数据（可重复执行）
-- 非已发布新闻配图、长评论、长反馈与界面验证数据。
-- 执行顺序：seed.sql -> upgrade-v15-polish.sql
-- ============================================================
SET NAMES utf8mb4;
USE news_event;
START TRANSACTION;
-- 48 条非已发布新闻逐张核对并更换对题图片；署名统一为演示配图。
UPDATE news SET cover_image='/images/demo/news-070.webp', image_caption='芯片与电路板特写（示意图）', image_credit='演示配图' WHERE id=9;
UPDATE news SET cover_image='/images/demo/news-140.webp', image_caption='夜色中的炼化工厂与管道（示意图）', image_credit='演示配图' WHERE id=10;
UPDATE news SET cover_image='/images/demo/hero-green-ecology.webp', image_caption='山地风电、光伏板与绿色山谷（示意图）', image_credit='演示配图' WHERE id=19;
UPDATE news SET cover_image='/images/demo/category-climate.webp', image_caption='暴雨中的城市内涝与应急排险（示意图）', image_credit='演示配图' WHERE id=33;
UPDATE news SET cover_image='/images/demo/news-050.webp', image_caption='机器人与自动化实训课堂（示意图）', image_credit='演示配图' WHERE id=54;
UPDATE news SET cover_image='/images/demo/news-161.webp', image_caption='地球边缘与日出（示意图）', image_credit='演示配图' WHERE id=84;
UPDATE news SET cover_image='/images/demo/news-060.webp', image_caption='智能工厂自动化仓储生产线（示意图）', image_credit='演示配图' WHERE id=88;
UPDATE news SET cover_image='/images/demo/news-054.webp', image_caption='晶圆厂洁净室自动化生产线（示意图）', image_credit='演示配图' WHERE id=12;
UPDATE news SET cover_image='/images/demo/category-international-shipping.webp', image_caption='夕阳下穿行山海的集装箱货轮（示意图）', image_credit='演示配图' WHERE id=14;
UPDATE news SET cover_image='/images/demo/news-126.webp', image_caption='高压输电网、变电站与风光电源（示意图）', image_credit='演示配图' WHERE id=18;
UPDATE news SET cover_image='/images/demo/hero-aerospace.webp', image_caption='海岸发射场运载火箭点火升空（示意图）', image_credit='演示配图' WHERE id=24;
UPDATE news SET cover_image='/images/demo/news-019.webp', image_caption='从太空俯瞰地球与空间站（示意图）', image_credit='演示配图' WHERE id=25;
UPDATE news SET cover_image='/images/demo/news-046.webp', image_caption='卫星与地球夜景（示意图）', image_credit='演示配图' WHERE id=26;
UPDATE news SET cover_image='/images/demo/news-010.webp', image_caption='暴雨后的城市街道积水与涉水市民（示意图）', image_credit='演示配图' WHERE id=31;
UPDATE news SET cover_image='/images/demo/news-051.webp', image_caption='山林大火与浓烟（示意图）', image_credit='演示配图' WHERE id=32;
UPDATE news SET cover_image='/images/demo/news-105.webp', image_caption='社区老人与护理员使用平板（示意图）', image_credit='演示配图' WHERE id=38;
UPDATE news SET cover_image='/images/demo/category-rural.webp', image_caption='梯田环绕的乡村与白墙民居（示意图）', image_credit='演示配图' WHERE id=39;
UPDATE news SET cover_image='/images/demo/category-economy.webp', image_caption='港口集装箱与城市金融区夜景（示意图）', image_credit='演示配图' WHERE id=45;
UPDATE news SET cover_image='/images/demo/news-034.webp', image_caption='物流仓库工人装卸货物（示意图）', image_credit='演示配图' WHERE id=46;
UPDATE news SET cover_image='/images/demo/hero-tech-innovation.webp', image_caption='科研人员、机器人与芯片实验室（示意图）', image_credit='演示配图' WHERE id=52;
UPDATE news SET cover_image='/images/demo/news-078.webp', image_caption='工程师查看企业数据资产大屏，窗外制造与能源设施（示意图）', image_credit='演示配图' WHERE id=53;
UPDATE news SET cover_image='/images/demo/news-062.webp', image_caption='校园操场列队学生与国旗（示意图）', image_credit='演示配图' WHERE id=59;
UPDATE news SET cover_image='/images/demo/news-151.webp', image_caption='科技馆互动展项与儿童（示意图）', image_credit='演示配图' WHERE id=60;
UPDATE news SET cover_image='/images/demo/hero-green-ecology.webp', image_caption='山地风电、光伏板与绿色山谷（示意图）', image_credit='演示配图' WHERE id=66;
UPDATE news SET cover_image='/images/demo/news-026.webp', image_caption='欧洲城市河道与屋顶光伏（示意图）', image_credit='演示配图' WHERE id=67;
UPDATE news SET cover_image='/images/demo/news-002.webp', image_caption='山地风电、光伏板与绿色山谷（示意图）', image_credit='演示配图' WHERE id=68;
UPDATE news SET cover_image='/images/demo/news-059.webp', image_caption='大型国际会议会场与代表（示意图）', image_credit='演示配图' WHERE id=71;
UPDATE news SET cover_image='/images/demo/news-072.webp', image_caption='大型会议会场与代表（示意图）', image_credit='演示配图' WHERE id=75;
UPDATE news SET cover_image='/images/demo/news-148.webp', image_caption='民族节庆游行与盛装人群（示意图）', image_credit='演示配图' WHERE id=79;
UPDATE news SET cover_image='/images/demo/category-climate.webp', image_caption='暴雨中的城市内涝与应急排险（示意图）', image_credit='演示配图' WHERE id=83;
UPDATE news SET cover_image='/images/demo/news-140.webp', image_caption='夜色中的炼化工厂与管道（示意图）', image_credit='演示配图' WHERE id=108;
UPDATE news SET cover_image='/images/demo/news-157.webp', image_caption='冬季人道援助帐篷营地与物资发放（示意图）', image_credit='演示配图' WHERE id=113;
UPDATE news SET cover_image='/images/demo/news-021.webp', image_caption='医疗影像与远程医疗监控中心（示意图）', image_credit='演示配图' WHERE id=114;
UPDATE news SET cover_image='/images/demo/news-079.webp', image_caption='果蔬市场摊位与顾客（示意图）', image_credit='演示配图' WHERE id=115;
UPDATE news SET cover_image='/images/demo/news-109.webp', image_caption='温室科研人员与幼苗（示意图）', image_credit='演示配图' WHERE id=118;
UPDATE news SET cover_image='/images/demo/news-050.webp', image_caption='机器人与自动化实训课堂（示意图）', image_credit='演示配图' WHERE id=119;
UPDATE news SET cover_image='/images/demo/news-092.webp', image_caption='蜿蜒河流与梯田山丘（示意图）', image_credit='演示配图' WHERE id=123;
UPDATE news SET cover_image='/images/demo/news-080.webp', image_caption='高原牧区诊所医生用平板为老人诊疗（示意图）', image_credit='演示配图' WHERE id=127;
UPDATE news SET cover_image='/images/demo/news-126.webp', image_caption='高压输电网、变电站与风光电源（示意图）', image_credit='演示配图' WHERE id=7;
UPDATE news SET cover_image='/images/demo/category-international-shipping.webp', image_caption='夕阳下远洋集装箱货轮航行山海之间（示意图）', image_credit='演示配图' WHERE id=8;
UPDATE news SET cover_image='/images/demo/news-035.webp', image_caption='现代DUV光刻机与硅晶圆（示意图）', image_credit='演示配图' WHERE id=16;
UPDATE news SET cover_image='/images/demo/news-012.webp', image_caption='港口集装箱码头与城市天际线（示意图）', image_credit='演示配图' WHERE id=47;
UPDATE news SET cover_image='/images/demo/news-020.webp', image_caption='国际圆桌会议与多国旗帜（示意图）', image_credit='演示配图' WHERE id=72;
UPDATE news SET cover_image='/images/demo/category-livelihood.webp', image_caption='社区居民公共活动场景（示意图）', image_credit='演示配图' WHERE id=76;
UPDATE news SET cover_image='/images/demo/hero-high-speed-rail.webp', image_caption='高速列车驶过城市跨江大桥（示意图）', image_credit='演示配图' WHERE id=80;
UPDATE news SET cover_image='/images/demo/category-international-shipping.webp', image_caption='夕阳下远洋集装箱货轮航行山海之间（示意图）', image_credit='演示配图' WHERE id=11;
UPDATE news SET cover_image='/images/demo/category-rural.webp', image_caption='梯田环绕的乡村与白墙民居（示意图）', image_credit='演示配图' WHERE id=40;
UPDATE news SET cover_image='/images/demo/category-livelihood.webp', image_caption='社区居民公共活动场景（示意图）', image_credit='演示配图' WHERE id=61;
-- 清理历史界面验收遗留的临时反馈，再写入两条长反馈。
DELETE FROM user_feedback WHERE title='建议在个人中心反馈列表增加处理进度筛选';
REPLACE INTO user_feedback (id,user_id,feedback_type,title,content,contact,status,reply_content,handled_by,reply_time,create_time,update_time) VALUES (9101,5,'SUGGESTION','建议后台运营管理增加统一的详情查看与返回来源功能','近期使用个人中心和后台时发现，从通知、稿件预览、审核详情或评论所属新闻跳转后，常常只能依赖浏览器后退才能回到原来的标签页和滚动位置。建议所有跳转目标页面在标题旁统一提供“返回上一页”，并尽量保留来源页面的筛选条件和标签状态。运营管理中的长内容也建议统一支持点击展开或详情弹窗，这样审核评论、处理举报和回复反馈时会更连贯，也能减少误操作。列表标题可以保持与正文一致的常规字重，只在悬停时提示可点击，避免整张表格出现过多突兀的蓝色链接。','demo@news-event.local','pending',NULL,NULL,NULL,'2026-12-25 08:40:00','2026-12-25 08:40:00');
REPLACE INTO user_feedback (id,user_id,feedback_type,title,content,contact,status,reply_content,handled_by,reply_time,create_time,update_time) VALUES (9102,4,'CONTENT','事件背景和最新进展建议持续补充数据来源与阶段判断','事件详情页现在已经能按段落展示背景和进展，但研判时还需要快速区分哪些内容来自官方通报、哪些来自媒体报道、哪些属于系统归纳。希望后续在每段末尾增加来源提示，并在最新进展中明确标注时间节点、当前状态和下一观察点。对涉及多个国家或机构的议题，也可以把各方立场与对应报道放在一起，方便分析员核对引用新闻，减少重复查询时间。后台事件详情如果同步展示关联主体、时间线和可跳转的关联新闻，编辑和分析人员就不必在多个页面之间反复查找。','demo@news-event.local','replied','已在事件详情和后台事件详情中保留关联新闻、时间线和关联主体，来源提示将在后续数据维护中继续补充。',1,'2026-12-25 09:15:00','2026-12-24 18:10:00','2026-12-25 09:15:00');
-- 首页最新评论补充两条 200-250 字长评论。
DELETE FROM news_comment WHERE id IN (9101,9102);
REPLACE INTO news_comment (id,news_id,user_id,parent_id,reply_to_user_id,content,audit_status,like_count,reply_count,create_time,update_time) VALUES (9101,82,5,NULL,NULL,'“非洲光带”最值得持续观察的不是一次交付多少套设备，而是并网之后谁来巡检、坏了谁来修、备件多久能到，以及电费怎么收。项目公开材料提到户用光伏与社区配套结合，建议后续报道继续跟踪当地培训人数、设备可用率和居民实际用电支出，尤其要区分偏远村落与海岛运输成本。只有把运维数据讲清楚，才能判断清洁能源是否真正形成长期稳定的社区服务能力，这比单看装机规模更有说服力。同时，社区配套、电费收取与设备维护如果缺少长期记录，后续评估就容易只停留在交付仪式上。','approved',0,0,'2026-12-25 10:26:00','2026-12-25 10:26:00');
REPLACE INTO news_comment (id,news_id,user_id,parent_id,reply_to_user_id,content,audit_status,like_count,reply_count,create_time,update_time) VALUES (9102,49,4,NULL,NULL,'算力排行榜看起来直观，但机架数和峰值算力只是供给端指标。真正影响产业使用的是上架率、网络时延、绿电占比、散热成本和客户迁移情况。八大枢纽把数据中心建到绿电旁，可以缓解东部土地和能源压力，也要避免机柜闲置与重复建设。后续报道如果能公开各枢纽实际利用率、跨域调度比例、国产软硬件适配进展和典型客户案例，读者就能更清楚判断“东数西算”从基础设施建设进入运营阶段后的真实成效。对正在寻找算力资源的中小企业来说，价格透明度、接入门槛和迁移成本同样需要纳入公开信息。','approved',0,0,'2026-12-25 09:48:00','2026-12-25 09:48:00');
COMMIT;
