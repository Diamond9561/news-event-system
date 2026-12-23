-- ============================================================
-- 已有数据库升级：新闻分类表与 news.category_id
-- 执行顺序：upgrade-category.sql -> upgrade-news-content.sql -> upgrade-china-positioning.sql -> seed.sql
-- 说明：MySQL 不支持 ADD COLUMN IF NOT EXISTS，本脚本只应对尚未包含 news_category 表
--       或 news.category_id 字段的数据库执行一次。
-- ============================================================
SET NAMES utf8mb4;

USE news_event;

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

ALTER TABLE news
  ADD COLUMN category_id BIGINT DEFAULT NULL COMMENT '新闻分类ID' AFTER event_id,
  ADD KEY idx_news_category (category_id);

INSERT INTO news_category (id, category_code, category_name, sort_order, status) VALUES
(1, 'politics', '时政', 1, 1),
(2, 'diplomacy', '外交', 2, 1),
(3, 'international', '国际', 3, 1),
(4, 'economy', '经济', 4, 1),
(5, 'technology', '科技', 5, 1),
(6, 'society', '社会', 6, 1),
(7, 'culture', '文化', 7, 1),
(8, 'sports', '体育', 8, 1),
(9, 'ecology', '生态', 9, 1)
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name), sort_order = VALUES(sort_order), status = VALUES(status);

-- 为已有新闻回填分类：按所属事件的主题映射
UPDATE news n
JOIN event e ON e.id = n.event_id
SET n.category_id = CASE
  WHEN e.id IN (1, 2, 3, 5, 21) THEN 3
  WHEN e.id IN (4, 8, 22) THEN 5
  WHEN e.id IN (6, 9, 24) THEN 6
  WHEN e.id IN (7, 15, 23, 25) THEN 4
  WHEN e.id IN (10, 20) THEN 9
  WHEN e.id IN (11, 12) THEN 1
  WHEN e.id IN (13, 14) THEN 2
  WHEN e.id IN (16, 17) THEN 7
  WHEN e.id IN (18, 19) THEN 8
  ELSE 1
END
WHERE n.category_id IS NULL;

-- 没有关联事件的存量新闻归入“时政”，保证分类字段不为空
UPDATE news SET category_id = 1 WHERE category_id IS NULL;
