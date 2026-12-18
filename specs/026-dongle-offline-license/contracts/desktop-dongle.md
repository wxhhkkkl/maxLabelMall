# 桌面端加密狗契约（`../maxlabel`）

> 桌面端已有 017 授权判定框架；本契约规定真实厂商读取与在线上报的接口边界。
> 依赖 D2（Virbox 专用 SDK 动态库/头文件 + API 密码 + 产品/许可标识）。

## 1. 厂商读取器（`vendorDongleReader.ts`）

> 2026-12-17 核对：`.env` 的 `Virbox_AppID` / `Virbox_Secret` 是 OpenAPI 凭据；
> `Virbox_API_Secret`（32 位）推测为 Runtime API 密码（待 SDK 到位后确认）。
> **仍缺**：Virbox 开发者专属 SDK 文件（`ss_lm_runtime.dll`、Control API 库、头文件/示例）。


### 1.1 接口（沿用现有 `DongleReader`）

```ts
export interface DongleReadResult {
  present: boolean
  valid: boolean
  reason?: DongleInvalidReason   // absent | unwritten | expired | unreadable | rejected | unsupported
  identifierMasked?: string      // 外壳编号脱敏（前 2 + **** + 后 2）
  /** 可选扩展：锁内到期时间（ISO）与原始锁号（仅用于上报，不展示完整锁号） */
  expiresAt?: string
  lockNo?: string
  /** 可选：在线校验后的提示（由 main 结合上报响应设置，不来自厂商） */
  notice?: string
}
```

### 1.2 校验流程（Windows 发布版）

1. 加载 Virbox 开发者专属 Runtime API 动态库（如 `ss_lm_runtime.dll`，随安装包
   `extraResources` 打包；通过 `koffi` 加载；失败 → `{present:false, valid:false, reason:'unreadable'}`
   或 `unsupported` 区分「DLL 缺失」）。
2. 调用 `slm_init`（进程内只初始化一次，传 API 密码；密码来自构建注入配置，不入源码）。
3. 调用 `slm_login` 校验本产品/许可：成功（SS_OK）→ 继续读取外壳编号与到期时间；
   返回过期/无许可/不匹配等错误 → 映射为 `expired` / `unwritten` / `rejected`；
   通信失败（用户工具服务未启动等）→ `unreadable`；无设备 → `absent`。
4. 读取外壳编号（Control API 或等效），脱敏返回 `identifierMasked`，原文 `lockNo` 仅保留在
   main 进程用于上报，不传给渲染层完整展示（渲染层只显示脱敏/状态）。
5. 读取到期时间（若 SDK 可读）；读不到则 `expiresAt` 为空，不影响 `valid` 判定。
6. 退出/刷新时释放会话（`slm_logout`）；轮询由现有 `DongleWatcher` 1 秒驱动，需保证
   调用耗时不阻塞主进程事件循环（同步 FFI 调用需评估超时/异步化；必要时用 Helper 子进程）。
7. 任何异常统一返回无效 + 原因，**绝不**回退到卷标/序列号/本地 JSON 匹配。
8. 开发/测试构建仍可用 `MAXLABEL_TEST_ENTITLEMENT` / fake `vendorRead` 注入；
   打包构建 `packaged=true` 只走真实厂商读取。

### 1.3 配置注入

- 需要的配置：SDK 动态库路径（相对 resources）、API 密码、产品/许可 ID（可能需要应用
  唯一标识）。
- 构建时通过环境变量/本地安全配置注入（例如 `MAXLABEL_VIRBOX_DLL_DIR`、
  `MAXLABEL_VIRBOX_API_PASSWORD` 等）；不得把密码或开发者 SDK 私密文件提交到 git。
- 打包脚本 `scripts/build-windows.cjs` / `package.json` `extraResources` 把专用 DLL 与
  必要配置文件放入安装包 `resources/virbox/`；缺失时启动提示「未安装/缺少 Virbox 组件」，
  不影响无锁用户的登录会员流程（按 017 判定）。

## 2. 在线心跳上报（`dongleReport.ts`）

### 2.1 触发

- 应用启动且检测到加密狗（有效或存在但无效）后延迟上报一次；
- `DongleWatcher` 状态变化时上报（去抖，例如 2 秒内合并）；
- 周期心跳：默认每 6 小时（可配置），应用运行期间；失败静默重试（退避），不弹错、
  不影响离线使用与打印。

### 2.2 请求

`POST {mallOrigin}/app-api/member/dongle/report`（`tenant-id` 头沿用桌面端现有商城请求
封装；HTTPS 固定 `https://new.yuwangchenfa.com` 或现有 `FIXED_MALL_ORIGIN` 配置）。
如已登录商城则携带会员令牌（现有 `mallAuth` 提供），未登录不带。

```json
{
  "lockNo": "112200000001",
  "licenseValid": true,
  "licenseExpireTime": 1829028988000,
  "appVersion": "1.4.7",
  "reportTime": 1797495206000
}
```

> ⚠️ yudao 全局把 `LocalDateTime` 序列化/反序列化为 **epoch 毫秒数**
> （`TimestampLocalDateTimeSerializer` / `TimestampLocalDateTimeDeserializer`），
> 所以商城后端 VO 的 `licenseExpireTime` / `reportTime` 用 epoch 毫秒（number）传输。
> `reportTime` 仅留痕，告警判断以服务端时间为准。

超时 ≤ 5 秒；响应解析失败/网络错误静默忽略。

### 2.3 响应处理

```json
{
  "status": "OK",
  "deny": false,
  "expectedExpireTime": "2027-12-18 00:00:00",
  "refreshRequired": false,
  "message": ""
}
```

- `deny=true`（服务端明确停用/挂失）→ main 进程将加密狗状态视为无效
  （`valid:false, reason:'rejected'` 并可带 `notice`），推送 `entitlement:changed` 让界面
  进入只读并提示 `message`；再次插件/网络恢复后重新校验（若服务端恢复可重新允许）。
- `refreshRequired=true` 或 `status=MISMATCH` → 界面显示提示（如「续费后请联网刷新加密狗
  授权」/服务端 `message`），不改变本地 `valid`（以厂商锁内许可为准）。
- `status=UNKNOWN` → 提示联系客服（不上报完整锁号给 UI），不强制失效。
- 网络失败时：保留当前本地厂商校验结果，不显示错误弹窗（离线模式）。

### 2.4 展示（渲染层）

- 起始页左栏在加密狗有效时显示「加密狗（全部功能）」（沿用 017 FR-005）；若可获得
  `expiresAt` 或服务端 `expectedExpireTime`，可展示到期日（`expireDate` 口径由服务端/
  桌面端计算；不自行编造业务事实）。
- 只读/失效提示沿用 017 的统一提示，新增原因：加密狗已过期/被停用/读取失败（区分原因，
  给出检查 Virbox 用户工具/联系客服的提示；不写死未验证的客服承诺）。
- 不新增功能矩阵或版本档位。

## 3. 测试

- 单元测试（Vitest）：结果映射（present/valid/reason/identifierMasked/expiresAt/lockNo）、
  错误码映射、DLL 缺失、服务不可用；上报 payload 构造、去抖、节流、失败静默、deny 生效、
  refreshRequired 提示、网络失败保留本地结果；不引入真实 DLL 依赖（注入 fake）。
- 集成测试：HTTP 请求体/令牌/tenant 头；report 不影响 entitlement 轮询时序。
- 真实硬件验收（quickstart，人工）：真实精锐5 写许可 → 断网解锁；拔锁只读；过期/空白锁
  拒绝；联网上报后台可见、停用后在线拒绝；续费后联网刷新到期日更新。
