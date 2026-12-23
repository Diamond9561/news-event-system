-- 仅清理 Postman/Apifox 自动化测试生成的新闻及其关联记录。
-- 匹配条件仅限 source_url 以 https://auto-test.local/ 开头的新闻，
-- 不会清理种子数据或其他业务数据。
USE news_event;

DELETE nt FROM news_tag nt
JOIN news n ON nt.news_id = n.id
WHERE n.source_url LIKE 'https://auto-test.local/%';

DELETE rr FROM review_record rr
JOIN news n ON rr.news_id = n.id
WHERE n.source_url LIKE 'https://auto-test.local/%';

DELETE ol FROM operation_log ol
JOIN news n ON ol.target_type = 'NEWS' AND ol.target_id = n.id
WHERE n.source_url LIKE 'https://auto-test.local/%';

DELETE un FROM user_notification un
JOIN news n ON un.target_type = 'NEWS' AND un.target_id = n.id
WHERE n.source_url LIKE 'https://auto-test.local/%';

DELETE FROM news
WHERE source_url LIKE 'https://auto-test.local/%';

-- 清理自动化测试批量导入产生的导入记录
DELETE FROM news_import_record
WHERE file_name LIKE '%news-import%';

-- 清理自动化测试临时创建且未被引用的分类
DELETE FROM news_category
WHERE category_code LIKE 'auto_test_cat_%'
  AND id NOT IN (SELECT category_id FROM news WHERE category_id IS NOT NULL);
