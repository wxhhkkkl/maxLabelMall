# Implementation Plan: 精锐5 加密狗离线授权与商城管理

**Branch**: `026-dongle-offline-license` | **Date**: 2026-12-17 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/026-dongle-offline-license/spec.md`

## Summary

接通「精锐5 加密狗 = 离线可用授权」的完整链路：

1. **商城侧锁台账与授权**：新增 4 张表（锁档案、授权流水、绑定日志、异常告警）
   与管理端「加密狗管理 / 告警」页面；运营登记 12 位锁号、绑定会员、预授权首期有效期，
   通过 Virbox 适配器调用云签硬件锁 OpenAPI 下发/更新许可；支持直接调整、停用/挂失、
   解绑/换绑、重试同步。
2. **售卖与订单**：复用 `maxlabel_subscription_plan`，扩展 `scope=3 加密狗` 作为独立授权商品
   （周期/售价后台配置）；订单新增 `maxlabel_dongle_id` 快照；支付成功后自动续期并下发
   Virbox；用户端不可退款，后台全额退款按「最近一笔」回滚。
3. **门面站**：个人中心新增「我的加密狗」页，展示锁状态/到期/剩余天数/刷新指引，
   支持选择周期续费并在支付后展示联网刷新步骤。
4. **桌面端（`../maxlabel`）**：用 Virbox 开发者专属 SDK 实现 `vendorDongleReader`（通过已
   打包的 `koffi` 加载 `ss_lm_runtime.dll` 或等价 Helper）真实校验锁内许可；在线时上报
   锁状态用于交叉校验；其他 017 授权判定行为不变。
5. **校验与告警**：上报校验 + XXL-Job 定时扫描，覆盖未登记锁、停用锁使用、授权不一致、
   多账号/频繁换绑、到期前提醒、刷新超期、同步失败；告警自动合并，管理端看板处理。

## Technical Context

**Language/Version**: Java 25（`yudao-cloud`）；Vue 3.5 + TypeScript（管理端 / 门面站）；
TypeScript + Electron（`../maxlabel` 桌面端）
**Primary Dependencies**: Spring Boot / MyBatis-Plus / yudao 既有模块；Node `koffi`（桌面端已有
打包配置）；无新增前端 UI 组件库；Virbox 专用 SDK 动态库（外部提供）
**Storage**: MySQL 8.0（4 张新表 + `trade_order.maxlabel_dongle_id` + 计划 `scope` 值扩展；
菜单/权限点）；配置存 yaml / 环境变量（凭据不入代码库）
**Testing**: JUnit 5（Service 纯逻辑 / Controller / 适配器 Mock）；Vitest（管理端 / 门面站 /
桌面端）；桌面端正常 `typecheck + 单测`，真实锁人工验收
**Target Platform**: 服务端 + 管理端 + 门面站 + Windows 桌面端
**Project Type**: 多端 Web + 桌面端跨仓库特性
**Performance Goals**: 插拔锁状态变化 ≤ 2 秒反映（沿用 017）；管理端列表/告警页正常分页；
心跳上报轻量、非阻塞
**Constraints**:
- C 端只走 `/app-api`、管理端只走 `/admin-api`；数据库只用 MySQL；
- 不改变既有会员订阅/企业席位能力与桌面端功能矩阵；
- 外部依赖未就绪时以适配器接口 + 模拟实现开发测试，不伪造 Virbox 真实接口；
- 加密狗授权商品的可见性、价格、到期均由服务端裁决；
- 发版须经所有者确认（宪法 VI）。

## Constitution Check

| 原则 | 检查 | 结论 |
|---|---|---|
| I. 测试先行 | 每阶段先补失败测试：到期计算、幂等发放、退款回滚、告警规则、权限/可见性、桌面端厂商读取与上报 | ✅ |
| II. 先澄清 | Q178~Q185 已由所有者拍板；Virbox OpenAPI 手册 / SDK / 凭据列为显式外部依赖 D1/D2 | ✅（依赖待提供） |
| III. 复用既有能力 | 复用商品/计划/订单/支付/退款/代客下单/售后/操作日志/XXL-Job/会员体系；不新建第二套交易或授权引擎 | ✅ |
| IV. 最小改动 | 新增独立 `dongle` 服务与表；对 `TradeOrder`、`TradeOrderUpdateServiceImpl`、订单处理器、计划枚举做必要扩展；不动无关代码 | ✅ |
| V. 增量可验证 | 规格包含 US81~US86 独立可测故事、SC-242~SC-252 可度量标准；真实硬件人工清单进 quickstart | ✅ |
| 技术栈约束 | 仅 MySQL；接口前缀正确；不引入 UI 组件库；桌面端不新增原生模块依赖（复用 koffi/已有构建链） | ✅ |
| VI. 发版确认 | 实现与本地验证后停下报告「已就绪、待发版」，SQL/后端/管理端/门面站/桌面端发布与 Virbox 配置待所有者确认 | ✅ |

**Complexity Tracking**: 无宪法违规。跨端范围与外部 Virbox 集成是主要复杂度，但均有独立
适配器与测试边界；没有更简单的替代方案能同时满足「离线可用 + 后台可管 + 续费刷新 + 校验告警」。

## 外部依赖与阻塞项（实施前/上线前必须落实）

| 编号 | 依赖 | 用途 | 未提供时策略 |
|---|---|---|---|
| D1 | Virbox OpenAPI 手册 + 开发者凭据（`Virbox_AppID` / `Virbox_Secret`）+ 产品标识（`licenseId=20261208`） | 商城后端签发/更新/收回/删除硬件锁许可 | ✅ 手册与凭据已到位（2026-12-17），实际接口见 `contracts/virbox-openapi.md`；剩余确认项见该文档 §5（许可参数、云签计费、写入联调锁） |
| D2 | Virbox 开发者专属 SDK（已提供：`D:\virboxsdk\senseshield\sdk`，含 x64 `slm_runtime.dll`/`slm_control.dll`/`ssc_service.dll` 与头文件）+ API 密码（`Virbox_API_Secret` 已确认） | 桌面端读取/校验精锐5 锁内许可与外壳编号/到期信息 | 已到位；打包时以环境变量/本地路径注入，不提交 SDK 二进制与密码 |
| D3 | Virbox 运营配置（OpenAPI 可做）：登记/授权时自动 `dm/autoUpgradeSwitcher(true)`；现有测试锁 `A7F900000001` 为 `FOREVER` 永久锁，停用/挂失走 `LOCK + issueDeleteLicense`，恢复 `UNLOCK + issueAddLicense`（已确认） | 客户联网自动拉取许可、停用/挂失可用 | 已确认；测试写操作可在 `A7F900000001` 上联调 |
| D4 | 运营配置加密狗授权商品 SKU 与周期/价格（售价 ¥1280，SKU 尚未配置；周期待确认，暂按 12 个月） | 门面站续费购买 | 不写死价格；管理端/脚本按实际配置；测试用测试 SKU |
| D5 | 真实精锐5 锁若干（已写许可 / 空白）+ Virbox 用户工具环境 | 真实硬件验收 | 自动化使用 Mock/注入；人工验收项在 quickstart 标记 |

## Architecture & File Map

### 1. 服务端 `yudao-cloud`

#### 新增 SQL（迁移脚本）

- `sql/mysql/056-dongle-offline-license.sql`：4 张表 + `trade_order.maxlabel_dongle_id`
  + 管理端菜单/权限点（`member:dongle:query/create/update/grant`、
  `member:dongle:alert:query/handle`）+ 授权订单筛选无需 SQL。幂等，参考 021/053 写法。

#### `yudao-module-member`（新增 `dongle` 领域）

```text
.../member/
├── enums/dongle/
│   ├── MaxLabelDongleStatusEnum.java
│   ├── MaxLabelDongleLicenseActionEnum.java
│   ├── MaxLabelDongleSyncStatusEnum.java
│   └── MaxLabelDongleAlertTypeEnum.java / AlertStatusEnum.java
├── dal/dataobject/dongle/
│   ├── MaxLabelDongleDO.java
│   ├── MaxLabelDongleLicenseDO.java
│   ├── MaxLabelDongleBindLogDO.java
│   └── MaxLabelDongleAlertDO.java
├── dal/mysql/dongle/
│   ├── MaxLabelDongleMapper.java
│   ├── MaxLabelDongleLicenseMapper.java
│   ├── MaxLabelDongleBindLogMapper.java
│   └── MaxLabelDongleAlertMapper.java
├── service/dongle/
│   ├── MaxLabelDongleService.java / Impl（档案、绑定、状态、查询、汇总）
│   ├── MaxLabelDongleLicenseService.java / Impl（授权计算、续期、调整、退款回滚、幂等）
│   ├── MaxLabelDongleAlertService.java / Impl（告警产生/合并/处理/自动收敛）
│   ├── MaxLabelDongleReportService.java / Impl（心跳校验）
│   └── virbox/
│       ├── VirboxLicenseClient.java              # 接口：publish/update/revoke/query
│       ├── VirboxLicenseProperties.java          # yudao.maxlabel.virbox.* 配置
│       ├── VirboxHttpLicenseClient.java          # 真实实现（待 D1 手册补全映射）
│       └── VirboxMockLicenseClient.java          # @ConditionalOnProperty 测试/本地模拟
├── api/dongle/ (member-api 模块)
│   ├── MemberDongleApi.java + dto/（供 trade / product 调用：校验归属、发放续期）
├── controller/admin/dongle/
│   ├── MaxLabelDongleController.java
│   ├── MaxLabelDongleAlertController.java
│   └── vo/*.java
└── controller/app/dongle/
    ├── AppMaxLabelDongleController.java          # 我的加密狗、周期列表、上报
    └── vo/*.java
```

关键点：

- 授权与续期：`MaxLabelDongleLicenseServiceImpl` 用行锁 + 统一到期计算纯函数
  `DongleValidityCalculator`（便于单测）。
- Virbox 适配器在事务提交后调用（`TransactionSynchronization` 或显式提交后调用）；
  失败写 `sync_status=2` + 告警 `SYNC_FAILED`；定时任务/手动重试。
- 退款回滚：受 `TradeOrderHandler.afterAfterSaleSuccess` 调用（新增分支）。
- 上报接口 `@PermitAll`（可选登录态：`SecurityFrameworkUtils.getLoginUserId()` 为空不报错），
  返回最小字段与 `deny` 标记。
- 定时任务：XXL-Job handler（放 member 模块 job 包，参考现有 job）：
  - 每日扫描到期前/已过期生成/合并 `EXPIRING_SOON`；
  - 每小时扫描待重试同步、续期后超时未刷新生成 `REFRESH_OVERDUE`；
  - 续费成功/上报确认后自动收敛对应未处理告警（不覆盖人工已处理）。

#### `yudao-module-mall`（product / trade）

- `MaxLabelSubscriptionScopeEnum` 新增 `DONGLE(3, "加密狗")`；管理端计划 VO/校验允许 3；
  公开商城可见性过滤确认排除 scope=3 商品（补测试）。
- C 端计划接口：新增或在 `AppMaxLabelSubscriptionPlanController` 增加
  `GET /product/subscription-plan/dongle/list`（需登录，返回启用周期+价格；仅加密狗计划）。
- `TradeOrderDO` 新增 `maxlabelDongleId`；`AppTradeOrderSettlementReqVO` 与
  `AdminAgentOrderSettlementReqVO` 增加 `maxlabelDongleId`（或等价字段），创建订单请求沿用继承。
- `TradeOrderUpdateServiceImpl`：
  - 结算/创建校验加密狗订单规则（单独下单、数量=1、锁归属/状态正常）；
  - 快照 `maxlabelDongleId`；代客下单支持运营指定锁（校验客户归属）；
  - 订单纯虚拟完成后直接「已完成」（确认复用现有纯虚拟订阅单逻辑并覆盖测试）。
- `TradeMaxLabelSubscriptionOrderHandler`：
  - `afterPayOrder` 按 scope=3 调 `MemberDongleApi.grantByOrder(...)`（幂等）；
  - `afterAfterSaleSuccess` 全额退款时调 `MemberDongleApi.rollbackByOrderItem(...)`；
- 授权订单筛选：`TradeOrderPageReqVO.license` 判定加入 `maxlabel_dongle_id IS NOT NULL`，
  列表与状态统计共用。

#### 配置（`application-my.yaml` 等，示例键）

```yaml
yudao:
  maxlabel:
    virbox:
      enabled: true                 # 测试环境可 false 走 mock
      base-url: ""                  # 待 OpenAPI 手册
      app-key: ""
      app-secret: ""
      product-id: ""
      license-id: ""
      template-id: ""               # 云签硬件锁模板标识
      connect-timeout-ms: 3000
      read-timeout-ms: 5000
    dongle:
      expire-remind-days: 30
      refresh-overdue-hours: 72
      mismatch-grace-hours: 24
      rebind-window-days: 30
      rebind-max-times: 3
      sync-retry-max: 5
      report-guidance: "..."        # C 端刷新指引（可含占位符/链接）
```

### 2. 管理端 `yudao-ui/yudao-ui-admin-vue3`

```text
src/api/member/dongle/
├── index.ts                       # 锁档案/授权/绑定/同步/告警 API
└── index.spec.ts
src/views/member/dongle/
├── index.vue                      # 列表 + 汇总 + 筛选（锁号/手机号/状态/到期/同步）
├── index.spec.ts
├── DongleDetail.vue               # 详情：基本信息/同步/上报/流水/绑定日志/订单/告警 + 操作
├── DongleForm.vue                 # 登记/绑定/首次授权表单
├── GrantForm.vue                  # 续费/设置有效期
└── alert/
    ├── index.vue                  # 告警列表 + 筛选 + 处理
    └── index.spec.ts
views/member/subscription/plan/PlanForm.vue  # scope 增加「加密狗」选项（最小改动 + 测试）
views/trade/order/...              # 代客下单选择锁（最小改动 + 测试）
```

菜单/按钮权限由 SQL 插入，路由沿用管理端菜单 `component` 约定。

### 3. 门面站 `storefront`

```text
src/api/dongle.ts + .spec.ts               # 我的锁列表/周期列表/上报（上报主要在桌面端，C 端无需）
src/views/MyDongleView.vue + .spec.ts      # 个人中心「我的加密狗」
src/router/index.ts                        # 新增 /account/dongles (requiresAuth)
src/views/AccountView.vue                  # 个人中心入口（最小改动 + 测试）
src/api/trade.ts / CheckoutView.vue        # 结算/下单携带 maxlabelDongleId（最小改动 + 测试）
src/views/OrderDetailView.vue              # 加密狗订单显示刷新指引（最小改动 + 测试）
```

`design-consistency.spec.ts` 需把新页面纳入页面清单检查（无自带顶栏页脚、色表/断点一致）。

### 4. 桌面端 `../maxlabel`

```text
app/src/main/dongle/
├── dongleReader.ts              # 已有接口/轮询/状态 diff，保持
├── vendorDongleReader.ts        # 新增：Virbox Runtime API 读取/校验（koffi 加载专用 DLL）
├── dongleReport.ts              # 新增：在线心跳上报（带超时、失败静默、节流）
└── dongleConfig.ts              # 构建注入配置读取
app/src/main/index.ts            # 注入 vendorRead；启动上报与状态变化上报
app/src/shared/domain/entitlement.ts  # 可选：DongleState 增加 expiresAt / onlineNotice（不影响矩阵）
app/src/main/ipc/registerEntitlementIpc.ts / 渲染层提示  # 展示在线停用/提醒提示（最小改动）
app/scripts/build-windows.cjs & package.json  # 打包专用 SDK DLL 到 resources（extraResources）
tests/unit/main/dongle.test.ts / dongle-report.test.ts
```

约束：

- 专用 SDK 动态库与 API 密码不提交源码：通过构建环境变量/本机配置注入，CI 与发布打包
  由所有者提供；`koffi` 已有打包配置，避免新增原生依赖。
- 开发/测试构建可用 fake `vendorRead` 注入；打包构建只接受真实厂商读取，保持 017 的安全底线。
- 桌面端定期心跳：启动 + 状态变化 + 每 6 小时（可配），不阻塞 UI/打印；网络错误静默。
- 桌面端上线需单独发版；在桌面端发版前，新锁仍按 017 保持 `unsupported`（不影响现有用户）。

## 测试策略（测试先行）

1. **后端纯逻辑单测**：到期计算（未过期/已过期/多次/跨月/闰年/设置起止）、幂等发放、
   退款最近一笔校验、告警合并/收敛规则、锁号规范化与格式、频繁换绑阈值、授权订单判定。
2. **后端 Controller/Service 测试**（H2/既有测试模式 + Mock VirboxClient）：
   管理端 CRUD/授权/停用/换绑/重试；C 端我的锁、下单校验、上报返回；权限与越权；
   定时任务幂等；真实 SQL 需注意 H2 测不出 MySQL 排序规则（见记忆），自定义 SQL 上线前用真库
   只读验证（若引入 UNION/自定义 SQL）。
3. **管理端 Vitest**：列表筛选/汇总、授权表单校验、告警处理、计划 scope 选项、代客下单选锁。
4. **门面站 Vitest**：我的加密狗展示/空状态/到期提示、周期选择与结算传参、支付后指引、
   不可见他人锁/不显示退款入口。
5. **桌面端 Vitest**：vendor 读取 JSON/DLL 结果映射、失败原因、状态切换 ≤2s、上报 payload/
   节流/失败静默/在线停用提示；沿用真实硬件人工验收（quickstart）。
6. **真实联调（人工，D1/D2/D3 到位后）**：真实锁写许可 → 离线启动解锁；续费支付 → 联网插锁
   刷新 → 到期日更新；拔锁/过期/停用；异常上报在后台告警可见。

## 上线顺序与回滚

**前置**：所有者提供 D1/D2；在 Virbox 开发者中心完成 D3（自动升级、激活类型/可离线时长、
锁号格式确认）；运营配置 D4 商品/周期/价格；所有配置写入生产 yaml。

1. 执行 `sql/mysql/056-dongle-offline-license.sql`（4 表 + 订单列 + 菜单/权限，幂等）；
2. 发布后端（先确认 Virbox 配置可连通；`enabled` 状态按实际）；
3. 发布管理端（管理员重新登录刷新菜单/权限）；
4. 发布门面站；
5. 发布桌面端新版本（含真实厂商读锁与上报）——**必须先于通知客户使用加密狗**；
6. 运营在管理端登记真实锁号、绑定客户并下发首期授权；按指引让客户联网插锁一次；
7. 观察告警看板与上报情况。

**回滚**：
- 桌面端与门面站/管理端/后端按新→旧依次回退；SQL 表/列保留（旧代码忽略未知列），
  新菜单删除/停用 `member:dongle:%` 权限即可关闭入口；
- 需要彻底清理时（先导出锁档案、流水、绑定日志、告警）：
  `DROP TABLE maxlabel_dongle_alert / maxlabel_dongle_bind_log / maxlabel_dongle_license / maxlabel_dongle`；
  `ALTER TABLE trade_order DROP COLUMN maxlabel_dongle_id`；
- 已通过 Virbox 下发的锁许可与锁状态需在 Virbox 开发者中心人工处理（恢复/删除），
  本系统回滚不会自动改变锁内授权；
- 回滚不删除既有会员、订单、支付记录。

## 阶段拆分（与 tasks.md 对应）

1. **Phase 0 契约与外部对接准备**：落 `contracts/*.md`、`VirboxLicenseClient` 接口与 Mock、
   配置项；确认 D1/D2 输入。
2. **Phase 1 数据层与基础服务**：SQL 056、DO/Mapper、枚举、到期计算纯函数与测试。
3. **Phase 2 管理端后端**：锁档案/授权/绑定/停用/同步重试/汇总/告警查询处理 API + 测试。
4. **Phase 3 交易与订单**：计划 scope=3、C 端计划接口、结算/下单校验、订单快照、
   支付发放、退款回滚、授权订单筛选 + 测试。
5. **Phase 4 C 端与上报校验**：我的加密狗 API、上报接口与校验告警、定时任务 + 测试。
6. **Phase 5 管理端 UI**：加密狗列表/详情/表单、告警页、计划/代客下单最小改动 + Vitest。
7. **Phase 6 门面站 UI**：我的加密狗页、个人中心入口、结算携带锁、支付后指引 + Vitest。
8. **Phase 7 桌面端**：vendor 读取真实实现（D2）、上报、在线提示、打包配置 + Vitest；
   真实锁人工验收脚本。
9. **Phase 8 集成验证与 quickstart**：全量测试、真库只读 SQL 检查、人工清单、上线/回滚文档。

## 风险与应对

| 风险 | 影响 | 应对 |
|---|---|---|
| Virbox OpenAPI 字段/能力与预期不同（如是否支持按锁更新到期时间、删除/锁定） | 同步与收回能力受限，影响契约 | 适配器接口隔离；拿到手册后先做接口映射评审与联调；必要时改为 D2C 方案另立变更 |
| Virbox 自动升级默认关闭 / 激活锁可离线时长过短 | 客户离线用不了或到期不更新 | 上线前 D3 检查清单；管理端/C 端指引明确；必要时由运营在平台开启自动升级 |
| 客户端本地时间/脱机绕过 | 授权风险 | 依赖 Virbox Runtime API 校验与锁机制；在线时服务端明确停用拒绝；告警运营跟进 |
| 支付重复回调/并发续期导致多续或少续 | 金额/权益错误 | 订单项唯一索引 + 行锁 + 幂等测试 |
| 首期离线即用依赖发货前写锁或首次联网 | 客户体验落差 | C 端/后台指引与上线说明明确；运营发货流程配合；quickstart 人工验收 |
| 锁号格式不符（非 12 位外壳号） | 登记被拒 | 上线前用真实锁确认；配置化/调整校验规则 |

## Complexity Tracking

无宪法违规。跨端（服务端/管理端/门面站/桌面端）与第三方 Virbox 集成通过独立契约、
适配器与 Mock 控制复杂度；不引入新的交易/授权引擎。
