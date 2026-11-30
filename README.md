# 实验室设备借用与维修管理系统

> 后端期末项目 · Spring Boot 3 + Vue 3 + MySQL · 前后端分离 + RBAC 权限管理
> 状态：开发中（骨架阶段）

## 1. 项目简介

高校实验室里有大量仪器设备（显微镜、示波器、离心机等），目前的借用登记靠纸质表格或微信群，存在三个问题：**谁借走了什么设备查不到**、**审批靠口头、责任不清**、**设备坏了没人跟进修**。

本系统面向 **学生、实验室管理员、维修员** 三类使用者，解决：

- 设备台账与可借状态的可视化查询（分类、关键字、状态筛选）；
- 借用的申请 → 审批 → 领用 → 归还全流程留痕，非法状态跳转由后端拒绝；
- 设备故障的上报 → 派单 → 维修 → 验收闭环；
- 基于 RBAC 的权限控制，学生只能看到自己的单据，管理员才能审批。

## 2. 团队与分工表

| 姓名 | 学号 | 负责模块 | 主要文件/目录 | 贡献比例 |
|---|---|---|---|---|
| 陆佳涛 | 24219111219 | 后端全部模块 / 前端 / 测试与文档 | `backend/`、`frontend/`、`docs/`、`db/` | 100% |
| （如有队友） | — | — | — | 0% |

> 分工表必须与 Git 提交记录一致。

## 3. 技术栈

| 层次 | 技术 | 版本 |
|---|---|---|
| JDK | OpenJDK | 21 |
| 后端框架 | Spring Boot | 3.5.8 |
| 安全 | Spring Security + jjwt | 6.5.x / 0.12.3 |
| ORM | MyBatis-Plus | 3.5.14 |
| 数据库 | MySQL | 8.4.9 |
| 接口文档 | SpringDoc OpenAPI (Swagger UI) | 2.8.x |
| 测试 | JUnit 5 + Mockito + MockMvc + H2 | — |
| 覆盖率 | JaCoCo | 0.8.12 |
| 前端 | Vue 3 + Vite + Element Plus + axios | — |

## 4. 系统架构

（待补：系统架构图、后端分层图、登录→鉴权时序图；素材见 `docs/数据模型.md` 与 `docs/接口清单.md`）

```
浏览器 ──► Vue 3 (Vite dev server) ──► Spring Boot
                                        ├── Security 过滤器链 (JWT)
                                        ├── Controller ──► Service ──► Mapper
                                        └── MySQL 8 (lab_db)
```

## 5. RBAC 设计

4 个角色：`SUPER_ADMIN`（超级管理员）、`LAB_ADMIN`（实验室管理员）、`REPAIRER`（维修员）、`STUDENT`（学生）。

权限矩阵见 [`docs/权限矩阵.md`](docs/权限矩阵.md)，权限校验实现位置：

- 入口：`security/JwtAuthenticationFilter`（解析 token、校验 `token_version`、装载权限）
- 方法级：`@PreAuthorize("hasAuthority('borrow:approve')")`（`@EnableMethodSecurity` 开启）
- 数据归属：`Service` 层校验 `owner_id == currentUserId`

## 6. 数据库设计

10 张表，ER 图与字段说明见 [`docs/数据模型.md`](docs/数据模型.md)；建表脚本 [`db/schema.sql`](db/schema.sql)，种子数据 [`db/data.sql`](db/data.sql)。

## 7. 功能清单

| 角色 | 已实现功能 |
|---|---|
| 学生 | 注册/登录/退出、查设备、提交借用、撤销借用、查我的借用、报修、查我的报修 |
| 实验室管理员 | 设备与分类的增删改查、审批/驳回借用、确认归还、维修派单与验收 |
| 维修员 | 查看派给自己的工单、完成维修 |
| 超级管理员 | 用户管理（增删改查/禁用/分配角色）、角色管理（增删改查/分配权限）、审计日志 |

> 未完成项将在每次提交后更新。

## 8. 接口文档

启动后端后访问：<http://localhost:8080/swagger-ui.html>

接口清单（含权限码）见 [`docs/接口清单.md`](docs/接口清单.md)。

## 9. 本地运行步骤

（待补，目标：教师按本文 15 分钟内跑起来）

```bash
# 1. 建库（MySQL 8，账号密码按本机修改）
mysql -u root -p < db/schema.sql
mysql -u root -p < db/data.sql

# 2. 启动后端
cd backend && ./mvnw spring-boot:run

# 3. 启动前端
cd frontend && npm install && npm run dev
```

## 10. 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 超级管理员 | admin | Admin@123 |
| 实验室管理员 | labadmin | Lab@123 |
| 维修员 | repairer | Rep@123 |
| 学生 A | student | Stu@123 |
| 学生 B | student2 | Stu@123 |

## 11. 测试说明

（待补：`./mvnw test` 命令、22 个用例清单、JaCoCo 覆盖率截图）

## 12. 附加分申请

（待补：WebSocket 通知 / Redis 缓存 / 操作审计日志）

## 13. 第三方代码声明

- 认证模块参考本人课程作业《创新作业（JWT 自学）》的实现思路，已重构为 RBAC 版本。
- 未使用 RuoYi、JeecgBoot 等现成后台脚手架。

## 14. AI 使用说明与核心 prompt

（待补：使用的 AI 工具、涉及模块、核心 prompt 原文与对应文件；详见 `docs/prompts.md`）
