-- -------------------------------------------------------------
-- V2：借用单支持续借（2026-12-13）
-- 适用场景：数据库已经按旧版 schema.sql 初始化过，不想重导全部数据。
-- 全新初始化直接执行 schema.sql + data.sql 即可，无需本脚本。
-- -------------------------------------------------------------

-- 1. 借用单增加续借次数（默认 0，最多 2 次）
ALTER TABLE borrow_order
    ADD COLUMN renew_count TINYINT NOT NULL DEFAULT 0 COMMENT '已续借次数，最多 2 次'
        AFTER return_at;

-- 2. 新增权限：借用续借
INSERT INTO sys_permission (id, perm_code, perm_name, perm_type, sort_order)
VALUES (35, 'borrow:renew', '借用续借', 'API', 37);

-- 3. 授权：超管（1）、实验室管理员（2，可代学生续借）、学生（4）
INSERT INTO sys_role_permission (role_id, perm_id) VALUES
(1, 35), (2, 35), (4, 35);
