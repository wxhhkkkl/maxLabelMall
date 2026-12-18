# Research：026 精锐5 加密狗离线授权

## R1. Virbox 精锐5 的两种远程更新方式

**调研来源**：
- [精锐5 加密锁介绍](https://h.virbox.com/docs/elite5-dongle/Overview/)
- [写锁流程 - VirboxLM 平台（云签）](https://h.virbox.com/docs/elite5-dongle/QuickStart2-Issue-License-to-elite5-dongle/QuickStart2-Issue-License-to-elite5-dongle_saas)
- [精锐5 如何开启授权自动更新](https://h.virbox.com/docs/elite5-dongle/faq/Elite5_Online_update)
- [许可管理平台签发远程授权](https://h.virbox.com/docs/elite5-dongle/faq/Remote-upgrade-license-Online-tools)
- [硬件锁管理](https://h.virbox.com/docs/usermanual/tools/Virbox-licmgr-center/dongle_mgr)
- [OpenAPI 简介](https://h.virbox.com/docs/usermanual/api/openAPI)

**事实**：
1. 精锐5 用户锁有 **外壳编号**（12 位字母/数字，如实测锁 `A7F900000001`；4 位开发者编号 + 8 位自定义编号，镭雕在锁上），
   可通过平台 / Virbox 用户工具 / API 读取，且与镭雕一致。
2. 云签硬件锁：开发商在 Virbox LM 开发者平台/OpenAPI 按锁号发布、更新（延长时间/改次数/删除）
   许可；终端客户在**联网电脑**安装 Virbox 用户工具后，插拔锁、每 12 小时自动检测或手动
   「刷新本地加密锁」即可把许可刷进锁内；之后可在离线环境使用。
3. 「在线自动升级」默认关闭，需开发者在开发者中心为锁开启（全部或指定锁）。
4. 也可下载 D2C 离线升级包双击升级，但需要玩家/运营获取 D2C 文件并分发；本需求指定
   「插入可联网电脑刷新」，因此选云签在线刷新路径。
5. 激活锁（用于丢锁补锁）有「可离线时长」限制，超过时长需要联网激活；永久锁不受定期激活
   约束。上线前需按商业模式在 Virbox 开发者中心配置锁类型/可离线时长，否则合法客户可能
   离线到某天突然不可用。
6. 平台签发硬件锁许可是收费服务（按次 / 按锁）；所有者确认已有账号与云签套餐。
7. Virbox OpenAPI 的详细接口手册仅在开发者中心登录可见（公开文档只有简介）；本仓库无
   凭据/SDK，属于外部依赖 D1/D2。

**决策**：采用云签硬件锁 + OpenAPI；商城后端定义 `VirboxLicenseClient` 适配器，
真实 HTTP 映射待 OpenAPI 手册到位后落地，开发与自动化测试用 Mock 适配器。

## R2. 桌面端如何读取/校验锁内授权

**调研**：
- Virbox 文档：[用 API 集成 Virbox 授权](https://h.virbox.com/docs/virboxlm-intro/Integrate_api)、
  [Runtime API](https://h.virbox.com/docs/usermanual/api/Runtime_API)、
  [Control API](https://h.virbox.com/docs/usermanual/api/Control_API)。
- 桌面端现状：`app/src/main/dongle/dongleReader.ts` 已有 `DongleReader` 接口、1 秒轮询、
  状态 diff、`createVendorReader(vendorRead)`；打包版未注入 `vendorRead`（E2）。
- 桌面端依赖已有 `koffi`（FFI，调用 `gdi32.dll` 等）且打进安装包/asarUnpack；
  `MaxLabelPrint.exe` 已有 C++/zig 原生构建链。

**可选方案**：
- A. `koffi` 加载 Virbox 开发者专属 `ss_lm_runtime.dll`，调用 `slm_init` / `slm_login`
  等 Runtime API，并用 Control API 读外壳编号/到期信息。优点：复用已有 koffi 与打包链，
  不新增原生模块依赖；缺点：需处理进程反调试/标准库 vs 调试库差异（文档提示标准库在调试
  下 10 秒后退出），需正确释放 DLL / init 一次。
- B. 编译一个独立 Helper（zig/C++）调用 SDK，输出 JSON 给 Node；隔离崩溃风险，但增加
  一个可执行文件与构建步骤。
- C. 调用 `ssclt -l local` 命令解析；依赖用户安装的用户工具 CLI 输出格式，稳定性差且不易
  拿到完整有效性校验结果（`slm_login` 才校验时间/次数/并发）。

**决策**：首选 A（`koffi` + 专用 Runtime API DLL）；如 Runtime API 在 Electron 主进程
有兼容/稳定性问题，退回 B（Helper）。两者都封装在 `vendorDongleReader.ts` 内，
上层 `DongleReader`、`entitlementService`、功能矩阵与测试注入不变。
打包构建只接受真实厂商读取，保持 017 底线；开发/测试注入 fake。

**待 D2 提供**：专用 SDK 目录（`API/C/include/*.h`、`API/C/dll/ss_lm_runtime*.dll`、
Control API 或 CLI）、API 密码、产品/许可 ID、许可中到期时间读取方式。

## R3. 有效期计算与既有订阅口径对齐

现有 `member_subscription`：
- 以 `end_time`（排他，最后有效日次日 00:00）作为逻辑到期边界；续费从 `end_time` 的前一日
  （最后有效日）作为 `startDate` 接续，`endDate = startDate.plusMonths(months)`，
  `end_time = endDate.plusDays(1).atStartOfDay()`；
- 已过期则从今天起算。

**决策**：加密狗 `expire_time` 沿用同一排他时间口径与自然月顺延规则，抽成纯函数
`DongleValidityCalculator` 单测覆盖跨月/闰年/过期续费/多次续费/设置起止。Virbox 许可以
「具体时间」起止签发时，从商城值换算为 Virbox 的起止参数（边界差 1 天/1 秒的换算在适配器
内统一并有测试）；若 Virbox 到期时间精度不同（如仅到日），在契约中标注并保持商城为期望
真相、上报比较时使用配置宽限（默认 24 小时）。

## R4. 订单与授权如何复用

现有链路：
- `maxlabel_subscription_plan`（SPU/SKU × 周期 × scope × edition × enabled）被
  `TradeMaxLabelSubscriptionOrderHandler` 用于支付后发放；企业订单已在
  `TradeOrderUpdateServiceImpl` 做下单前校验并把 `maxlabel_org_id` 快照进 `trade_order`。
- 会员/企业授权商品不出现在公开商城（已实现过滤）。
- 授权订单列表按 `maxlabel_subscription=1 OR maxlabel_org_id IS NOT NULL` 判定。
- 退款按订单项全额退款回滚（055）。

**决策**：
- 新增 `scope=3 加密狗` 复用计划/商品/价格体系与后台配置；加密狗商品同样不公开。
- `trade_order.maxlabel_dongle_id` 快照锁；下单时校验归属/状态/单独下单/数量=1。
- 支付后由订单处理器调用 member 模块 `MemberDongleApi.grantByOrder`（幂等）；
  退款全额回滚调用 `rollbackByOrderItem`；授权订单筛选扩展条件。
- 不把加密狗授权写入会员订阅/企业席位表，避免污染 `/member/subscription/get` 与看板统计。

## R5. 校验与异常告警模型

**问题**：锁在离线使用时商城无法实时感知；能拿到的信号只有：Virbox 同步结果、
桌面端联网心跳（锁号/本地有效期/登录会员）、管理端操作（绑定/换绑/调整）、定时扫描。

**决策**：
- 商城保存「期望授权状态」（`expire_time`、状态、绑定会员）与每次下发结果；
- 桌面端在能联网时上报最小集合（锁号、本地有效/到期、版本、登录会员由令牌确定）；
- 服务端比对生成/合并 8 类告警（见 spec FR-666），同锁同类型未处理告警合并 count；
- XXL-Job 定时扫描到期前、刷新超时、同步失败重试；条件恢复时自动收敛（不覆盖人工已处理）；
- C 端只展示自己的锁与到期提示；不发送短信/邮件/微信（Q185）。

## R6. 安全与隐私

- 桌面端 `valid` 的唯一来源是 Virbox Runtime API（厂商签名/锁内验证），不得信任本地文件/
  卷标；打包版禁止测试注入（沿用 017）。
- 商城不保存 Virbox API 密钥到数据库或日志；配置走 yaml/环境变量，同步错误信息脱敏。
- 上报接口 `@PermitAll` 只接收锁号/状态/到期/版本；登录会员从令牌解析，不信任请求体；
  不返回客户手机号等隐私；限长/限频（可配置）。
- C 端接口严格按登录会员过滤，防越权；管理端接口按权限点。

## R7. 其他决策

| 主题 | 决策 | 理由 |
|---|---|---|
| 一把锁多会员 | 不允许；换绑留日志 | 明确归属、便于告警与客服 |
| 一会员多锁 | 允许 | 实际客户可能持多把 |
| 退款 | 用户不可退；后台全额退最近一笔 | 与 012/009 口径一致，避免多次折算 |
| 管理端直接调整 | 支持（不要求订单） | Q184；客服兜底 |
| 首期离线即用 | 发货前预写许可或客户首次联网插锁 | Q178；由运营流程配合 |
| 商品售卖 | 独立商品 + 可配周期；不公开商城 | Q182；复用计划体系 |
| 通知 | 管理端看板 + C 端页面提示 | Q185；无短信/微信 |

## 待澄清/待提供（不阻塞规格，阻塞真实联调）

1. Virbox OpenAPI 手册与凭据、产品/许可 ID、锁模板 ID（D1）。
2. Virbox 专用 SDK DLL、头文件、API 密码（D2）。
3. 实际发售锁的锁号确认（12 位外壳编号）与 Virbox 平台 D3 配置。
4. 加密狗授权商品的周期档位与售价（运营后台配置，D4）。
