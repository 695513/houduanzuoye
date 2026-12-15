-- =============================================================
-- 实验室设备借用与维修管理系统 · 建表脚本（schema.sql）
-- 用法：mysql -u root -p < db/schema.sql
-- 幂等：可重复执行（先删旧表，不动数据库本身）
-- 字符集：utf8mb4 / utf8mb4_unicode_ci
-- =============================================================
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS lab_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE lab_db;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS repair_ticket;
DROP TABLE IF EXISTS borrow_order;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;
SET FOREIGN_KEY_CHECKS = 1;

-- -------------------------------------------------------------
-- 1. 用户表
-- -------------------------------------------------------------
CREATE TABLE sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username      VARCHAR(50)  NOT NULL                COMMENT '登录名，唯一',
    password      VARCHAR(100) NOT NULL                COMMENT 'BCrypt 加盐哈希，禁止明文/MD5',
    real_name     VARCHAR(50)  DEFAULT NULL            COMMENT '真实姓名',
    email         VARCHAR(100) DEFAULT NULL            COMMENT '邮箱',
    phone         VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1=启用，0=禁用',
    token_version INT          NOT NULL DEFAULT 0      COMMENT '令牌版本号；+1 即让该用户所有旧 token 失效',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_email (email),
    KEY idx_user_status (status),
    CONSTRAINT ck_user_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='用户表';

-- -------------------------------------------------------------
-- 2. 角色表
-- -------------------------------------------------------------
CREATE TABLE sys_role (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_code   VARCHAR(50) NOT NULL                COMMENT '角色编码，如 LAB_ADMIN',
    role_name   VARCHAR(50) NOT NULL                COMMENT '角色名称',
    description VARCHAR(200) DEFAULT NULL           COMMENT '说明',
    sort_order  INT          NOT NULL DEFAULT 0     COMMENT '排序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='角色表';

-- -------------------------------------------------------------
-- 3. 权限表（细到接口/操作级）
-- -------------------------------------------------------------
CREATE TABLE sys_permission (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    perm_code  VARCHAR(80) NOT NULL                COMMENT '权限码，如 borrow:approve',
    perm_name  VARCHAR(80) NOT NULL                COMMENT '权限名称',
    perm_type  VARCHAR(20) NOT NULL DEFAULT 'API'  COMMENT 'API / MENU / BUTTON',
    parent_id  BIGINT      DEFAULT NULL            COMMENT '父权限，用于菜单树',
    sort_order INT         NOT NULL DEFAULT 0      COMMENT '排序',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_perm_code (perm_code),
    KEY idx_perm_parent (parent_id),
    CONSTRAINT ck_perm_type CHECK (perm_type IN ('API', 'MENU', 'BUTTON'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='权限表';

-- -------------------------------------------------------------
-- 4. 用户-角色（多对多）
-- -------------------------------------------------------------
CREATE TABLE sys_user_role (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL COMMENT '用户 ID',
    role_id    BIGINT   NOT NULL COMMENT '角色 ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_ur_role (role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='用户角色关联表';

-- -------------------------------------------------------------
-- 5. 角色-权限（多对多）
-- -------------------------------------------------------------
CREATE TABLE sys_role_permission (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    role_id    BIGINT   NOT NULL COMMENT '角色 ID',
    perm_id    BIGINT   NOT NULL COMMENT '权限 ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_perm (role_id, perm_id),
    KEY idx_rp_perm (perm_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (perm_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='角色权限关联表';

-- -------------------------------------------------------------
-- 6. 设备分类
-- -------------------------------------------------------------
CREATE TABLE category (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(50) NOT NULL                COMMENT '分类名称，唯一',
    description VARCHAR(200) DEFAULT NULL           COMMENT '说明',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='设备分类表';

-- -------------------------------------------------------------
-- 7. 设备（分类 1 : N 设备）
-- -------------------------------------------------------------
CREATE TABLE device (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    asset_no    VARCHAR(50) NOT NULL                COMMENT '资产编号，唯一',
    name        VARCHAR(100) NOT NULL               COMMENT '设备名称',
    model       VARCHAR(100) DEFAULT NULL           COMMENT '型号',
    location    VARCHAR(100) DEFAULT NULL           COMMENT '存放位置',
    category_id BIGINT      NOT NULL                COMMENT '所属分类',
    status      VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT 'AVAILABLE/BORROWED/REPAIRING/SCRAPPED',
    remark      VARCHAR(200) DEFAULT NULL           COMMENT '备注',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_asset_no (asset_no),
    KEY idx_device_category (category_id),
    KEY idx_device_status (status),
    CONSTRAINT fk_device_category FOREIGN KEY (category_id) REFERENCES category (id) ON DELETE RESTRICT,
    CONSTRAINT ck_device_status CHECK (status IN ('AVAILABLE', 'BORROWED', 'REPAIRING', 'SCRAPPED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='设备表';

-- -------------------------------------------------------------
-- 8. 借用单（设备 1 : N 借用单、用户 1 : N 借用单）
-- -------------------------------------------------------------
CREATE TABLE borrow_order (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no      VARCHAR(32)  NOT NULL                COMMENT '单号，唯一',
    device_id     BIGINT       NOT NULL                COMMENT '借用设备',
    user_id       BIGINT       NOT NULL                COMMENT '申请人（数据归属判定依据）',
    purpose       VARCHAR(200) NOT NULL                COMMENT '借用用途',
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
        COMMENT 'PENDING/APPROVED/REJECTED/BORROWED/RETURNED/CANCELLED/OVERDUE',
    approve_by    BIGINT       DEFAULT NULL            COMMENT '审批人',
    approve_at    DATETIME     DEFAULT NULL            COMMENT '审批时间',
    reject_reason VARCHAR(200) DEFAULT NULL            COMMENT '驳回原因',
    due_at        DATETIME     DEFAULT NULL            COMMENT '应归还时间',
    return_at     DATETIME     DEFAULT NULL            COMMENT '实际归还时间',
    renew_count   TINYINT      NOT NULL DEFAULT 0      COMMENT '已续借次数，最多 2 次',
    request_id    VARCHAR(64)  DEFAULT NULL            COMMENT '幂等请求键（Idempotency-Key）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_borrow_order_no (order_no),
    UNIQUE KEY uk_borrow_request_id (request_id),
    KEY idx_borrow_user (user_id, status),
    KEY idx_borrow_device (device_id),
    KEY idx_borrow_status (status),
    CONSTRAINT fk_borrow_device FOREIGN KEY (device_id) REFERENCES device (id) ON DELETE RESTRICT,
    CONSTRAINT fk_borrow_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT ck_borrow_status CHECK (status IN
        ('PENDING', 'APPROVED', 'REJECTED', 'BORROWED', 'RETURNING', 'RETURNED', 'CANCELLED', 'OVERDUE'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='设备借用单';

-- -------------------------------------------------------------
-- 9. 维修工单（设备 1 : N 工单）
-- -------------------------------------------------------------
CREATE TABLE repair_ticket (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    ticket_no     VARCHAR(32)  NOT NULL                COMMENT '单号，唯一',
    device_id     BIGINT       NOT NULL                COMMENT '故障设备',
    reporter_id   BIGINT       NOT NULL                COMMENT '报修人',
    assignee_id   BIGINT       DEFAULT NULL            COMMENT '维修员',
    fault_desc    VARCHAR(500) NOT NULL                COMMENT '故障描述',
    status        VARCHAR(20)  NOT NULL DEFAULT 'REPORTED'
        COMMENT 'REPORTED/ASSIGNED/FIXED/CLOSED/CANCELLED',
    assigned_at   DATETIME     DEFAULT NULL            COMMENT '派单时间',
    fixed_at      DATETIME     DEFAULT NULL            COMMENT '维修完成时间',
    closed_at     DATETIME     DEFAULT NULL            COMMENT '验收关闭时间',
    repair_result VARCHAR(500) DEFAULT NULL            COMMENT '维修结果',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_repair_ticket_no (ticket_no),
    KEY idx_repair_assignee (assignee_id, status),
    KEY idx_repair_device (device_id),
    KEY idx_repair_status (status),
    CONSTRAINT fk_repair_device FOREIGN KEY (device_id) REFERENCES device (id) ON DELETE RESTRICT,
    CONSTRAINT fk_repair_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_repair_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id) ON DELETE SET NULL,
    CONSTRAINT ck_repair_status CHECK (status IN
        ('REPORTED', 'ASSIGNED', 'FIXED', 'CLOSED', 'CANCELLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='维修工单';

-- -------------------------------------------------------------
-- 10. 操作审计日志（附加分：安全增强）
-- -------------------------------------------------------------
CREATE TABLE operation_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       DEFAULT NULL            COMMENT '操作人 ID',
    username    VARCHAR(50)  DEFAULT NULL            COMMENT '操作人登录名（冗余，便于追溯）',
    action      VARCHAR(80)  NOT NULL                COMMENT '动作，如 BORROW_APPROVE',
    target_type VARCHAR(50)  DEFAULT NULL            COMMENT '对象类型，如 BORROW_ORDER',
    target_id   BIGINT       DEFAULT NULL            COMMENT '对象 ID',
    detail      VARCHAR(500) DEFAULT NULL            COMMENT '明细',
    ip          VARCHAR(50)  DEFAULT NULL            COMMENT '来源 IP',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_log_user (user_id),
    KEY idx_log_time (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT ='操作审计日志';
