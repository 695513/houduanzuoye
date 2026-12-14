-- -------------------------------------------------------------
-- V3：学生自助归还 + 管理员验收（2026-12-14）
-- 适用场景：数据库已经按旧版 schema.sql / V2 初始化过，不想重导全部数据。
-- 全新初始化直接执行 schema.sql + data.sql 即可，无需本脚本。
-- -------------------------------------------------------------

-- 1. 借用单状态约束放开 RETURNING（待验收）
ALTER TABLE borrow_order
    DROP CHECK ck_borrow_status;

ALTER TABLE borrow_order
    ADD CONSTRAINT ck_borrow_status CHECK (status IN
        ('PENDING', 'APPROVED', 'REJECTED', 'BORROWED', 'RETURNING', 'RETURNED', 'CANCELLED', 'OVERDUE'));

-- 2. 新增权限：申请归还（学生主动发起，验收仍沿用 borrow:return）
INSERT INTO sys_permission (id, perm_code, perm_name, perm_type, sort_order)
VALUES (36, 'borrow:return-apply', '申请归还', 'API', 38);

-- 3. 授权：超管（1）、学生（4）
INSERT INTO sys_role_permission (role_id, perm_id) VALUES
(1, 36), (4, 36);
