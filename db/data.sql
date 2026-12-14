-- =============================================================
-- 实验室设备借用与维修管理系统 · 种子数据（data.sql）
-- 前置：先执行 schema.sql
-- 用法：mysql -u root -p < db/data.sql
-- 演示账号密码见 README 第 10 节（均为 BCrypt 哈希，已实测可登录）
-- =============================================================
SET NAMES utf8mb4;
USE lab_db;

-- -------------------------------------------------------------
-- 角色：4 个
-- -------------------------------------------------------------
INSERT INTO sys_role (id, role_code, role_name, description, sort_order) VALUES
(1, 'SUPER_ADMIN', '超级管理员', '系统最高权限：用户与角色管理、审计日志', 1),
(2, 'LAB_ADMIN',   '实验室管理员', '设备台账、借用审批、维修派单与验收',   2),
(3, 'REPAIRER',    '维修员',       '接收派单、完成维修',                 3),
(4, 'STUDENT',     '学生',         '查询设备、申请借用、报修',           4);

-- -------------------------------------------------------------
-- 权限：34 个，细到接口/操作级
-- -------------------------------------------------------------
INSERT INTO sys_permission (id, perm_code, perm_name, perm_type, sort_order) VALUES
(1,  'device:list',      '查看设备',     'API', 10),
(2,  'device:create',    '新增设备',     'API', 11),
(3,  'device:update',    '修改设备',     'API', 12),
(4,  'device:delete',    '删除设备',     'API', 13),
(5,  'category:list',    '查看分类',     'API', 20),
(6,  'category:create',  '新增分类',     'API', 21),
(7,  'category:update',  '修改分类',     'API', 22),
(8,  'category:delete',  '删除分类',     'API', 23),
(9,  'borrow:create',    '提交借用',     'API', 30),
(10, 'borrow:mine',      '查看我的借用', 'API', 31),
(11, 'borrow:list',      '查看全部借用', 'API', 32),
(12, 'borrow:approve',   '审批通过',     'API', 33),
(13, 'borrow:reject',    '驳回借用',     'API', 34),
(14, 'borrow:return',    '确认归还',     'API', 35),
(15, 'borrow:cancel',    '撤销借用',     'API', 36),
(35, 'borrow:renew',     '借用续借',     'API', 37),
(36, 'borrow:return-apply', '申请归还',  'API', 38),
(16, 'repair:create',    '提交报修',     'API', 40),
(17, 'repair:mine',      '查看我的报修', 'API', 41),
(18, 'repair:list',      '查看全部工单', 'API', 42),
(19, 'repair:assign',    '维修派单',     'API', 43),
(20, 'repair:complete',  '完成维修',     'API', 44),
(21, 'repair:close',     '验收关闭',     'API', 45),
(22, 'user:list',        '查看用户',     'API', 50),
(23, 'user:create',      '新增用户',     'API', 51),
(24, 'user:update',      '修改用户',     'API', 52),
(25, 'user:delete',      '删除用户',     'API', 53),
(26, 'user:status',      '禁用/启用用户', 'API', 54),
(27, 'user:assign-role', '分配角色',     'API', 55),
(28, 'role:list',        '查看角色',     'API', 60),
(29, 'role:create',      '新增角色',     'API', 61),
(30, 'role:update',      '修改角色',     'API', 62),
(31, 'role:delete',      '删除角色',     'API', 63),
(32, 'role:assign-perm', '分配权限',     'API', 64),
(33, 'permission:list',  '查看权限列表', 'API', 65),
(34, 'log:list',         '查看审计日志', 'API', 70);

-- -------------------------------------------------------------
-- 角色 × 权限
-- -------------------------------------------------------------
INSERT INTO sys_role_permission (role_id, perm_id)
SELECT 1, id FROM sys_permission;                      -- 超管：全部

INSERT INTO sys_role_permission (role_id, perm_id) VALUES
(2, 1), (2, 2), (2, 3), (2, 4),                        -- 设备
(2, 5), (2, 6), (2, 7), (2, 8),                        -- 分类
(2, 11), (2, 12), (2, 13), (2, 14), (2, 35),           -- 借用：查看全部/审批/驳回/归还/续借
(2, 18), (2, 19), (2, 21),                              -- 维修：查看/派单/验收
(2, 34);                                                -- 审计日志

INSERT INTO sys_role_permission (role_id, perm_id) VALUES
(3, 1),                                                 -- 设备：看
(3, 18),                                                -- 维修：查看工单
(3, 20);                                                -- 维修：完成

INSERT INTO sys_role_permission (role_id, perm_id) VALUES
(4, 1), (4, 5),                                         -- 设备、分类：看
(4, 9), (4, 10), (4, 15), (4, 35), (4, 36),              -- 借用：提交/我的/撤销/续借/申请归还
(4, 16), (4, 17);                                       -- 报修：提交/我的

-- -------------------------------------------------------------
-- 演示账号（密码：Admin@123 / Lab@123 / Rep@123 / Stu@123）
-- -------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, email, phone, status, token_version) VALUES
(1, 'admin',    '$2a$10$hwbhzGzjZjS0fLBT5nj/meb4q1icJzqcbXSnd90QR6RIi.uAM3066', '系统管理员', 'admin@lab.edu.cn',    '13800000001', 1, 0),
(2, 'labadmin', '$2a$10$fgiNA7n7EF/ggl4MQkSRweYE4IA/Z3kfNriDF8lvKGshUESDdTkyC', '王老师',     'lab@lab.edu.cn',      '13800000002', 1, 0),
(3, 'repairer', '$2a$10$bZ6BKCMjB0BCmAa6FxYfguPZgpza3mybieCpdIhh.z.ttSryYyaLa', '李师傅',     'repair@lab.edu.cn',   '13800000003', 1, 0),
(4, 'student',  '$2a$10$Qnmnu.CHtcJp05XJgsciB.tENL7BedwQubmNJpd9PVNBc4aIeClW2', '陆同学',     'stu@lab.edu.cn',      '13800000004', 1, 0),
(5, 'student2', '$2a$10$OSEgaNpYQjjMPqPvg2k1LuQrs3Qmq.LZslfdpGfFdwlfLDaPtiBl2', '张同学',     'stu2@lab.edu.cn',     '13800000005', 1, 0);

INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1), (2, 2), (3, 3), (4, 4), (5, 4);

-- -------------------------------------------------------------
-- 设备分类与设备
-- -------------------------------------------------------------
INSERT INTO category (id, name, description) VALUES
(1, '光学显微镜', '生物、材料观察用'),
(2, '电子测量',   '示波器、信号源等'),
(3, '离心分离',   '样品离心、分离');

INSERT INTO device (id, asset_no, name, model, location, category_id, status, remark) VALUES
(1, 'MIC-001', '生物显微镜',       'Nikon Eclipse E100', 'A-101', 1, 'AVAILABLE', NULL),
(2, 'MIC-002', '生物显微镜',       'Olympus CX23',       'A-101', 1, 'REPAIRING',  '目镜模糊待修'),
(3, 'OSC-001', '数字示波器',       'Tektronix TBS1102',  'B-203', 2, 'BORROWED',   NULL),
(4, 'SIG-001', '函数信号发生器',   'GW Instek AFG-2105', 'B-203', 2, 'AVAILABLE',  NULL),
(5, 'CEN-001', '高速离心机',       '湘仪 H1850',         'C-105', 3, 'REPAIRING',  '运行异响'),
(6, 'CEN-002', '台式离心机',       '湘仪 L500',          'C-105', 3, 'AVAILABLE',  NULL);

-- -------------------------------------------------------------
-- 借用单：覆盖 5 种状态，便于演示状态机与分页搜索
-- -------------------------------------------------------------
INSERT INTO borrow_order
(id, order_no, device_id, user_id, purpose, status, approve_by, approve_at, reject_reason, due_at, return_at, created_at) VALUES
(1, 'BO20261130000001', 3, 4, '电路实验课测波形', 'BORROWED', 2, DATE_SUB(NOW(), INTERVAL 2 DAY), NULL,
    DATE_ADD(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 'BO20261130000002', 1, 5, '细胞观察实验',     'PENDING',  NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(3, 'BO20261128000003', 6, 4, '样品离心分离',     'RETURNED', 2, DATE_SUB(NOW(), INTERVAL 3 DAY), NULL,
    DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(4, 'BO20261125000004', 2, 5, '微生物观察',       'REJECTED', 2, DATE_SUB(NOW(), INTERVAL 5 DAY),
    '该设备正在维修，暂不可借', NULL, NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5, 'BO20261130000005', 4, 4, '课程设计调试',     'CANCELLED', NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 HOUR));

-- -------------------------------------------------------------
-- 维修工单：覆盖 REPORTED / ASSIGNED / CLOSED
-- -------------------------------------------------------------
INSERT INTO repair_ticket
(id, ticket_no, device_id, reporter_id, assignee_id, fault_desc, status, assigned_at, fixed_at, closed_at, repair_result, created_at) VALUES
(1, 'RP20261130000001', 5, 4, NULL, '开机后异响，转速不稳', 'REPORTED', NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(2, 'RP20261130000002', 2, 5, 3,    '目镜模糊，调焦无效',   'ASSIGNED', DATE_SUB(NOW(), INTERVAL 3 HOUR), NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 6 HOUR)),
(3, 'RP20261127000003', 6, 5, 3,    '离心机不启动',         'CLOSED', DATE_SUB(NOW(), INTERVAL 4 DAY),
    DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), '更换电源保险丝，已恢复正常', DATE_SUB(NOW(), INTERVAL 4 DAY));

-- -------------------------------------------------------------
-- 审计日志样例
-- -------------------------------------------------------------
INSERT INTO operation_log (user_id, username, action, target_type, target_id, detail, ip, created_at) VALUES
(2, 'labadmin', 'BORROW_APPROVE', 'BORROW_ORDER', 1, '审批通过借用单 BO20261130000001', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 'labadmin', 'BORROW_REJECT',  'BORROW_ORDER', 4, '驳回借用单：设备维修中',           '127.0.0.1', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, 'repairer', 'REPAIR_COMPLETE', 'REPAIR_TICKET', 3, '完成维修：更换电源保险丝',       '127.0.0.1', DATE_SUB(NOW(), INTERVAL 3 DAY));
