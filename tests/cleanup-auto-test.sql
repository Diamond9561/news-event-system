-- 仅清理 Postman/Apifox 自动化测试生成的新闻及其关联记录。
-- 匹配条件仅限 source_url 以 https://auto-test.example.com/ 开头的新闻，
-- 不会清理种子数据或其他业务数据。
USE news_event;

DELETE nt FROM news_tag nt
JOIN news n ON nt.news_id = n.id
WHERE n.source_url LIKE 'https://auto-test.example.com/%';

DELETE rr FROM review_record rr
JOIN news n ON rr.news_id = n.id
WHERE n.source_url LIKE 'https://auto-test.example.com/%';

DELETE ol FROM operation_log ol
JOIN news n ON ol.target_type = 'NEWS' AND ol.target_id = n.id
WHERE n.source_url LIKE 'https://auto-test.example.com/%';

DELETE FROM news
WHERE source_url LIKE 'https://auto-test.example.com/%';
