# Virbox 云签硬件锁 OpenAPI 适配契约

> 来源：[OpenAPI 手册](https://developer-new.lm.virbox.com/doc/OpenAPI.html)
> （内容端点 `https://developer-new.lm.virbox.com/document/OpenAPI/content`），
> 2026-12-17 用 `.env` 凭据做只读接口核对（`productList` / `dm/getBriefInfo` /
> `dm/getStatus` / `dlm/getLicenseDetail` / `dlm/getLicenseRecords` / `templateList`）。
> 凭据仅存在 `.env` / 部署配置，不入库、不入日志、不写入本文档。

## 1. 接入约定（实际接口）

- **Base URL**：`https://openapi.senseyun.com`
- **路径**：`/v2/sv/<操作>`，如 `/v2/sv/dlm/issueAddLicense`
- **方法**：`POST`，`Content-Type: application/json`，UTF-8
- **鉴权（公共 Header）**：
  - `SenseAppID`：开发者 AppID
  - `SenseTimestamp`：UTC 毫秒时间戳（与服务器时间差过大会失败）
  - `SenseNonce`：每次唯一（UUID）
  - `SenseSign`：`Base64(HMAC_SHA256(SenseTimestamp + SenseNonce + ResourceURI + BodyContent, Secret))`
    - `ResourceURI` 即 `/v2/sv/...`；`BodyContent` 必须与发送的原始 JSON 字节一致
      （建议先序列化一次，签名与发送共用同一字符串）
- **响应**：JSON，`code = 0` 成功，其它值为失败（`desc` 为原因）；
  部分批量接口外层 `code=0` 仍需检查逐项 `result` / 汇总。
- **时间**：OpenAPI 使用 UTC 秒时间戳（`startTime`/`endTime` 为 number 秒）；
  商城 `LocalDateTime`（Asia/Shanghai）在适配器内转换。

### `.env` 凭据映射（2026-12-17 实测确认）

| `.env` 键 | 用途 | 说明 |
|---|---|---|
| `Virbox_AppID` | `SenseAppID` | 32 位；配合 `Virbox_Secret` 调用 OpenAPI 成功 |
| `Virbox_Secret` | OpenAPI `Secret`（HMAC 密钥） | **已实测**：`productList` 返回 `code=0` |
| `Virbox_API_Secret` | ⚠️ 不是 OpenAPI Secret（用它返回 `code=10001 鉴权失败`） | 推测是桌面端 **Runtime API 密码**；待 SDK 到位后确认 |

> 生产/测试环境建议把密钥放到部署配置/环境变量（如 `VIRBOX_APP_ID` / `VIRBOX_SECRET`），
> 不要直接读取仓库根 `.env` 作为生产配置；本地联调可从 `.env` 注入。

### 当前开发者账号下的关键标识（实测）

| 项 | 值 | 备注 |
|---|---|---|
| 产品 `maxlabel` | `licenseId = 20261208` | `licenseForm: [1,2,4]`，modules: `[{moduleId:1, moduleName:"子模块1"}]` |
| 现有测试锁 | `shellNumber = A7F900000001`（12 位字母数字） | `deviceId = 9733BF01000702028D0D0004000D0017` |
| 该锁状态 | `activationMode = FOREVER`、`status = NORMAL`、`offlineDays = 14`（永久锁不表示限制）、`allowedOperations = [CHANGE_TO_PERIOD, LOCK]` | 永久锁可长期离线；**不能再执行 `REPORT_LOSS`** |
| 该锁自动升级 | `autoUpgrade = false` | 需通过 `dm/autoUpgradeSwitcher` 开启 |
| 现有许可 | `licenseId=20261208`、`status=0`、`isForever=false`、`concurrent=1`、`concurrentType=winUserSession`、`modules=[1]`、`startTime/endTime` 秒、`upgradeStatus=0`（未升级） | `licenseSource=3`（开发者中心） |
| 账户模板 | `templateList(licenseId=20261208)` 为空 | `dlm/*` 发布许可**不需要**模板（模板是云锁/软锁用） |
| 账户余额 | `totalBalance=0` | 硬件锁云签计费是否单独开通/按次按锁，需与 Virbox 确认（见 §6） |

## 2. 商城使用的 OpenAPI 接口

### 2.1 发布添加硬件锁许可（首期授权、续费、恢复）

`POST /v2/sv/dlm/issueAddLicense`

| 字段 | 类型 | 商城传值 |
|---|---|---|
| `shellNumber` | string | 锁号（规范化后，如 `A7F900000001`） |
| `licenseId` | number | 配置 `20261208` |
| `force` | boolean | `true`（锁内有则先删后加 → 幂等覆盖，首期/续费/恢复统一用） |
| `isForever` | boolean | `false`（始终按商城到期时间限时） |
| `startTime` | number | 商城 `start_time` 转 UTC 秒 |
| `endTime` | number | 商城 `expire_time` 转 UTC 秒 |
| `concurrent` | number | 待确认：现有许可为 `1`，可配置 |
| `concurrentType` | string | 待确认：现有许可为 `winUserSession`，可配置 |
| `module` | array | 待确认：现有许可为 `[1]`，配置 |
| `version` | number | 默认 `0`（不传） |
| `remark` | string | 授权流水备注/订单号摘要（≤ 建议长度，不含隐私） |

响应：`{ "code": 0, "desc": "成功" }`；非 0 为业务/鉴权失败。
（`dlm/issueUpdateLicense` 支持 `endTime: {op:"set"/"inc"/"disable", value}`，
但 `issueAddLicense(force=true)` 语义更简单且统一；如确认 `issueUpdateLicense` 更合适可切换，
契约与测试需同步更新。）

### 2.2 发布删除硬件锁许可（停用/挂失收回）

`POST /v2/sv/dlm/issueDeleteLicense`

```json
{ "shellNumber": "A7F900000001", "licenseId": 20261208 }
```

- 默认强制删除，许可不存在也返回成功；用于停用/挂失/收回。
- 注意：删除是云签指令，**锁内许可要等锁下次联网刷新/升级才失效**；
  期间由桌面端在线上报（`dm/getStatus` 或上报校验）产生告警。

### 2.3 获取硬件锁许可详情（状态/升级结果/到期核对）

`POST /v2/sv/dlm/getLicenseDetail`

参数：`shellNumber`（可选）、`licenseId`（可选）、`issueTimeBegin/End`（秒）、
`currentPage`（1）、`pageSize`（≤100）。

关键返回（`data.rows[]`）：

- `licGuid`、`licenseId`、`productName`、`shellNumber`、`deviceId`
- `status`：0 正常 / 1 被删除
- `isForever`、`startTime`（秒）、`endTime`（秒）
- `endTimeOpType/startTimeOpType`（0 未设置 1 设置 2 追加 4 不限制）
- `concurrent`、`concurrentType`、`modules`
- `upgradeStatus`：0/1 未升级、2 升级成功、3 升级失败、4 跳过升级
- `failedMsg`、`updateTime`、`createTime`
- ⚠️ 文档示例中 `endTime` 类型标注不一致（表格为 string、示例为 number）；适配器按
  Jackson 宽松解析（`JsonNode` 转 long）。

用途：定时任务可查询 `upgradeStatus=2`（已刷进锁）作为「刷新确认」的辅助依据；
管理端详情展示服务端最新许可状态。

### 2.4 获取硬件锁许可升级记录（刷新/失败历史）

`POST /v2/sv/dlm/getLicenseRecords`

参数：`shellNumber`（必填）、`licenseId`（必填）、`issueTimeBegin/End`、分页。

关键返回：`rows[]` 含 `opType`（0 添加 / 1 更新 / 2 删除）、`upgradeStatus`、`upgradeMsg`、
`upgradeRecords[]`（`machineName`/`netIp`/`reportAt`/`downloadAt`/`upgradeStatus` 等），
可用于管理端排障（谁何时刷新、失败原因）。

### 2.5 硬件锁信息与状态

| 接口 | 用途 | 关键字段 |
|---|---|---|
| `POST /v2/sv/dm/getBriefInfo` | 锁是否存在、归属备注、是否开启在线自动升级 | `rows[]`: `shellNumber`、`deviceId`、`autoUpgrade`、`userName`/`cellphone` 等、分页 |
| `POST /v2/sv/dm/getStatus` | 批量查锁状态（≤100 把，外壳号精确） | `items[]`: `shellNumber`、`result`（`FOUND`/`NOT_FOUND`）、`activationMode`（`FOREVER`/`PERIOD`）、`status`（`NORMAL`/`REPORTED_LOSS`/`LOCKED`/`LOCK_WAITING` 等）、`offlineDays`、`allowedOperations` |
| `POST /v2/sv/dm/autoUpgradeSwitcher` | 开关某把锁的在线自动升级 | `shellNumber`、`autoUpgrade`（boolean）→ `code/desc` |
| `POST /v2/sv/dm/switchStatus` | 锁定/解锁/挂失/变更激活类型/可离线时长 | `items[]`: `shellNumber`、`operation`（`LOCK`/`UNLOCK`/`REPORT_LOSS`/`CANCEL_REPORT_LOSS`/`CHANGE_TO_FOREVER`/`CHANGE_TO_PERIOD`/`UNDO`/`CHANGE_OFFLINE_DURATION`）、`offlineDays`；逐项检查 `result`（`ACCEPTED`/`SKIPPED`/`FAILED`） |
| `POST /v2/sv/dm/modifyContact` | 同步锁的联系人信息（可选） | `shellNumber`、`userName`/`cellphone` 等（注意隐私，非必需） |

**锁类型差异（实测 `A7F900000001` 为 `FOREVER`）**：
- `FOREVER` 永久锁：可长期离线；`allowedOperations` 仅含 `CHANGE_TO_PERIOD`、`LOCK`，
  **不支持 `REPORT_LOSS` 挂失**；停用/挂失统一用 `LOCK`（+ 删除/收回许可）。
- `PERIOD` 激活锁：支持 `REPORT_LOSS`/可离线时长，但离线超过 `offlineDays` 需联网激活。
- 商城「停用/挂失」动作映射（建议）：
  - 停用/挂失：`dlm/issueDeleteLicense` + `dm/switchStatus(LOCK)`；
  - 恢复：`dm/switchStatus(UNLOCK)` + 按当前到期日 `dlm/issueAddLicense(force=true)`；
  - 若锁为 `PERIOD` 且需要挂失语义，可另加 `REPORT_LOSS`（需 `dm/getStatus` 预检）。
- 商城登记/授权时建议调用 `dm/autoUpgradeSwitcher(autoUpgrade=true)`，保证客户联网插锁
  能自动拉取许可（需所有者确认是否对所有托管锁默认开启）。

## 3. 内部适配器接口：`VirboxLicenseClient`

```java
public interface VirboxLicenseClient {
    /** 按商城期望有效期下发/覆盖锁许可（issueAddLicense force=true）。 */
    VirboxSyncResult publish(VirboxPublishRequest request);
    /** 收回锁许可（issueDeleteLicense），并可选锁定锁（switchStatus LOCK）。 */
    VirboxSyncResult revoke(VirboxRevokeRequest request);
    /** 恢复：解锁（switchStatus UNLOCK）+ 重新下发当前有效期。 */
    VirboxSyncResult restore(VirboxPublishRequest request);
    /** 查询许可详情（getLicenseDetail）用于刷新确认与排障。 */
    VirboxLicenseInfo queryLicense(String shellNumber);
    /** 查询锁状态（getStatus）与开启自动升级（autoUpgradeSwitcher）。 */
    VirboxDongleStatus queryStatus(String shellNumber);
    void ensureAutoUpgrade(String shellNumber);
}
```

请求/结果 DTO：

```java
class VirboxPublishRequest {
    String shellNumber;
    LocalDateTime startTime;   // 商城时区
    LocalDateTime endTime;     // 商城排他结束时间
    String operationKey;       // 幂等/追踪用（写 remark 可不暴露）
    String remark;
}
class VirboxSyncResult {
    boolean success;
    boolean retryable;         // 网络/5xx 可重试；鉴权/业务拒绝不可重试
    String remoteRef;          // licGuid（如从查询/返回可得）
    String message;            // 脱敏错误/结果
    LocalDateTime syncTime;
}
```

配置（`VirboxLicenseProperties`，前缀 `yudao.maxlabel.virbox`）：

| 配置 | 说明 |
|---|---|
| `enabled` | `false` 时使用 Mock（本地/单测）；生产必须 `true` 且配置完整（启动校验） |
| `base-url` | 默认 `https://openapi.senseyun.com` |
| `app-id` / `secret` | 对应 `Virbox_AppID` / `Virbox_Secret`（不落库/日志） |
| `license-id` | `20261208`（产品 `maxlabel`） |
| `concurrent` / `concurrent-type` / `modules` | 待确认（现有许可：`1` / `winUserSession` / `[1]`） |
| `auto-upgrade-on-register` | 是否在登记/授权时调用 `dm/autoUpgradeSwitcher(true)`（待确认，建议 true） |
| `timeout.*` / `max-retry` | 连接/读取超时与自动重试 |

## 4. 调用时机与失败处理

- 触发：管理端登记授权/续费/设置有效期/恢复/停用挂失/手动重试；订单支付成功发放；
  退款回滚；定时任务自动重试与状态/刷新确认扫描。
- 时机：**商城数据库事务提交后**调用；失败只更新 `sync_status/sync_error` 与
  `SYNC_FAILED` 告警，不回滚商城授权；成功回写同步时间并收敛告警。
- 刷新确认：
  - 桌面端在线上报（锁内有效期/有效状态）可确认；
  - 定时任务也可调用 `dlm/getLicenseDetail`（`upgradeStatus=2` 且 `endTime` 与商城一致）
    作为辅助确认，降低仅靠心跳的漏报（新锁可能长时间不联网）。
- 重试：网络错误/超时/5xx 可重试；`code=10001`（鉴权）或业务拒绝不自动重试并告警。
- 日志：记录动作、锁号（可打码）、结果、耗时、脱敏 `desc`；**严禁**记录 AppID/Secret/
  `SenseSign`。
- 幂等：`issueAddLicense(force=true)` 重复调用覆盖同一许可；`issueDeleteLicense` 默认强制删除
  不报「不存在」；同一 `operationKey` 可在流水去重。

## 5. 所有者确认结果与剩余输入（2026-12-17）

已确认：
- [x] SDK 路径：`D:\virboxsdk\senseshield\sdk`（Windows x64 DLL：`slm_runtime.dll` /
      `slm_runtime_dev.dll`(仅开发调试) / `slm_control.dll` / `ssc_service.dll` / `libeay32.dll` /
      `libx509.dll`；头文件 `ss_lm_runtime.h` / `ss_lm_control.h` / `ss_error.h` 等）。
- [x] `Virbox_API_Secret` = SDK Runtime API 密码（32 位 hex → 16 字节 binary，`ST_INIT_PARAM.password`）。
- [x] 云签硬件锁已开通（计费商户确认）。
- [x] 可在测试锁 `A7F900000001` 上做写入联调（issueAddLicense/删除/锁定等）。
- [x] 同意后端在登记/授权时自动调用 `dm/autoUpgradeSwitcher(autoUpgrade=true)`。
- [x] 同意停用/挂失映射：`LOCK + issueDeleteLicense`，恢复：`UNLOCK + issueAddLicense`。
- [ ] 许可参数 `concurrent` / `concurrentType` / `module`：默认先沿用现有许可
      `1` / `winUserSession` / `[1]`（做成配置项；如所有者要调整另行确认）。
- [ ] 锁号格式：暂不确定是否全部为 12 位字母数字 → 校验放宽为字母/数字 1~64 位（不强制 12 位）。
- [ ] 加密狗授权售价 ¥1280，SKU 尚未配置；对应周期（如 12 个月）待确认，上线前在管理端配置。
- [ ] 是否同一 AppID 同时用于测试与生产（当前 `.env` 一套凭据，按需再加环境分开）。

## 6. Mock 行为（开发/测试用）

`VirboxMockLicenseClient` 在 `enabled=false` 时生效：

- `publish` 记录请求并返回成功（或按测试开关/注入返回失败），`remoteRef` 用
  `mock:<shellNumber>:<operationKey>`；
- `revoke`/`restore`/`queryLicense`/`queryStatus`/`ensureAutoUpgrade` 返回对应模拟结果；
- 供 JUnit 断言调用次数、参数、幂等与失败告警；不用于生产。
