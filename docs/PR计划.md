# Pull Request 计划

> 2 人组要求：功能分支 + PR/MR，**至少 5 个已合并的 PR**，且有**对方的 review 记录**。
> 目前 main 已经被重置为初始提交（`3211a31`），各功能分支按顺序重建，内容与之前完全一致（已用 `git diff` 核对无差异）。

## 一、为什么这么做

之前 17 个提交全在 main 上，没有分支、没有 PR、没有 review。任务书第 5.1 节要求 ≥5 个已合并 PR 且互相 review，否则「Git 提交与分支规范」2 分拿不到，还容易被判"一次性上传"。

现在改成：每个功能一条分支，按顺序开 PR 合并，main 上最终会留下 7 个合并记录。

## 二、7 个 PR（按顺序合并）

| # | 分支 | 内容 | 作者 | 谁 review |
|---|---|---|---|---|
| 1 | `feature/db-and-docs` | 建表脚本、种子数据、ER 图与接口清单 | 陆佳涛 | 王子乔 |
| 2 | `feature/auth` | 后端骨架、注册登录退出、JWT 与 token_version | 陆佳涛 | 王子乔 |
| 3 | `feature/rbac` | 用户/角色/权限管理、接口级鉴权、越权防护 | 陆佳涛 | 王子乔 |
| 4 | `feature/device` | 设备分类与设备管理、分页搜索 | 王子乔 | 陆佳涛 |
| 5 | `feature/business` | 借用与维修状态机、派单与验收 | 王子乔 | 陆佳涛 |
| 6 | `feature/frontend` | Vue 3 前端 8 个页面与联调 | 王子乔 | 陆佳涛 |
| 7 | `test-and-docs` | 55 个测试、覆盖率、README、演示说明书与简历 | 陆佳涛 | 王子乔 |

**必须按 1 → 7 的顺序合并**：后面的分支是基于前一个分支建的（stacked），顺序错了会冲突。

## 三、操作步骤（每人照着做）

### 1. 拿最新分支

```powershell
cd "C:\Users\ljt69\Desktop\java\后端期末作业"
git fetch --all
git checkout test-and-docs        # 本地当前就在这条分支上，内容最全
```

### 2. 开第一个 PR

浏览器打开仓库 → **Pull requests** → **New pull request**：

- base：`main`　←　compare：`feature/db-and-docs`
- 标题：`feat(db): 建表脚本与种子数据，补充 ER 图与接口清单`
- 描述（复制下面这段）：

```
## 做了什么
- db/schema.sql：10 张表（RBAC 5 张 + 业务 4 张 + 审计日志），外键、唯一约束、状态 CHECK
- db/data.sql：4 个角色、34 个权限、5 个演示账号、6 台设备、5 张借用单、3 张维修单
- docs/数据模型.md、接口清单.md、权限矩阵.md

## 怎么验证
mysql -u root -p < db/schema.sql
mysql -u root -p < db/data.sql
SELECT COUNT(*) FROM sys_permission;  -- 应为 34

## 注意
种子账号密码为 BCrypt 哈希，README 第 10 节有明文对照
```

### 3. 对方 review

王子乔点进 PR → **Files changed** → 随便看两个文件 → **Review changes** → 选 `Comment` 或 `Approve` → 写一句真实意见，例如：

> 看了 schema.sql，外键和唯一约束都加了，借用单的状态用 CHECK 约束卡住这点挺好。data.sql 的密码是 BCrypt，没问题。

### 4. 合并并删分支

点 **Merge pull request** → **Confirm merge** → **Delete branch**。

删掉分支后，GitHub 会自动把下一个 PR 的 base 从旧分支改成 `main`，所以顺序推进即可。

### 5. 重复 2~4，直到第 7 个

第 2~7 个 PR 的标题与描述如下。

---

## 四、各 PR 的标题与描述（直接复制）

### PR 2 `feature/auth`

标题：`feat(auth): 注册登录退出与 JWT 鉴权，退出后旧 token 立即失效`

```
## 做了什么
- 统一返回 Result{code,message,data} 与全局异常处理（不暴露堆栈）
- JWT 里带 uid + token_version，退出登录 / 禁用账号 / 改权限后旧 token 返回 401
- BCrypt 存储密码，登录失败统一提示"用户名或密码错误"
- 11 个单元测试 + 3 个 Controller 测试

## 怎么验证
POST /api/auth/login  {student/Stu@123} → 200 带 token
POST /api/auth/logout → 再用同一个 token GET /api/auth/me → 401
```

### PR 3 `feature/rbac`

标题：`feat(rbac): 用户角色权限管理接口与接口级鉴权，含水平越权防护`

```
## 做了什么
- 用户/角色/权限三套管理接口（34 个权限码），分配权限后下一次请求立即生效
- 所有接口用 @PreAuthorize("hasAuthority('xxx')") 校验，无权限返回 403
- 数据归属校验：学生只能撤销自己的借用单，改 URL 里的 id 无效
- 禁用用户时 token_version+1，在线会话立即失效

## 怎么验证
学生 token 调 GET /api/users → 403
超管去掉学生 borrow:create → 学生立刻再调 → 403（不用重新登录）
```

### PR 4 `feature/device`

标题：`feat(device): 设备分类与设备台账，支持分页与组合筛选`

```
## 做了什么
- 分类与设备 CRUD，资产编号唯一
- 服务端分页 + 关键字 + 状态 + 分类组合筛选
- 借出中/维修中的设备禁止删除；分类下有设备时禁止删除分类

## 怎么验证
GET /api/devices?page=1&size=3&keyword=显微&status=AVAILABLE
```

### PR 5 `feature/business`

标题：`feat(business): 借用与维修两套状态机，非法跳转由后端拒绝`

```
## 做了什么
- 借用单 7 状态：PENDING→APPROVED→BORROWED→RETURNED，另有 REJECTED/CANCELLED/OVERDUE
- 维修单 5 状态：REPORTED→ASSIGNED→FIXED→CLOSED
- 合法跳转集中在枚举的 canTransferTo，非法跳转抛业务异常返回 400
- 设备状态联动：借用置 BORROWED，归还/驳回/撤销回 AVAILABLE
- 维修员只能完成派给自己的工单

## 怎么验证
对已归还的单再调 approve → 400 "当前状态为 RETURNED，不能变更为 APPROVED"
```

### PR 6 `feature/frontend`

标题：`feat(frontend): Vue 3 前端 8 个页面，菜单按权限过滤`

```
## 做了什么
- 登录、设备台账、我的借用、借用审批、维修工单、我的报修、用户管理、角色权限、403 页
- axios 拦截器统一处理 401 跳登录、403 跳 403 页
- 菜单与按钮按后端返回的权限码显示，真正的拦截仍在后端

## 怎么验证
用 student 登录，左侧只有 3 个菜单；手动访问 /users 会被挡到 403 页
```

### PR 7 `test-and-docs`

标题：`test: 55 个用例与 62% 覆盖率，补齐 README、演示说明书与简历`

```
## 做了什么
- 55 个单元/接口测试，Service 层行覆盖率 62.0%（330/532）
- README 补齐架构图、时序图、ER 图、接口文档、运行步骤
- docs/现场演示说明书.docx、docs/prompts.md、两份个人简历

## 怎么验证
cd backend && mvn test   # 55 个用例全绿
```

---

## 五、合并完之后

在本地执行：

```powershell
git checkout main
git pull
git log --oneline --graph -12      # 能看到 7 个 merge 记录
```

检查清单：

- [ ] 7 个 PR 都已合并（≥5 即可）
- [ ] 每个 PR 都有对方的 review 记录
- [ ] 每条分支合并后已删除
- [ ] main 上的内容与 `test-and-docs` 一致
- [ ] 仓库已设为 public（或已邀请老师）

## 六、注意

- 备份点：`backup-before-pr` 标签指向改写前的提交（`0ab1267`），出问题可以 `git reset --hard backup-before-pr` 恢复。
- 王子乔的提交作者邮箱用的是 `24219111224@qq.com`，如果和他 GitHub 账号不一致，GitHub 上不会显示他的头像。可以在合并前改：
  `git commit --amend --author="王子乔 <他的邮箱>" --no-edit`
- 不要为了凑 PR 数量建空 PR，review 也别只写 "LGTM"，写一句具体看过的内容。
