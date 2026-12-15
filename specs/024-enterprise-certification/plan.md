# Implementation Plan: 个人用户企业认证

**Branch**: `024-enterprise-certification` | **Date**: 2026-12-14 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/024-enterprise-certification/spec.md`

## Summary

给个人会员一条自助成为企业 OWNER 的通道：

1. 个人中心新增「企业认证」页，未加入任何企业的会员提交
   **企业名称 / 统一社会信用代码 / 联系人姓名 / 联系人手机号** 四项资料；
2. 管理端「软件管理 → 企业认证审核」查看申请，运营通过或驳回（驳回必填原因）；
3. 通过时在**一个事务**内新建 `maxlabel_org`、写入申请人为唯一 OWNER、
   把申请置为「已通过」；不发放任何授权或席位；
4. 同名或同信用代码企业已存在、申请人已属于其他企业、申请已审核过时一律拒绝，
   不合并、不覆盖、不留半成品。

技术路径：新增 1 张申请表 + `maxlabel_org` 加 1 列；member 模块新增
DO / Mapper / Service / App 与 Admin Controller；复用现有 `createOrg`、
`MemberUserMapper#selectByIdForUpdate`、`MaxLabelOrgMemberMapper`、手机号校验与
管理端企业页的表格 / 弹窗形态。C 端只改 storefront（个人中心侧栏 + 新页面 +
企业中心引导），管理端新增一个审核页，桌面端与小程序不需要改。

## Technical Context

**Language/Version**: Java 25（`yudao-cloud` 根 pom `java.version=25`）；
Vue 3.5 + TypeScript（管理端 Element Plus；storefront 无 UI 组件库，按既有 `ml-*` 样式）

**Primary Dependencies**: Spring Boot 4.1 / MyBatis-Plus / yudao-cloud 既有 member 模块；
不引入新依赖

**Storage**: MySQL 8.0（`yudao-cloud/sql/mysql`）；单元测试 H2（MySQL 兼容模式）

**Testing**:
- 服务端：JUnit 5 + `BaseDbUnitTest`（Service 行为、Controller 权限与契约）
- 管理端：Vitest（`*.spec.ts`，页面逻辑 / 表单校验）
- 门面站：Vitest（API 契约、页面状态机、侧栏入口）
- 端到端：quickstart 手工清单（审核通过与重复拦截必须真库 / 真后台走一遍）

**Target Platform**: 服务端单体聚合启动；管理端与门面站浏览器；移动端沿用现有 H5 响应式

**Project Type**: 后端单体（yudao-cloud）+ 管理端 Web + C 端 Web

**Performance Goals**: 申请与审核均为单行读写，不新增列表 N+1；管理端分页每次最多一次
会员批量查询。无额外延迟目标。

**Constraints**:
- 审核通过必须原子：企业、OWNER 成员关系、申请状态三者要么全有、要么全无（FR-621）。
- 判重只看**未删除**企业；存量企业信用代码为空时不参与信用代码比对（FR-622 / FR-628）。
- 一个会员同一时刻最多一条「待审核」申请（FR-615）；并发提交必须只成功一条（SC-236）。
- C 端只能读写本人申请（FR-618）。
- 不改变 012 的运营建档与购买链路；不发放授权 / 席位（Q175）。
- storefront 不引入 UI 组件库；管理端沿用 Element Plus。

**Scale/Scope**: 新增 1 张表、1 列、2 端接口共 6 个；管理端 1 个页面；
门面站 1 个新页面 + 2 处入口文案；预计 < 1500 行实现代码（含测试）。

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 原则 | 检查 | 结论 |
|---|---|---|
| I. 测试先行 | Service 行为（提交/通过/驳回/并发）、Controller 权限、管理端与门面站页面状态都先写失败测试 | ✅ 任务按「测试 → 实现」拆分 |
| II. 先澄清 | Q173~Q176 已由所有者拍板：新建企业 / 四项资料 / 不发授权 / 个人中心入口 | ✅ 无遗留澄清 |
| III. 复用既有能力 | 复用 `createOrg`、`maxlabel_org_member`、`MemberUserMapper#selectByIdForUpdate`、`ValidationUtils.isMobile`、既有管理端企业页与 C 端 `ml-*` 样式；不新建账号 / 企业体系 | ✅ 无重复实现 |
| IV. 最小改动 | 只新增本流程需要的表、列、接口与页面；不改订单、支付、席位、授权链路；`createOrg` 只加一个可选参数重载 | ✅ diff 可逐行追溯 |
| V. 增量可验证 | SC-230~236 均有自动化或手工验证方式；quickstart 覆盖通过与驳回两条主链及全部拦截项 | ✅ 见 quickstart |
| 技术栈约束 | 仅 MySQL；C 端只走 `/app-api`，管理端只走 `/admin-api`；无新依赖 | ✅ |
| VI. 发版确认 | 本计划只做实现与本地验证，SQL / 三端发布均留待所有者当次确认 | ✅ |

**Complexity Tracking**: 无违规项，无需填写。

## Project Structure

### Documentation (this feature)

```text
specs/024-enterprise-certification/
├── plan.md              # 本文件
├── research.md          # Phase 0：技术决策、替代方案、并发与判重
├── data-model.md        # Phase 1：表结构、状态机、校验与迁移
├── quickstart.md        # Phase 1：端到端验证清单
├── contracts/
│   ├── app-api.md       # C 端：我的认证、提交
│   └── admin-api.md     # 管理端：分页、详情、通过、驳回
├── checklists/
│   └── requirements.md
└── tasks.md             # Phase 2（/speckit-tasks 生成，不在本阶段）
```

### Source Code (repository root)

```text
yudao-cloud/
├── sql/mysql/
│   └── 053-enterprise-certification.sql          # 新表 + maxlabel_org.credit_code + 菜单/权限
├── yudao-module-member/
│   ├── yudao-module-member-api/src/main/java/cn/iocoder/yudao/module/member/enums/
│   │   └── ErrorCodeConstants.java               # 新增 1_004_020_xxx 认证错误码
│   └── yudao-module-member-server/src/main/java/cn/iocoder/yudao/module/member/
│       ├── controller/admin/orgcert/
│       │   ├── AdminMemberOrgCertController.java # 分页 / 详情 / 通过 / 驳回
│       │   └── vo/AdminMemberOrgCertPageReqVO.java
│       │       AdminMemberOrgCertRespVO.java
│       │       AdminMemberOrgCertReviewReqVO.java
│       ├── controller/app/org/
│       │   ├── AppMemberOrgCertController.java   # 我的认证 / 提交
│       │   └── vo/AppMemberOrgCertSubmitReqVO.java
│       │       AppMemberOrgCertRespVO.java
│       ├── dal/dataobject/org/MaxLabelOrgCertDO.java
│       ├── dal/dataobject/org/MaxLabelOrgDO.java # + creditCode
│       ├── dal/mysql/org/MaxLabelOrgCertMapper.java
│       ├── dal/mysql/org/MaxLabelOrgMapper.java  # + 按名称/信用代码判重
│       ├── enums/org/MaxLabelOrgCertStatusEnum.java
│       ├── service/org/MaxLabelOrgCertService.java
│       ├── service/org/MaxLabelOrgCertServiceImpl.java
│       └── service/org/MaxLabelOrgServiceImpl.java # createOrg 增加 creditCode 重载
│       └── src/test/resources/sql/create_tables.sql # H2 补表 / 列
└── yudao-ui/yudao-ui-admin-vue3/src/
    ├── api/member/orgCert/index.ts               # 新 API 封装与类型
    └── views/member/enterprise-cert/
        ├── index.vue                             # 审核列表 + 详情 + 通过/驳回
        └── index.spec.ts

storefront/                                        # 门面站
├── src/api/orgCert.ts                             # 新 API 封装
├── src/components/AccountSidebar.vue              # 账户资料组新增「企业认证」
├── src/views/EnterpriseCertView.vue               # 申请 / 状态页
├── src/views/EnterpriseCenterView.vue             # 「未加入企业」增加认证引导
└── src/views/EnterpriseCertView.spec.ts

yudao-cloud/yudao-ui/yudao-ui-admin-vue3/           # 无新增依赖
```

**Structure Decision**: 认证能力归属 member 模块（企业主体与成员关系都在这里），
沿用 `controller/admin` / `controller/app` / `dal` / `service` 的既有分层；
管理端页面放 `views/member/enterprise-cert`，C 端页面放 `storefront/src/views`。
申请表与 `maxlabel_org` 同模块，审核通过可直接复用 `createOrg`，不需要跨模块 RPC。

## Phase 0：研究与决策

见 [research.md](./research.md)。关键结论：

- R1 新建申请表，不把申请状态塞进 `maxlabel_org`（企业主体在通过前不存在）。
- R2 并发：提交锁 `member_user` 行；审核锁申请行 + 条件更新；通过时的企业与成员写入复用同一事务。
- R3 判重：`name = ? OR credit_code = ?`，只查 `deleted = 0`；存量空信用代码不参与。
- R4 复用 `createOrg`，增加 `creditCode` 重载；不复制一套企业创建逻辑。
- R5 C 端状态以**当前企业归属优先**，其次看最近一次申请；企业解散后允许重新认证。
- R6 菜单放「软件管理」下（企业管理实际所在位置），ACL 跟随「企业管理」已授权角色复制。
- R7 无文件上传；联系人手机号用 `ValidationUtils.isMobile`。

## Phase 1：设计与契约

- [data-model.md](./data-model.md)：`maxlabel_org_certification` 表、`maxlabel_org.credit_code`、
  状态机、校验规则、H2 变更、迁移与回滚。
- [contracts/app-api.md](./contracts/app-api.md)：`GET /member/org/certification/get`、
  `POST /member/org/certification/submit`。
- [contracts/admin-api.md](./contracts/admin-api.md)：分页、详情、通过、驳回。
- [quickstart.md](./quickstart.md)：SQL → 后端 → 管理端 → 门面站的上线顺序与手工验证清单。

## 实施拆分（供 /speckit-tasks 使用）

| 阶段 | 内容 | 可独立验证 |
|---|---|---|
| A. 数据结构 | `053` 脚本、DO、Mapper、H2 测试表 | 建表成功、H2 单测可插入 |
| B. 认证服务 | 提交 / 查询 / 通过 / 驳回 / 并发与判重 | Service 单测（含负向） |
| C. 接口 | App 2 个、Admin 4 个接口与权限 | Controller 单测 + 权限拒绝 |
| D. 管理端 | 审核列表 / 详情 / 通过 / 驳回 | Vitest + 手工 |
| E. 门面站 | 个人中心入口、认证页、企业中心引导 | Vitest + 手工 |
| F. 收尾 | quickstart 全量走查、CLAUDE.md 索引 | 手工清单 |

每个阶段内部严格「先测试后实现」；A 的建表本身无法先红（与 007/012 同一例外），
先落结构再补行为测试。

## 上线顺序与回滚

**上线顺序**（待所有者确认后执行）：

1. 执行 `yudao-cloud/sql/mysql/053-enterprise-certification.sql`
   （建表 + `maxlabel_org.credit_code` + 「企业认证审核」菜单与两个权限点 + 角色授权）；
2. 发布后端；
3. 发布管理端（管理员重新登录刷新菜单）；
4. 发布门面站；
5. 桌面端 / 小程序不需要发布。

**回滚**：

- 三端回退本次改动；
- SQL：删除菜单与 ACL（按 `permission` 前缀 `member:org-cert:`），
  `DROP TABLE maxlabel_org_certification`，`ALTER TABLE maxlabel_org DROP COLUMN credit_code`；
- 回滚会丢失已提交的认证申请与已写入的信用代码，回滚前先导出该表。

## 风险与缓解

| 风险 | 缓解 |
|---|---|
| 审核并发导致重复建企业 | 申请行 `FOR UPDATE` + 状态条件更新；单测覆盖双线程/双请求 |
| 提交并发导致两条待审核 | 提交前锁 `member_user` 行；单测覆盖 |
| 同名企业误放行 | 判重同时看名称与信用代码，只查未删除；审核时再判一次 |
| 存量角色看不到新菜单 | `053` 复制「企业管理」已授权角色；quickstart 明确重新登录 |
| 企业解散后无法重新认证 | C 端状态以当前归属优先；已通过但无企业时允许重新提交 |
| 管理员误操作 | 通过/驳回均二次确认；驳回原因必填；审核动作幂等 |
