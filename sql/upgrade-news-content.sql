-- ============================================================
-- 已有数据库升级：新闻详细介绍、图片字段与事件封面字段
-- 执行顺序：upgrade-category.sql -> upgrade-news-content.sql -> upgrade-china-positioning.sql -> seed.sql
-- 说明：MySQL 不支持 ADD COLUMN IF NOT EXISTS，本脚本只应对尚未包含这些字段的数据库执行一次。
-- ============================================================
SET NAMES utf8mb4;

USE news_event;

ALTER TABLE event
  ADD COLUMN cover_image VARCHAR(255) DEFAULT NULL COMMENT '事件封面图' AFTER latest_progress,
  ADD COLUMN image_caption VARCHAR(255) DEFAULT NULL COMMENT '图片说明' AFTER cover_image,
  ADD COLUMN image_credit VARCHAR(128) DEFAULT NULL COMMENT '图片署名' AFTER image_caption;

ALTER TABLE news
  ADD COLUMN content TEXT NULL COMMENT '详细介绍' AFTER key_points,
  ADD COLUMN cover_image VARCHAR(255) DEFAULT NULL COMMENT '封面图' AFTER content,
  ADD COLUMN content_image VARCHAR(255) DEFAULT NULL COMMENT '正文配图' AFTER cover_image,
  ADD COLUMN image_caption VARCHAR(255) DEFAULT NULL COMMENT '图片说明' AFTER content_image,
  ADD COLUMN image_credit VARCHAR(128) DEFAULT NULL COMMENT '图片署名' AFTER image_caption;

-- 事件封面图与图注（AI 生成示意图）
UPDATE event SET
  cover_image = CASE id
    WHEN 1 THEN '/images/demo/category-international-shipping.webp'
    WHEN 2 THEN '/images/demo/hero-tech-innovation.webp'
    WHEN 3 THEN '/images/demo/category-climate.webp'
    WHEN 4 THEN '/images/demo/hero-aerospace.webp'
    WHEN 5 THEN '/images/demo/category-climate.webp'
    WHEN 6 THEN '/images/demo/category-rural.webp'
    WHEN 7 THEN '/images/demo/category-economy.webp'
    WHEN 8 THEN '/images/demo/hero-tech-innovation.webp'
    WHEN 9 THEN '/images/demo/category-livelihood.webp'
    WHEN 10 THEN '/images/demo/hero-green-ecology.webp'
    WHEN 11 THEN '/images/demo/category-politics.webp'
    WHEN 12 THEN '/images/demo/category-politics.webp'
    WHEN 13 THEN '/images/demo/category-politics.webp'
    WHEN 14 THEN '/images/demo/category-climate.webp'
    WHEN 15 THEN '/images/demo/hero-high-speed-rail.webp'
    WHEN 16 THEN '/images/demo/category-culture.webp'
    WHEN 17 THEN '/images/demo/category-culture.webp'
    WHEN 18 THEN '/images/demo/category-sports.webp'
    WHEN 19 THEN '/images/demo/category-sports.webp'
    WHEN 20 THEN '/images/demo/hero-green-ecology.webp'
    WHEN 21 THEN '/images/demo/category-livelihood.webp'
    WHEN 22 THEN '/images/demo/hero-tech-innovation.webp'
    WHEN 23 THEN '/images/demo/category-economy.webp'
    WHEN 24 THEN '/images/demo/category-livelihood.webp'
    WHEN 25 THEN '/images/demo/category-economy.webp'
    ELSE cover_image
  END,
  image_caption = CASE id
    WHEN 1 THEN '红海航运与集装箱运输场景（示意图）'
    WHEN 2 THEN '芯片制造与科技创新场景（示意图）'
    WHEN 3 THEN '欧洲能源与气候场景（示意图）'
    WHEN 4 THEN '中国航天发射场景（示意图）'
    WHEN 5 THEN '全球极端天气与防汛场景（示意图）'
    WHEN 6 THEN '乡村振兴与梯田村庄场景（示意图）'
    WHEN 7 THEN '港口与金融区夜景（示意图）'
    WHEN 8 THEN '科技创新实验室与机器人场景（示意图）'
    WHEN 9 THEN '社区公园民生场景（示意图）'
    WHEN 10 THEN '绿水青山、风电与光伏场景（示意图）'
    WHEN 11 THEN '北京城市与时政氛围场景（示意图）'
    WHEN 12 THEN '北京城市与时政氛围场景（示意图）'
    WHEN 13 THEN '北京城市与时政氛围场景（示意图）'
    WHEN 14 THEN '全球气候治理场景（示意图）'
    WHEN 15 THEN '中国高铁与现代化城市场景（示意图）'
    WHEN 16 THEN '中国文化传承场景（示意图）'
    WHEN 17 THEN '中国文化传承场景（示意图）'
    WHEN 18 THEN '体育场运动员训练场景（示意图）'
    WHEN 19 THEN '体育场运动员训练场景（示意图）'
    WHEN 20 THEN '绿水青山、风电与光伏场景（示意图）'
    WHEN 21 THEN '人道主义救援与临时安置场景（示意图）'
    WHEN 22 THEN '教育、科技与人才培养场景（示意图）'
    WHEN 23 THEN '区域协调发展与城市群场景（示意图）'
    WHEN 24 THEN '健康中国与社区医疗场景（示意图）'
    WHEN 25 THEN '数字经济与产业融合场景（示意图）'
    ELSE image_caption
  END,
  image_credit = COALESCE(image_credit, 'AI 生成示意图')
WHERE cover_image IS NULL OR image_caption IS NULL OR image_credit IS NULL;

-- 新闻封面图继承所属事件的封面与图注
UPDATE news n
JOIN event e ON e.id = n.event_id
SET n.cover_image = COALESCE(n.cover_image, e.cover_image),
    n.image_caption = COALESCE(n.image_caption, e.image_caption),
    n.image_credit = COALESCE(n.image_credit, 'AI 生成示意图')
WHERE n.cover_image IS NULL OR n.image_caption IS NULL OR n.image_credit IS NULL;

-- 新闻正文配图按新闻分类选择
UPDATE news SET content_image = CASE category_id
  WHEN 1 THEN '/images/demo/category-politics.webp'
  WHEN 2 THEN '/images/demo/category-politics.webp'
  WHEN 3 THEN '/images/demo/category-international-shipping.webp'
  WHEN 4 THEN '/images/demo/category-economy.webp'
  WHEN 5 THEN '/images/demo/hero-tech-innovation.webp'
  WHEN 6 THEN '/images/demo/category-livelihood.webp'
  WHEN 7 THEN '/images/demo/category-culture.webp'
  WHEN 8 THEN '/images/demo/category-sports.webp'
  WHEN 9 THEN '/images/demo/category-climate.webp'
  ELSE '/images/demo/category-politics.webp'
END
WHERE content_image IS NULL;

-- 详细介绍兜底：已有新闻若还没有 content，用摘要与标题生成两段
UPDATE news
SET content = CONCAT(
  COALESCE(NULLIF(summary, ''), title),
  '\n\n',
  '围绕“', title, '”，相关进展受到关注。后续仍需结合权威信源持续观察，相关配套举措和实际成效有待进一步披露。'
)
WHERE content IS NULL OR content = '';
