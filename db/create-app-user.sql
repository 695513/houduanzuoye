-- -------------------------------------------------------------
-- 用 root 执行一次：创建后端连接数据库用的账号
--   mysql -u root -p < db/create-app-user.sql
-- 密码请改成与你 backend/application-local.yml 里一致的值
--
-- 说明：schema.sql 只建库建表，不含建账号（避免把密码写进仓库）。
-- -------------------------------------------------------------

CREATE USER IF NOT EXISTS 'lab_app'@'localhost' IDENTIFIED BY 'ChangeMe_123456';
CREATE USER IF NOT EXISTS 'lab_app'@'127.0.0.1' IDENTIFIED BY 'ChangeMe_123456';
CREATE USER IF NOT EXISTS 'lab_app'@'%' IDENTIFIED BY 'ChangeMe_123456';

GRANT SELECT, INSERT, UPDATE, DELETE ON lab_db.* TO 'lab_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON lab_db.* TO 'lab_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON lab_db.* TO 'lab_app'@'%';

FLUSH PRIVILEGES;
