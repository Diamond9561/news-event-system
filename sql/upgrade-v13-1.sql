-- ============================================================
-- v1.3.1 修复脚本：角色个人中心资料、提交时间、日志结果与IP、登录结果
-- 适用于已执行过 v1.3 结构升级的数据库；脚本可重复执行。
-- ============================================================

SET NAMES utf8mb4;
USE news_event;

DROP PROCEDURE IF EXISTS add_column_if_missing;
DELIMITER $$
CREATE PROCEDURE add_column_if_missing(IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl TEXT)
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col
  ) THEN
    SET @ddl_sql = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN `', col, '` ', ddl);
    PREPARE ddl_stmt FROM @ddl_sql;
    EXECUTE ddl_stmt;
    DEALLOCATE PREPARE ddl_stmt;
  END IF;
END$$
DELIMITER ;

CALL add_column_if_missing('sys_user', 'avatar',
  "VARCHAR(255) NOT NULL DEFAULT '/images/avatar-default.svg' COMMENT '头像地址'");
CALL add_column_if_missing('sys_user', 'department',
  "VARCHAR(128) DEFAULT NULL COMMENT '所属部门/业务方向'");
CALL add_column_if_missing('sys_user', 'contact',
  "VARCHAR(128) DEFAULT NULL COMMENT '联系方式'");
CALL add_column_if_missing('sys_user', 'bio',
  "VARCHAR(500) DEFAULT NULL COMMENT '个人简介'");

CALL add_column_if_missing('news', 'submit_time',
  "DATETIME DEFAULT NULL COMMENT '最近一次提交审核时间'");

CALL add_column_if_missing('operation_log', 'result',
  "VARCHAR(16) NOT NULL DEFAULT '成功' COMMENT '操作结果'");
CALL add_column_if_missing('operation_log', 'ip',
  "VARCHAR(64) DEFAULT NULL COMMENT '操作IP'");

CALL add_column_if_missing('sys_login_record', 'result',
  "VARCHAR(32) NOT NULL DEFAULT '成功' COMMENT '登录结果'");

DROP PROCEDURE IF EXISTS add_column_if_missing;
