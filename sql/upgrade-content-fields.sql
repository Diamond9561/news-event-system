-- ============================================================
-- 已有数据库升级脚本：为事件和新闻增加内容字段
-- 执行一次即可；执行后再执行 seed.sql 导入扩充演示数据。
-- 说明：MySQL 不支持 ADD COLUMN IF NOT EXISTS，重复执行会因列已存在而报错，
--       请先确认当前表结构，或仅在尚未升级的数据库中执行。
-- ============================================================
SET NAMES utf8mb4;

USE news_event;

ALTER TABLE event
  ADD COLUMN description TEXT NULL COMMENT '事件背景' AFTER region,
  ADD COLUMN latest_progress VARCHAR(500) NULL COMMENT '最新进展' AFTER description;

ALTER TABLE news
  ADD COLUMN key_points VARCHAR(1000) NULL COMMENT '要点摘录' AFTER summary;

-- 补齐已有事件的内容（仅当字段为空时写入，避免覆盖已编辑内容）
UPDATE event SET description = COALESCE(description, '红海及周边海域航运安全风险上升，多家国际航运企业调整航线并重新评估保险与运力安排，相关变化对亚欧供应链和能源运输成本产生影响。'), latest_progress = COALESCE(latest_progress, '近期多国加强海上护航与航运安全协调，部分航运公司延长绕行安排，市场持续关注航线恢复时间。') WHERE id = 1;
UPDATE event SET description = COALESCE(description, '主要经济体加大本土芯片制造和研发投入，芯片设计、设备、材料等环节的供应链布局出现区域化调整，产业政策与出口管制成为影响供需的重要因素。'), latest_progress = COALESCE(latest_progress, '多家芯片企业公布扩产和研发计划，行业机构关注设备交付周期、库存水平及关键材料供应变化。') WHERE id = 2;
UPDATE event SET description = COALESCE(description, '欧洲持续推进可再生能源部署、电网改造和能源结构调整，能源价格波动、基础设施更新与成员国政策差异给转型节奏带来不确定性。'), latest_progress = COALESCE(latest_progress, '欧洲多国加快电网互联和储能项目审批，可再生能源发电占比继续提升，冬季能源保供仍是政策重点。') WHERE id = 3;

-- 补齐已有 12 条新闻的要点摘录（仅当字段为空时写入）
UPDATE news SET key_points = COALESCE(key_points, '多家航运公司调整航线
红海航线保险与运输成本上升
亚欧供应链受到关注') WHERE id = 1;
UPDATE news SET key_points = COALESCE(key_points, '绕行增加运输时间和成本
企业重估库存和采购策略
供应链区域化讨论升温') WHERE id = 2;
UPDATE news SET key_points = COALESCE(key_points, '多国呼吁保障民用航运安全
联合国强调保持克制
护航与国际协调受到关注') WHERE id = 3;
UPDATE news SET key_points = COALESCE(key_points, '本土芯片制造投入增加
供应链区域化趋势明显
设备与材料配套受关注') WHERE id = 4;
UPDATE news SET key_points = COALESCE(key_points, '设备厂商下调预期
出口管制影响持续
行业关注后续政策变化') WHERE id = 5;
UPDATE news SET key_points = COALESCE(key_points, '可再生能源发电占比上升
风电光伏贡献扩大
电网与储能配套仍需完善') WHERE id = 6;
UPDATE news SET key_points = COALESCE(key_points, '电网改造成为关键瓶颈
投资和审批节奏受关注
跨境互联需求上升') WHERE id = 7;
UPDATE news SET key_points = COALESCE(key_points, '保险风险评估上调
部分航线保费翻倍
风险溢价向货主传导') WHERE id = 8;
UPDATE news SET key_points = COALESCE(key_points, '设计企业加大研发投入
先进制程与工具链受关注
研发成果转化仍需时间') WHERE id = 9;
UPDATE news SET key_points = COALESCE(key_points, '能源价格波动影响工业成本
制造业利润承压
企业关注供应稳定性') WHERE id = 10;
UPDATE news SET key_points = COALESCE(key_points, '航线恢复时间不确定
航运公司动态调整
市场关注安全形势') WHERE id = 11;
UPDATE news SET key_points = COALESCE(key_points, '供应链区域化趋势明显
本土化生产投入增加
全球协作与成本平衡受关注') WHERE id = 12;
