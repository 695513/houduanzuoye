-- -------------------------------------------------------------
-- V4：借用申请幂等键（并发安全套餐，2026-12-15）
-- 适用场景：数据库已经按旧版 schema.sql / V2 / V3 初始化过，不想重导全部数据。
-- 全新初始化直接执行 schema.sql + data.sql 即可，无需本脚本。
-- -------------------------------------------------------------

ALTER TABLE borrow_order
    ADD COLUMN request_id VARCHAR(64) DEFAULT NULL COMMENT '幂等请求键（Idempotency-Key）' AFTER renew_count,
    ADD UNIQUE KEY uk_borrow_request_id (request_id);
