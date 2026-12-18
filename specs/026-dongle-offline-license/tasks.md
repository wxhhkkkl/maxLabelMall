# Tasks：026 精锐5 加密狗离线授权与商城管理

> 约定：每个阶段**先写失败测试再实现**（宪法 I）；任务完成前其测试必须通过。
> 外部依赖 D1（Virbox OpenAPI 手册/凭据）与 D2（专用 SDK/API 密码）到位前，
> 真实联调任务标记阻塞，其余用 Mock/fake 完成。发版需所有者确认（宪法 VI）。

## Phase 0 — 契约、外部依赖与配置

- [ ] T001 [D1/D2/D3/D4] 向所有者收集并登记：Virbox OpenAPI 手册与凭据、专用 SDK 与 API 密码、
  产品/许可/模板 ID、真实锁号格式确认、Virbox 开发者中心自动升级/锁类型/可离线时长配置、
  加密狗商品 SKU 与周期价格；把结果写入部署配置说明（不提交密钥）。
- [ ] T002 依据手册补全 `contracts/virbox-openapi.md` 第 5 节清单（路径/字段/签名/时间精度/
  错误码/收回能力）；若能力与假设不符，先更新 spec/plan/契约再实现。
- [ ] T003 在 member-api 定义 `VirboxLicenseClient` 接口与请求/结果 DTO；在 member-server 实现
  `VirboxLicenseProperties`（`yudao.maxlabel.virbox.*`）与 `VirboxMockLicenseClient`
  （`enabled=false` 生效）；先写配置绑定/条件装配测试。

## Phase 1 — 数据库与领域基础

- [ ] T004 编写 `sql/mysql/056-dongle-offline-license.sql`：4 张新表（`maxlabel_dongle`、
  `maxlabel_dongle_license`、`maxlabel_dongle_bind_log`、`maxlabel_dongle_alert`）+
  `trade_order.maxlabel_dongle_id` + 「软件管理→加密狗管理/加密狗告警」菜单与权限点
  （`member:dongle:query/create/update/grant`、`member:dongle:alert:query/handle`）；
  幂等（IF NOT EXISTS / information_schema / WHERE NOT EXISTS），附回滚注释。
- [ ] T005 写 `DongleValidityCalculator` 失败单测：未过期续费、已过期续费、多次续费、跨月/闰年、
  SET_TIME 校验、排他结束时间口径、展示到期日/剩余天数。
- [ ] T006 实现 `DongleValidityCalculator` 纯函数及枚举（`MaxLabelDongleStatusEnum`、
  `MaxLabelDongleLicenseActionEnum`、`MaxLabelDongleSyncStatusEnum`、
  `MaxLabelDongleAlertTypeEnum`、`AlertStatusEnum`）；确保 T005 全绿。
- [ ] T007 创建 4 张表的 DO/Mapper（沿用项目 MyBatis-Plus 风格）；补锁号规范化/12 位格式校验
  工具及单测（去空白、大写、非法拒绝）。

## Phase 2 — 管理端后端（锁档案/授权/绑定/状态/同步）

- [ ] T008 先写 `MaxLabelDongleService` 单测（Mock Mapper + Mock VirboxClient）：
  登记锁（重复/规范化/可选绑定与首期授权）、列表筛选与汇总、详情聚合、绑定/解绑/换绑
  （写绑定日志、频繁换绑告警）、停用/挂失/恢复（调用 revoke/publish、失败不阻断状态）、
  直接续费/设置有效期（流水字段、前后值、原因必填）、重试同步、退款回滚校验（最近一笔）。
- [ ] T009 实现 `MaxLabelDongleService`/`Impl` 与 `MaxLabelDongleLicenseService`/`Impl`：
  行锁事务、事务提交后调用 Virbox、失败写同步状态与告警、幂等（订单项）。
- [ ] T010 先写 `MaxLabelDongleController` + `MaxLabelDongleAlertController` 测试：参数校验、
  权限点、错误码、分页/汇总/详情/授权/绑定/状态/同步/告警处理接口；再实现 Controller/VO
  （对照 `contracts/admin-api.md`）。
- [ ] T011 实现告警服务基础：生成/合并（同锁同类型未处理）、手动处理/忽略、自动收敛规则
  （不覆盖人工已处理）；先写单测。

## Phase 3 — 商品计划与交易订单链路

- [ ] T012 先写测试：`MaxLabelSubscriptionScopeEnum` 新增 `DONGLE(3)`；管理端计划创建/更新/
  查询支持 scope=3；公开商城首页/分类/列表/搜索排除加密狗计划商品；C 端
  `GET /product/subscription-plan/dongle/list` 返回启用计划与价格（需登录）。
- [ ] T013 实现 T012 所需的最小改动（枚举、计划服务/VO/校验、可见性过滤、C 端计划接口）。
- [ ] T014 先写交易测试：结算/创建订单的 `maxlabelDongleId` 校验（缺失/非本人/停用/挂失/未绑定/
  混单/数量≠1）、订单快照列、代客下单指定锁校验、授权订单列表判定包含
  `maxlabel_dongle_id`、纯虚拟订单支付后直接「已完成」、用户端售后创建被拒绝。
- [ ] T015 实现交易侧改动：`TradeOrderDO.maxlabelDongleId`、结算/创建/代客下单 VO 与校验、
  `TradeOrderUpdateServiceImpl`、订单查询 VO/授权订单筛选；`MemberDongleApi`
  （member-api + impl）提供校验归属/按订单发放/按订单项回滚。
- [ ] T016 先写 `TradeMaxLabelSubscriptionOrderHandler` 测试：scope=3 支付后调用发放（幂等）、
  全额退款调用回滚（部分退款不回滚）、非最近一笔拒绝；再实现分支与 `afterAfterSaleSuccess`
  扩展。
- [ ] T017 实现资金/发票/订单日志兼容检查：加密狗订单发票沿用现有规则（企业抬头限制仅适用
  企业订单）；订单状态流转测试。

## Phase 4 — C 端接口、上报校验与定时任务

- [ ] T018 先写 `AppMaxLabelDongleController` 测试：我的锁列表/详情（仅本人、越权拒绝、
  到期/即将到期/refreshPending 字段、指引文案来自配置）、上报接口（匿名/登录、未知锁、
  停用锁、过期/不一致/多账号/刷新确认、频控）、响应字段对照 `contracts/app-api.md`。
- [ ] T019 实现 C 端 Controller/Service 与 `MaxLabelDongleReportService`：上报校验与告警
  生成/合并/自动收敛；配置项（提醒天数/刷新超时/不一致宽限/换绑窗口/阈值/指引文案）。
- [ ] T020 先写定时任务测试：到期扫描幂等、刷新超时扫描、同步失败自动重试（最多次数）、
  告警自动收敛不覆盖人工状态；实现 XXL-Job handlers（默认每日到期扫描、每小时刷新/重试扫描，
  频率可配）。

## Phase 5 — 管理端 UI

- [ ] T021 先写 Vitest：`api/member/dongle` 请求参数；列表筛选/汇总渲染、分页；登记/绑定/
  授权/设置有效期表单校验与提交；详情流水/绑定/订单/告警展示；告警列表筛选与处理；
  计划表单 scope 选项；代客下单选择锁。
- [ ] T022 实现 `views/member/dongle/index.vue`、`DongleDetail.vue`、`DongleForm.vue`、
  `GrantForm.vue`、`alert/index.vue` 及 API；菜单/权限按 SQL；沿用管理端既有组件/风格，
  不引入新 UI 库。
- [ ] T023 最小改动：`views/member/subscription/plan/PlanForm.vue` 支持「加密狗」；代客下单页
  支持选择客户名下锁；相关单测更新/新增。

## Phase 6 — 门面站 UI

- [ ] T024 先写 Vitest：`MyDongleView`（空状态、列表、到期/即将到期/已过期/未授权/停用、
  续费按钮、刷新指引含 Virbox 工具链接、不出现退款/绑定/解绑入口）；路由与个人中心入口；
  `CheckoutView` 结算/下单携带 `maxlabelDongleId`；支付成功页/订单详情展示指引；
  不公开商城可见加密狗商品。
- [ ] T025 实现 `storefront/src/api/dongle.ts`、`MyDongleView.vue`、路由 `/account/dongles`、
  个人中心入口、结算/订单相关最小改动与指引展示（文案取服务端配置/接口，不写死业务事实）；
  更新 `design-consistency.spec.ts` 页面清单（如需要）。

## Phase 7 — 桌面端（`../maxlabel`）

- [ ] T026 [D2] 接入 Virbox 专用 SDK：确认 DLL/头文件/API 密码/产品许可 ID；在
  `vendorDongleReader.ts` 实现 `koffi` 加载与 `slm_init/slm_login` 校验、外壳编号脱敏读取、
  到期时间读取（若可用）、错误映射；打包配置把专用 DLL 放入 `resources`（`extraResources`），
  密码不提交源码。
- [ ] T027 先写桌面端 Vitest：fake vendor 结果映射（有效/过期/无许可/无设备/读取失败/
  服务异常）、`present/valid/reason/identifierMasked/expiresAt/lockNo`、状态切换 ≤2s、
  打包版拒绝测试注入；再实现 `vendorDongleReader` 与 `main/index.ts` 注入
  （`createConfiguredReader({ packaged, vendorRead })`）。
- [ ] T028 先写桌面端 `dongleReport` 单测：payload/令牌/tenant 头、去抖节流、失败静默、
  deny 使在线判无效并提示、refreshRequired/UNKNOWN 提示不改本地 valid、不影响轮询/打印；
  再实现 `dongleReport.ts` 与主进程接入（启动/状态变化/周期心跳）。
- [ ] T029 渲染层最小改动：起始页/只读提示展示加密狗到期/停用/读取失败/刷新提示
  （沿用 017 组件与 IPC 契约，不新增功能档位）；补对应单测。
- [ ] T030 [D2/D5] 真实硬件人工验收准备：构建含 SDK 的安装包，按 `quickstart.md` §4 执行
  并记录结果（需真实锁与 Virbox 用户工具环境）。

## Phase 8 — 集成验证、文档与上线准备

- [ ] T031 后端全量测试（相关模块）：`mvn -pl ... -am test`（注意记忆：需 `-am` 且清理 IDE 脏
  class）；前端管理端/门面站/桌面端 typecheck + Vitest；若有自定义 SQL，用真库只读跑一遍
  校验 MySQL 排序规则（记忆：H2 测不出）。
- [ ] T032 [D1] 真实 Virbox 沙箱/账号联调：首期签发、续费更新、停用收回、重试、错误码、
  时间精度换算；记录到 quickstart 结果表。
- [ ] T033 更新 `quickstart.md` / `CLAUDE.md` 当前特性段落（上线顺序、SQL 编号、口径、回滚），
  确认 SQL 056 执行顺序与菜单权限。
- [ ] T034 本地最终验证后**停下**：输出「已就绪、待发版」+ 上线步骤（SQL 056 → 后端 → 管理端
  重新登录 → 门面站 → 桌面端发布 → Virbox 运营配置 → 登记真实锁）与回滚方式，等待所有者
  确认（宪法 VI）；不得自动执行任何发布。
