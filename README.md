# 实验室设备借用与维修管理系统

<p>
  <img src="https://img.shields.io/badge/Spring%20Boot-3.5.8-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/JDK-21-007396?logo=openjdk&logoColor=white" alt="JDK" />
  <img src="https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white" alt="MySQL" />
  <img src="https://img.shields.io/badge/Vue-3-42B883?logo=vuedotjs&logoColor=white" alt="Vue" />
  <img src="https://img.shields.io/badge/tests-127%20passed-brightgreen" alt="tests" />
<img src="https://img.shields.io/badge/service%20coverage-77.5%25-brightgreen" alt="coverage" />
  <img src="https://img.shields.io/badge/PRs-7%20merged-blue" alt="PRs" />
</p>

> 后端期末项目 · Spring Boot 3 + Vue 3 + MySQL · 前后端分离 + RBAC 权限管理
> 状态：已完成（后端 127 个用例全绿，Service 行覆盖率 77.5%）

![设备台账](docs/screenshots/07-devices.png)

## 目录

- [0. 先看这七点](#0-先看这七点)
- [1. 项目简介](#1-项目简介)
- [2. 团队与分工表](#2-团队与分工表)
- [3. 技术栈](#3-技术栈)
- [4. 系统架构](#4-系统架构)
- [5. RBAC 设计](#5-rbac-设计)
- [6. 数据库设计](#6-数据库设计)
- [7. 功能清单与界面](#7-功能清单与界面)
- [8. 接口文档](#8-接口文档)
- [9. 本地运行步骤](#9-本地运行步骤)
- [10. 演示账号](#10-演示账号)
- [11. 测试说明](#11-测试说明)
- [12. 附加分申请](#12-附加分申请)
- [13. 第三方代码声明](#13-第三方代码声明)
- [14. AI 使用说明与核心 prompt](#14-ai-使用说明与核心-prompt)
- [15. 已知限制](#15-已知限制)

## 0. 先看这七点

如果只看一分钟，这七件事是这个项目跟"能跑就行"的区别：

1. **退出登录是真的退出**。JWT 负载里带 `token_version`，退出 / 禁用后版本号 +1，旧 Token 下一次请求就是 401，而不是前端删掉 localStorage 装作退出；角色权限每次请求都从库里实时装载，管理员改权限后下一次请求立即生效。
2. **权限在后端拦住**。36 个接口级权限码，`@PreAuthorize("hasAuthority('borrow:approve')")` 校验；用 Postman 绕过前端直接调，照样 403。
3. **改 id 越不了权**。学生撤销别人的借用单会被 Service 的归属校验拦下，返回 403，不是"前端藏了按钮"。
4. **状态机有唯一出口**。借用 8 态、维修 5 态的合法跳转集中在枚举的 `canTransferTo`，非法跳转统一 400，新增状态只改一处。
5. **异常不出堆栈**。统一返回 `{code, message, data}`；参数错误 400、未登录 401、无权限 403、接口不存在 404、方法不支持 405，兜底 500 只写日志。
6. **测试是补出来的，不是凑数的**。127 个用例，Service 行覆盖率 77.5%，过程中修掉十个真实缺陷（见 [第 12 节](#12-附加分申请)）。
7. **同一台设备只能被一个人抢到**。借用提交用设备状态 CAS 抢占、单据流转用状态机 CAS、`Idempotency-Key` 防重复提交、令牌桶限流防撞库、设备查询带穿透/击穿/雪崩防护的本地缓存，20 并发实测只成功 1 单（见 [`docs/并发安全设计.md`](docs/并发安全设计.md)）。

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

> 详细任务划分、每个任务的验收标准与演示讲解点见 [`docs/任务分工.md`](docs/任务分工.md)；现场演示流程见 [`docs/现场演示说明书.docx`](docs/现场演示说明书.docx)；**从启动到逐幕操作的手把手教程**见 [`docs/演示教程.md`](docs/演示教程.md)（同目录另有 `.docx` / `.pdf` 打印版）；并发安全设计与压测见 [`docs/并发安全设计.md`](docs/并发安全设计.md)。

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

![系统架构图](docs/screenshots/02-system-architecture.png)

<details>
<summary>Mermaid 源码（可编辑）</summary>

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
</details>

### 4.2 后端包结构

```
com.lab
├── common        统一返回 Result、错误码、业务异常、全局异常处理、分页参数收口、限流（ratelimit）、本地缓存（cache）
├── config        Security / MyBatis-Plus 分页 / OpenAPI / Jackson
├── security      JWT 签发解析、认证过滤器、当前用户、权限工具
└── module
    ├── auth      注册、登录、退出、当前用户
    ├── system    用户、角色、权限管理
    ├── device    分类、设备台账
    ├── borrow    借用单与状态机（含逾期定时任务）
    └── repair    维修工单与状态机
```

### 4.3 一次请求的完整链路（登录 → 携带 Token → 权限校验）

![登录 → 携带 Token → 权限校验时序图](docs/screenshots/03-request-sequence.png)

<details>
<summary>Mermaid 源码（可编辑）</summary>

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
</details>

## 5. RBAC 设计

4 个角色：`SUPER_ADMIN`（超级管理员）、`LAB_ADMIN`（实验室管理员）、`REPAIRER`（维修员）、`STUDENT`（学生），36 个接口级权限码。

权限矩阵见 [`docs/权限矩阵.md`](docs/权限矩阵.md)，权限校验实现位置：

- 入口：`security/JwtAuthenticationFilter`（解析 token、校验 `token_version`、装载权限）
- 方法级：`@PreAuthorize("hasAuthority('borrow:approve')")`（`@EnableMethodSecurity` 开启）
- 数据归属：`Service` 层校验 `owner_id == currentUserId`

| 角色 | 能力边界 | 演示账号 |
|---|---|---|
| 超级管理员 | 用户、角色、权限、审计日志 | admin / Admin@123 |
| 实验室管理员 | 设备台账、借用审批、维修派单与验收 | labadmin / Lab@123 |
| 维修员 | 只处理派给自己的维修工单 | repairer / Rep@123 |
| 学生 | 查设备、申请借用、报修（只能看自己的单据） | student / Stu@123 |

## 6. 数据库设计

10 张表：RBAC 5 张 + 业务 4 张 + 审计日志 1 张。ER 图与字段说明见 [`docs/数据模型.md`](docs/数据模型.md)；建表脚本 [`db/schema.sql`](db/schema.sql)，种子数据 [`db/data.sql`](db/data.sql)。

![数据库 ER 图](docs/screenshots/04-er-diagram.png)

<details>
<summary>Mermaid 源码（可编辑）</summary>

```mermaid
erDiagram
    SYS_USER ||--o{ SYS_USER_ROLE : "分配"
    SYS_ROLE ||--o{ SYS_USER_ROLE : "被分配"
    SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : "包含"
    SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : "被授予"
    CATEGORY ||--o{ DEVICE : "分类"
    DEVICE ||--o{ BORROW_ORDER : "被借用"
    SYS_USER ||--o{ BORROW_ORDER : "申请"
    DEVICE ||--o{ REPAIR_TICKET : "报修"
    SYS_USER ||--o{ REPAIR_TICKET : "上报/处理"
```
</details>

## 7. 功能清单与界面

| 角色 | 已实现功能 |
|---|---|
| 学生 | 注册/登录/退出、查设备、提交借用、撤销借用、续借、查我的借用、报修、查我的报修 |
| 实验室管理员 | 设备与分类的增删改查、审批/驳回借用、确认领用与归还、维修派单与验收 |
| 维修员 | 查看派给自己的工单、完成维修 |
| 超级管理员 | 用户管理（增删改查/禁用/分配角色）、角色管理（增删改查/分配权限）、操作日志 |
| 并发安全（全局） | 设备状态 CAS 防超借、`Idempotency-Key` 幂等提交、单据状态机 CAS、令牌桶限流（登录/提交借用）、设备查询本地缓存（穿透/击穿/雪崩防护） |

> 未完成项将在每次提交后更新。

| 登录（分角色演示账号） | 设备台账（学生视角） |
|---|---|
| ![登录](docs/screenshots/06-login.png) | ![设备台账](docs/screenshots/07-devices.png) |

| 借用审批（管理员） | 维修工单（维修员） |
|---|---|
| ![借用审批](docs/screenshots/08-approvals.png) | ![维修工单](docs/screenshots/09-repairs.png) |

| 用户管理（超管） | 角色权限（36 个权限点） |
|---|---|
| ![用户管理](docs/screenshots/10-users.png) | ![角色权限](docs/screenshots/11-roles.png) |

> 学生访问管理员页面会被路由守卫挡到 403 页；即使手动发请求，后端同样返回 403。

> 前端界面采用深色极光风登录页 + 玻璃拟态工作台：侧栏图标导航、顶栏实时时钟与用户胶囊、页面切换过渡、卡片/表格/对话框/分页统一主题（`frontend/src/styles/premium.css` + `layout/AppLayout.vue` + `views/Login.vue`），未新增任何第三方依赖。

## 8. 接口文档

启动后端后访问：<http://localhost:8080/swagger-ui.html>

![Swagger 接口文档](docs/screenshots/01-swagger-ui.png)

接口清单（含权限码、错误码与分页结构）见 [`docs/接口清单.md`](docs/接口清单.md)。

### 8.1 演示辅助页面（本地）

前端开发服务器（`npm run dev`，5173）和后端（8080）启动后，可用以下页面做答辩演示；三页与前端系统之间可通过页面上的“演示切换”导航互相跳转：

- 后端接口台：<http://localhost:5173/backend-console.html> —— Swagger UI（深色主题）+ 演示助手（快速登录自动填 token、按角色 5 步验证、认证流程、角色对照、全部 22 步）。
- 演示台（详细版）：<http://localhost:5173/demo-console.html> —— 卡片式逐步验证，显示每一步的请求、预期和返回 JSON。
- 原生 Swagger：<http://localhost:8080/swagger-ui/index.html>。

这两个页面只是演示/自测工具，不改变后端业务接口；覆盖率截图同时放在 `frontend/public/coverage.png` 供导航查看。

## 9. 本地运行步骤

环境要求：JDK 21、MySQL 8、Node 18+（前端）。目标：15 分钟内跑起来。

### 9.1 建库

```bash
mysql -u root -p < db/schema.sql    # 建库 lab_db + 10 张表（可重复执行）
mysql -u root -p < db/data.sql      # 种子数据：4 角色 / 36 权限 / 5 账号 / 6 设备
```

### 9.2 创建数据库账号

`schema.sql` 只建表不建账号（避免密码进仓库），用 root 执行一次：

```bash
mysql -u root -p < db/create-app-user.sql   # 默认密码 ChangeMe_123456，请自行修改
```

### 9.3 配置数据库密码

后端从 `application-local.yml` 或环境变量读连接信息。两种方式任选：

**方式一：配置文件（推荐）**

```bash
cd backend
copy application-local.example.yml application-local.yml   # Windows
# cp application-local.example.yml application-local.yml   # macOS / Linux
```

然后编辑 `application-local.yml`，把 `password` 改成上一步设置的密码。
该文件已在 `.gitignore` 中，不会被提交。

**方式二：环境变量**

```bash
set DB_USERNAME=lab_app
set DB_PASSWORD=ChangeMe_123456
```

模板见 `backend/.env.example` 与 `backend/application-local.example.yml`。


### 9.4 启动后端

```bash
cd backend
mvn package -DskipTests      # 首次会下载依赖
java -jar target/lab-equipment-0.0.1-SNAPSHOT.jar
```

也可以直接双击 `scripts\02-start-backend.cmd`（会自动探测本机 JDK 21 / IDEA 自带 JBR，也可用环境变量 `JAVA_HOME` / `ZUOYE_JAVA_HOME` 指定）。

启动成功后接口文档在 <http://localhost:8080/swagger-ui.html>。

### 9.5 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端地址 <http://localhost:5173>。一键脚本：`scripts\03-start-frontend.cmd`（自动探测 Node，也可用环境变量 `NODE_DIR` 指定）。

> 注意：MySQL 是手动启动的独立进程，重启电脑后先跑 `scripts\01-start-mysql.cmd`（自动探测 MySQL 安装目录与数据目录，也可用 `ZUOYE_MYSQL_HOME` / `ZUOYE_MYSQL_DATADIR` 指定）。

> ⚠️ 换电脑时：`scripts\01~03` 会自动探测 JDK 17+、Node、MySQL 的常见安装位置；找不到时按提示设置上面提到的环境变量，或直接改脚本里对应的路径。
> 只想跑起来看效果的话，也可以完全不用脚本：`mvn spring-boot:run` + `npm run dev`。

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

当前状态：**127 个用例全部通过**；Service 层行覆盖率 **77.5%**（585 / 755 行）、Service 层分支覆盖率 **63.6%**（164 / 258），全项目行覆盖率 **67.2%**（811 / 1206 行）、全项目分支覆盖率 **58.8%**（247 / 420）。

![覆盖率报告](docs/screenshots/05-coverage.png)

| 测试类 | 用例数 | 覆盖内容 |
|---|---|---|
| `AuthServiceTest` | 8 | 注册成功/重复用户名/弱密码、登录成功/密码错误/账号禁用、退出后 token_version+1、当前用户信息 |
| `AuthControllerTest` | 3 | 登录返回 token、缺参返回 400、当前用户接口返回权限列表 |
| `JwtTokenProviderTest` | 5 | 签发后解析出 sub/tv、过期秒数换算、篡改签名/异密钥/已过期三种伪造均被拒 |
| `PasswordPolicyTest` | 4 | 合法密码、空值、纯数字纯字母、长度越界、提示文案与规则一致 |
| `PageQueryTest` | 2 | page 小于 1 归一到第 1 页、size 越界时用默认值或截断到上限 |
| `GlobalExceptionHandlerTest` | 6 | 业务异常/参数校验/越权/未知接口 404/方法不支持 405/请求体不是合法 JSON 回 400 的状态码与提示 |
| `UserServiceTest` | 11 | 重复用户名、弱密码、不能删除自己、禁用用户时 token_version+1、角色 id 重复不误报、列表角色批量取回、删/禁最后一个超管被拒 |
| `RoleServiceTest` | 7 | 内置角色不可删、角色下有用户不可删、分配不存在的权限被拒、重复权限只插一次、角色编码重复被拒、列表批量拼装 |
| `PermissionServiceTest` | 1 | 权限列表返回权限码与类型 |
| `DeviceServiceTest` | 14 | 分页筛选、size 上限截断、空页不查分类表、非法状态参数、资产号重复、分类不存在、借出中不可删、分类下有设备不可删（本地缓存 mock 直通） |
| `CategoryServiceTest` | 6 | 新增/修改重名冲突、分类不存在、空分类可删 |
| `BorrowServiceTest` | 26 | 设备不可借、提交后设备置借出（CAS）、CAS 抢占失败拒绝、幂等重放/幂等键冲突/超长键/唯一键冲突、审批/驳回/领用、只能撤销自己的单、已归还不能再归还、已归还/已审批重复操作被拒、并发审批 409、单据不存在返回 404、归还后设备回可借（含逾期单归还）、超期自动标记、续借顺延应还日期、续借次数上限与非借出状态拒绝 |
| `TokenBucketRateLimiterTest` | 5 | 令牌桶突发、窗口补充、不同 key 隔离、非法配置放行、reset |
| `RateLimitAspectTest` | 4 | IP 维度超限 429、`X-Forwarded-For` 取首个 IP、登录按 IP+用户名分桶（大小写归一）、USER 维度无登录上下文归 anonymous |
| `LocalQueryCacheTest` | 5 | 命中与 evictAll、空值缓存（穿透）、异常不缓存、并发 single-flight（击穿）、TTL 抖动与过期重载 |
| `DeviceCacheEvictInterceptorTest` | 3 | 设备表写操作失效缓存、其他表写操作不影响缓存、事务内延迟到事务结束再失效 |
| `RepairServiceTest` | 12 | 设备不存在/已报废/已借出/重复报修、派单给不存在的维修员、派单给非维修员被拒、只能完成派给自己的工单、关闭后设备回可借 |
| `OperationLogServiceTest` | 5 | 写入字段与 IP 取值、`X-Forwarded-For` 取首个地址、匿名请求跳过、分页参数收口与 VO 映射、筛选条件空值 |

覆盖率说明：本机项目路径含中文，JaCoCo 的 agent 写数据文件会失败，因此把 `backend` 复制到英文路径下执行 `mvn test` 生成报告（工具不限，任务书允许）。报告位于 `backend/target/site/jacoco/index.html`，其中 **Missed Branches / Cov.** 两列就是分支覆盖率；点进包和类还能看到每个 `if`/`switch` 分支的命中情况。

## 12. 附加分申请

任务书要求之外，本项目还做了以下三块工作，理由与位置如下：

**（1）借用单超期自动标记**。数据模型里画了 `BORROWED --> OVERDUE` 这条流转，但原先没有任何代码会把单子置成 `OVERDUE`，前端 `Approvals.vue` / `MyBorrows.vue` 里的「已逾期」标签永远不可达。现补上 `module/borrow/task/BorrowOverdueTask`，每小时扫一次 `due_at` 已过且仍为 `BORROWED` 的单子，走 `BorrowService.markOverdue()` 统一置为 `OVERDUE`（仍经过 `BorrowStatus.canTransferTo` 校验），`LabApplication` 加 `@EnableScheduling` 让定时任务真正生效。

**（2）列表接口的工程化收口**。
- 分页参数统一由 `com.lab.common.PageQuery` 收口：`page < 1` 归一到 1，`size` 限定在 1~100，防止 `?size=1000000` 把整张表读进内存；
- 设备列表原先每翻一页都 `selectList(null)` 拉全部分类，改为按本页记录的 `category_id` 精确查询，空页直接短路；
- 用户列表原先每条记录单独查一次角色（一页 10 条 = 11 条 SQL），改为批量取回，固定 2 条。

**（3）补测试并修缺陷**。用例数 55 → 127，Service 行覆盖率 62.0% → 77.5%，分支覆盖率 53.2% → 63.6%。过程中修掉十个真实缺陷：

1. `RepairService.assign()` 不校验被指派人是否为维修员——派给普通学生后对方没有 `repair:complete` 权限，工单会永久卡在 ASSIGNED；
2. `UserService.updateStatus()` 缺 `@Transactional`——「改状态 + 递增 token_version」两次写库不在同一事务里，禁用可能不生效；
3. `checkRolesExist` / `assignPermissions` 在入参 id 重复时误报「存在不存在的角色/权限 id」；
4. `RoleService.list()` 逐角色 N+1（每个角色 3 条 SQL），改为 3 条批量查询；
5. 访问不存在的接口被 `GlobalExceptionHandler` 兜成 500 并打印堆栈，改为 404 / 405；
6. `RepairService.create()` 允许给已借出（BORROWED）的设备报修，会与借用归还争抢设备状态；
7. `UserService.delete()` / `updateStatus()` 允许把系统里最后一个可登录的超级管理员删掉或禁用，之后再也无人能管理系统；
8. `spring.jackson.date-format` 只对 `java.util.Date` 生效，时间字段实际被序列化成 `2026-11-27T22:59:41`（带 `T`、可能带纳秒），前端直接展示难看、用 `new Date()` 解析在部分浏览器里还是 `Invalid Date`——补 `config/JacksonConfig` 显式注册 `LocalDateTime`/`LocalDate` 序列化器；
9. 请求体不是合法 JSON（或字段类型写错）时落到兜底分支回 500 并打整段堆栈，改为 400 `1001` 并给出可读提示。
10. 单据被自动标记为 `OVERDUE` 之后，`Approvals.vue` 仍只对 `BORROWED` 渲染「归还」按钮——后端状态机允许 `OVERDUE → RETURNED`，界面上却没法点，逾期单只能等后台改库，改为 `BORROWED / OVERDUE` 都显示归还按钮。

前端另修两处体验缺陷：`ElMessageBox` 未接住取消操作导致控制台出现 `Uncaught (in promise) cancel`；401 拦截后跳登录页丢掉了来源地址（登录页早已实现 `redirect` 参数却没人用）。

**（4）借用续借**。数据模型里本来没有续借，现补上 `PUT /api/borrows/{id}/renew` 与 `borrow:renew` 权限：只有本人 `BORROWED` 且未超上限（2 次）的单子能续，应还日期以原 `due_at` 为基准顺延一个借期；次数用尽后前端不再渲染按钮，列表展示「已续借 N 次」。

**（5）操作日志 AOP 审计**。`common/audit/AuditLog` 注解 + `module/system/audit/AuditAspect` 切面，挂在 26 个写接口上统一收集「谁 / 何时 / 对哪个对象 / 做了什么 / 从哪个 IP」，异步写 `operation_log`（不阻塞业务事务，写失败只打 warn）；新增 `GET /api/logs` 分页查询与前端「操作日志」页（动作码、操作人、时间范围筛选）。

**（6）借用高并发安全套餐**。① 设备状态 CAS：`DeviceMapper.updateStatusIfOld`，`UPDATE device SET status='BORROWED' WHERE id=? AND status='AVAILABLE'`，受影响行数为 0 直接拒绝，防超借；② 幂等提交：`Idempotency-Key` 请求头 + `borrow_order.request_id` 唯一索引（迁移 `V4__borrow_idempotency.sql`），重复提交返回原单号、跨设备复用 409；③ 状态机 CAS：`BorrowOrderMapper.updateByIdAndStatus`，所有借用流转改为「带旧状态条件的 UPDATE」，并发流转失败返回 409；④ 令牌桶限流 AOP：`@RateLimit` + `RateLimitKey`（USER/IP/LOGIN/GLOBAL），登录 10 次/分钟/IP+用户名、提交借用 10 次/分钟/用户，超限 HTTP 429 + `code=1006`；⑤ 设备查询本地缓存 `LocalQueryCache`：空值缓存防穿透、single-flight 防击穿、TTL 随机抖动防雪崩，MyBatis 写拦截器在事务结束后自动失效设备缓存。零新增第三方依赖，单机可用；压测脚本 `scripts/loadtest/borrow-concurrency.mjs` 20 并发实测全部通过，设计与 Redis 升级路径见 [`docs/并发安全设计.md`](docs/并发安全设计.md)。

未实现：WebSocket 实时通知、Redis 缓存（当前为单机进程内缓存，多实例需按文档升级为 Redis）。

## 13. 第三方代码声明

- 认证模块参考本人课程作业《创新作业（JWT 自学）》的实现思路，已重构为 RBAC 版本。
- 未使用 RuoYi、JeecgBoot 等现成后台脚手架。
- 演示辅助页面引用 Swagger UI 官方静态资源（Apache-2.0），位于 `frontend/public/swagger-ui/`，仅用于本地演示。

## 14. AI 使用说明与核心 prompt

使用的工具、涉及模块、每条核心 prompt 的原文以及 AI 输出被本人改动的地方，集中写在 [`docs/prompts.md`](docs/prompts.md)，共计 5 条 prompt，分别对应认证与 JWT、RBAC 权限校验、状态机与业务流转、前端页面与联调、续借与操作日志审计。

概括：AI 用于生成模板代码与查资料；凡涉及业务规则、权限边界、状态机跳转的部分都经逐段调整，并配有对应单元测试。

## 15. 已知限制

如实记录当前版本还没做到、或受运行环境限制的部分，避免验收时误判为功能缺陷：

1. **逾期判定精度为一小时**。`BorrowOverdueTask` 按整点执行，单据过期后最长要等一小时才会被置为 `OVERDUE`。前端 `MyBorrows.vue` 的 `isOverdue()` 会同时判断「已标记 OVERDUE」和「`due_at` 已过但还没标记」，所以学生端不会出现提示空窗；但接口返回的 `status` 字段仍会滞后。演示时可用 `POST /api/borrows/overdue/mark`（或前端审批中心的「标记逾期」按钮）立即触发一次。
2. **前端只能跑 `npm run dev`，`npm run build` 在部分 Windows 机器上失败**。表现为 `[vite:esbuild-transpile] remove ...\esbuild-xxxx: Access is denied`，原因是 esbuild 的原生子进程无法删除自己的临时文件，属运行环境权限问题而非代码问题（同一份代码在 `dev` 模式下可正常编译运行全部页面）。如遇此报错，把项目放到纯英文路径、或给当前用户对 `%TEMP%` 的完全控制权限后重试。
3. **通知未实现，缓存为单机实现**。借用审批结果、派单、逾期都只在列表页反映，没有 WebSocket / 站内信推送；设备列表/详情已加 30 秒本地 TTL 缓存（穿透/击穿/雪崩防护 + 写操作自动失效），但仍是单机进程内缓存，未使用 Redis，权限查询直接打库。多实例部署的升级路径见 [`docs/并发安全设计.md`](docs/并发安全设计.md)。
4. **审计日志还没有导出与保留策略**。`operation_log` 已由 AOP 切面自动写入、并支持按动作/操作人/时间段分页查询，但还没做 Excel/CSV 导出，也没有按时间清理历史日志的定时任务。
5. **删除设备是硬删除**（借出中、维修中的设备禁止删除），而不是软删除标记 `SCRAPPED`；`DeviceStatus.SCRAPPED` 目前只在状态校验里作为合法值存在。
