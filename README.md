# 实验室设备借用与维修管理系统

> 后端期末项目 · Spring Boot 3 + Vue 3 + MySQL · 前后端分离 + RBAC 权限管理
> 状态：已完成（后端 74 个用例全绿，Service 行覆盖率 68.5%）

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
| 陆佳涛 | 24219111219 | 认证与安全、RBAC 权限、测试与文档 | `backend` 的 `auth`、`security`、`module/system`，`docs/`、`db/` | 50% |
| 王子乔 | 24219111224 | 设备域、借用与维修流转、前端与联调 | `backend` 的 `module/device`、`module/borrow`、`module/repair`，`frontend/` | 50% |

> 详细任务划分、每个任务的验收标准与演示讲解点见 [`docs/任务分工.md`](docs/任务分工.md)。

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

### 4.1 部署结构

```mermaid
flowchart LR
    B["浏览器"] --> V["Vue 3 + Element Plus<br/>Vite Dev Server :5173"]
    V -->|"axios /api 代理"| S["Spring Boot :8080"]
    S --> F["Spring Security 过滤器链<br/>JwtAuthenticationFilter"]
    F --> C["Controller<br/>只接参 + 返回"]
    C --> SV["Service<br/>业务规则 / 事务 / 归属校验"]
    SV --> M["Mapper<br/>MyBatis-Plus"]
    M --> DB[("MySQL 8<br/>lab_db 10 张表")]
    S -.-> DOC["SpringDoc<br/>/swagger-ui.html"]
```

### 4.2 后端包结构

```
com.lab
├── common        统一返回 Result、错误码、业务异常、全局异常处理
├── config        Security / MyBatis-Plus 分页 / OpenAPI
├── security      JWT 签发解析、认证过滤器、当前用户、权限工具
└── module
    ├── auth      注册、登录、退出、当前用户
    ├── system    用户、角色、权限管理
    ├── device    分类、设备台账
    ├── borrow    借用单与状态机
    └── repair    维修工单与状态机
```

### 4.3 一次请求的完整链路（登录 → 携带 Token → 权限校验）

```mermaid
sequenceDiagram
    participant U as 浏览器
    participant F as JwtAuthenticationFilter
    participant C as Controller
    participant S as Service
    participant D as MySQL

    U->>C: POST /api/auth/login（用户名、密码）
    C->>S: AuthService.login()
    S->>D: 按 username 查用户
    D-->>S: BCrypt 密文
    S->>S: passwordEncoder.matches() 校验
    S-->>U: JWT（sub=用户 id，tv=token_version）

    U->>F: GET /api/devices + Authorization: Bearer <token>
    F->>F: 验签、验过期
    F->>D: 查用户，比对 token_version
    D-->>F: 用户 + 版本号
    F->>D: 装载角色与权限码
    F->>C: 放入 SecurityContext 后放行
    C->>C: @PreAuthorize("hasAuthority('device:list')")
    C->>S: DeviceService.page()
    S->>D: 分页查询
    D-->>U: {code, message, data}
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

界面截图：

![登录](docs/screenshots/06-login.png)
![设备台账](docs/screenshots/07-devices.png)
![借用审批](docs/screenshots/08-approvals.png)

## 8. 接口文档

启动后端后访问：<http://localhost:8080/swagger-ui.html>

![Swagger 接口文档](docs/screenshots/01-swagger-ui.png)

接口清单（含权限码）见 [`docs/接口清单.md`](docs/接口清单.md)。

## 9. 本地运行步骤

环境要求：JDK 21、MySQL 8、Node 18+（前端）。目标：15 分钟内跑起来。

### 9.1 建库

```bash
mysql -u root -p < db/schema.sql
mysql -u root -p < db/data.sql
```

### 9.2 配置数据库账号

后端默认读环境变量，本地开发也可以新建 `backend/application-local.yml`（已在 .gitignore 中，不会被提交）：

```yaml
spring:
  datasource:
    username: lab_app
    password: 你的数据库密码
```

模板见 `backend/.env.example`。

### 9.3 启动后端

```bash
cd backend
mvn package -DskipTests      # 首次会下载依赖
java -jar target/lab-equipment-0.0.1-SNAPSHOT.jar
```

也可以直接双击 `scripts\02-start-backend.cmd`（已内置 JDK 21 路径）。

启动成功后接口文档在 <http://localhost:8080/swagger-ui.html>。

### 9.4 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端地址 <http://localhost:5173>。一键脚本：`scripts\03-start-frontend.cmd`。

> 注意：本机 MySQL 是手动启动的独立进程，重启电脑后先跑 `scripts\01-start-mysql.cmd`。

## 10. 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 超级管理员 | admin | Admin@123 |
| 实验室管理员 | labadmin | Lab@123 |
| 维修员 | repairer | Rep@123 |
| 学生 A | student | Stu@123 |
| 学生 B | student2 | Stu@123 |

## 11. 测试说明

一条命令运行全部测试：

```bash
cd backend
mvn test
```

当前状态：**74 个用例全部通过**，Service 层行覆盖率 **68.5%**（406 / 593 行），分支覆盖率 53.2%。

![覆盖率报告](docs/screenshots/05-coverage.png)

| 测试类 | 用例数 | 覆盖内容 |
|---|---|---|
| `AuthServiceTest` | 8 | 注册成功/重复用户名/弱密码、登录成功/密码错误/账号禁用、退出后 token_version+1、当前用户信息 |
| `AuthControllerTest` | 3 | 登录返回 token、缺参返回 400、当前用户接口返回权限列表 |
| `JwtTokenProviderTest` | 5 | 签发后解析出 sub/tv、过期秒数换算、篡改签名/异密钥/已过期三种伪造均被拒 |
| `PasswordPolicyTest` | 4 | 合法密码、空值、纯数字纯字母、长度越界、提示文案与规则一致 |
| `PageQueryTest` | 2 | page 小于 1 归一到第 1 页、size 越界时用默认值或截断到上限 |
| `UserServiceTest` | 7 | 重复用户名、弱密码、不能删除自己、禁用用户时 token_version+1、角色 id 重复不误报、列表角色批量取回 |
| `RoleServiceTest` | 3 | 内置角色不可删、角色下有用户不可删、分配不存在的权限被拒 |
| `PermissionServiceTest` | 1 | 权限列表返回权限码与类型 |
| `DeviceServiceTest` | 14 | 分页筛选、size 上限截断、空页不查分类表、非法状态参数、资产号重复、分类不存在、借出中不可删、分类下有设备不可删 |
| `CategoryServiceTest` | 6 | 新增/修改重名冲突、分类不存在、空分类可删 |
| `BorrowServiceTest` | 10 | 设备不可借、提交后设备置借出、审批/驳回/领用、只能撤销自己的单、已归还不能再归还、超期自动标记 |
| `RepairServiceTest` | 11 | 设备不存在/已报废/重复报修、派单给不存在的维修员、派单给非维修员被拒、只能完成派给自己的工单、关闭后设备回可借 |

覆盖率说明：本机项目路径含中文，JaCoCo 的 agent 写数据文件会失败，因此把 `backend` 复制到英文路径下执行 `mvn test` 生成报告（工具不限，任务书允许）。

## 12. 附加分申请

任务书要求之外，本项目还做了以下三块工作，理由与位置如下：

**（1）借用单超期自动标记**。数据模型里画了 `BORROWED --> OVERDUE` 这条流转，但原先没有任何代码会把单子置成 `OVERDUE`，前端 `Approvals.vue` / `MyBorrows.vue` 里的「已逾期」标签永远不可达。现补上 `module/borrow/task/BorrowOverdueTask`，每小时扫一次 `due_at` 已过且仍为 `BORROWED` 的单子，走 `BorrowService.markOverdue()` 统一置为 `OVERDUE`（仍经过 `BorrowStatus.canTransferTo` 校验），`LabApplication` 加 `@EnableScheduling` 让定时任务真正生效。

**（2）列表接口的工程化收口**。
- 分页参数统一由 `com.lab.common.PageQuery` 收口：`page < 1` 归一到 1，`size` 限定在 1~100，防止 `?size=1000000` 把整张表读进内存；
- 设备列表原先每翻一页都 `selectList(null)` 拉全部分类，改为按本页记录的 `category_id` 精确查询，空页直接短路；
- 用户列表原先每条记录单独查一次角色（一页 10 条 = 11 条 SQL），改为批量取回，固定 2 条。

**（3）补测试并修缺陷**。用例数 55 → 74，Service 行覆盖率 62.0% → 68.5%。过程中修掉四个真实缺陷：`RepairService.assign()` 不校验被指派人是否为维修员（派给学生后工单永久卡死）、`UserService.updateStatus()` 缺 `@Transactional`（禁用后旧会话可能仍然有效）、`checkRolesExist` 在角色 id 重复时误报、`UserService` 角色校验方法体与签名挤在同一行。

未实现：WebSocket 实时通知、Redis 缓存、操作审计日志。

## 13. 第三方代码声明

- 认证模块参考本人课程作业《创新作业（JWT 自学）》的实现思路，已重构为 RBAC 版本。
- 未使用 RuoYi、JeecgBoot 等现成后台脚手架。

## 14. AI 使用说明与核心 prompt

使用的工具、涉及模块、每条核心 prompt 的原文以及 AI 输出被本人改动的地方，集中写在 [`docs/prompts.md`](docs/prompts.md)，共计 4 条 prompt，分别对应认证与 JWT、RBAC 权限校验、状态机与业务流转、前端页面与联调。

概括：AI 用于生成模板代码与查资料；凡涉及业务规则、权限边界、状态机跳转的部分都经逐段调整，并配有对应单元测试。
