# AI 使用说明与核心 Prompt

> 对应 README 第 14 节。任务书要求如实说明使用了哪些 AI 工具、用在哪些模块，并给出生成核心代码的 prompt 原文。
> 说明：AI 只用于生成初稿和查资料，凡涉及业务规则、权限边界、状态机跳转的代码，都由本人在理解后逐段调整，并写了对应的单元测试。

## 一、使用的工具

| 工具 | 用在哪 | 说明 |
|---|---|---|
| DeepSeek（对话式） | 后端骨架、部分 DTO 与 Mapper、前端页面初稿、README 排版 | 主要用它生成模板代码，再按自己的表结构改 |
| IntelliJ IDEA 内置补全 | 日常编码 | 只做行级补全 |
| GitHub Copilot（未使用） | — | 没有购买 |

## 二、核心 prompt 与对应文件

### 1. 认证与 JWT（对应 `security/`、`module/auth/`）

> 用 Spring Boot 3.5 + Spring Security 6 写一套前后端分离的 JWT 登录。
> 要求：密码用 BCrypt 存；登录失败时"用户不存在"和"密码错误"返回同一句提示；
> 退出登录必须让服务端旧 token 立刻失效，做法是在 sys_user 表加 token_version，JWT 负载里带 tv，过滤器每次请求比对；
> 另外我有一张 sys_user_role 和一张 sys_role_permission，过滤器里要一次性把用户的角色和权限码装载进 SecurityContext；
> 返回体统一成 {code, message, data}，401/403 也要返回这个结构，不要 Spring 默认的 HTML。

本人改动：把 AI 给的 `SecurityConfig` 里的 `authorizeHttpRequests` 白名单补上了 `/error`（否则参数校验失败的 400 会被改写成 401）；给 `bumpTokenVersion` 改成 SQL 自增，避免并发覆盖；异常处理里补了字段级错误信息。

### 2. RBAC 权限校验（对应 `module/system/`、`@PreAuthorize`）

> 权限码形如 borrow:approve，存在 sys_permission 表里。接口上用 @PreAuthorize("hasAuthority('xxx')") 校验，不要用 hasRole。
> 另外要做数据归属校验：学生只能撤销自己的借用单，改 URL 里的 id 也不能越权；管理员（有 borrow:list 权限）可以看全部。
> 用户管理、角色管理、给角色分配权限的接口都要有，分配权限后下一次请求就要生效，不要重启。

本人改动：权限校验从 `hasRole` 换成 `hasAuthority` 是因为角色粒度太粗；给"改权限即时生效"补了说明——过滤器每次请求都查库，所以天然实时，不需要额外刷新 token；给删除角色加了"内置角色不可删、角色下有用户不可删"两条业务规则，并写了测试。

### 3. 两套状态机（对应 `module/borrow/entity/BorrowStatus.java`、`module/repair/entity/RepairStatus.java`）

> 借用单有 8 个状态：PENDING/APPROVED/REJECTED/BORROWED/RETURNING/RETURNED/CANCELLED/OVERDUE。
> 用枚举写一个 canTransferTo 方法，把允许的跳转集中在一处；Service 改状态前先校验，非法跳转抛业务异常，返回 400。
> 维修工单 5 个状态：REPORTED/ASSIGNED/FIXED/CLOSED/CANCELLED，同样的写法。
> 注意：借用提交成功后设备要变成 BORROWED，驳回/撤销要变回 AVAILABLE，归还也要变回 AVAILABLE。

本人改动：补了 APPROVED→BORROWED 这一步（AI 初稿漏了"确认领用"），否则演示时归还走不通；把"设备状态"也抽成枚举 `DeviceStatus`，避免字符串到处写；给"同一设备已有未完成维修单不允许重复报修"这条规则是我自己加的。

### 4. 前端页面（对应 `frontend/src/views/`）

> 用 Vue 3 + Element Plus 写 7 个页面：登录、设备台账、我的借用、借用审批、维修工单、用户管理、角色权限。
> 菜单按当前用户的权限码过滤；axios 拦截器统一处理 401 跳登录、403 跳 403 页；
> 表格分页用服务端分页，操作按钮按状态和权限显示。

本人改动：AI 给的代码用 pinia 存用户状态，我改成了一个 reactive 对象，减少依赖；403 的跳转从"弹提示"改成跳独立页面，演示更直观；分页参数与后端 `PageResult` 的字段名对齐。

### 5. 续借与操作日志审计（对应 `module/borrow/`、`common/audit/`、`module/system/audit/`）

> 续借：给借用单加一个续借接口，只允许本人、已借出、未逾期且续借次数小于 2 的单据，每次应还日期顺延 7 天，不改变单据状态；
> 审计：用 AOP 切面在写接口成功返回后自动记录操作日志（操作人、动作码、对象类型与 id、IP、说明），异步落库，失败不影响主流程；再加一个分页查询接口和前端页面。

本人改动：AI 初稿把续借做成"复制一张新单"，我改成只改 `due_at` 和 `renew_count`，不新增状态机路径；日志切面初稿在业务方法里手写 `try/catch`，我改成 `@AfterReturning` + `@Order(LOWEST_PRECEDENCE)`，保证业务事务先提交、只有成功才记；新增类接口拿不到路径 id，补了从 `Result.data` 回填新记录 id 的逻辑。

## 三、没有让 AI 做的部分

- 数据库表结构、索引、外键、种子数据（自己按业务画的 ER 图）
- 权限矩阵（4 个角色 × 36 个权限，自己逐条对业务定的）
- 状态机的业务规则（哪一步谁来做、什么情况算非法）
- 全部单元测试的断言内容（AI 只给了测试模板）
- 演示脚本与答辩问答（自己按评分表整理的）

## 四、自查

- [x] README 第 14 节已链接本文
- [x] 每个 prompt 都注明了对应文件
- [x] 写清了本人对 AI 初稿做了哪些修改
- [x] 没有把 AI 生成的代码原样提交而不理解（每个模块都能在答辩时讲清楚）
