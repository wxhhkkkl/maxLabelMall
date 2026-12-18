# 管理端 API 契约：加密狗管理与告警（`/admin-api`）

所有接口返回 yudao 标准包装 `CommonResult<T>`（`{ code, data, msg }`）；分页返回
`PageResult<T>`（`{ list, total }`）。鉴权沿用管理端登录态 + 权限点。字段为 camelCase。

权限点（SQL 迁移 `056-dongle-offline-license.sql` 插入）：

| 权限点 | 说明 |
|---|---|
| `member:dongle:query` | 查看加密狗列表/详情/汇总/流水/绑定日志/可绑定会员/代客选锁 |
| `member:dongle:create` | 登记锁号、绑定/首次授权 |
| `member:dongle:update` | 修改备注、绑定/解绑/换绑、停用/挂失/恢复、重试同步 |
| `member:dongle:grant` | 直接续费/设置有效期 |
| `member:dongle:alert:query` | 查看告警 |
| `member:dongle:alert:handle` | 处理/忽略告警 |

菜单：「软件管理 → 加密狗管理」「软件管理 → 加密狗告警」；按钮权限与上表对应。

---

## 1. 锁档案

### 1.1 分页列表

`GET /admin-api/member/dongle/page`

查询参数：

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `pageNo` | int | 是 | 页码 |
| `pageSize` | int | 是 | 每页条数 |
| `lockNo` | string | 否 | 锁号模糊/精确（规范化后查询） |
| `ownerMemberMobile` | string | 否 | 绑定会员手机号（精确/模糊） |
| `status` | int | 否 | 0 正常 / 1 停用 / 2 挂失 |
| `bound` | boolean | 否 | true 已绑定 / false 未绑定 |
| `syncStatus` | int | 否 | 0 未同步 / 1 已同步 / 2 失败 |
| `expireStart` / `expireEnd` | datetime | 否 | 到期时间区间（`yyyy-MM-dd HH:mm:ss`） |
| `expiringSoon` | boolean | 否 | 仅看配置天数内即将到期（未过期） |
| `expired` | boolean | 否 | 仅看已过期（有到期时间且 < now） |
| `hasAlert` | boolean | 否 | 仅看存在待处理告警的锁 |

响应 `list[]`：

```json
{
  "id": 1,
  "lockNo": "112200000001",
  "ownerMemberId": 1001,
  "ownerMemberMobile": "138****0000",
  "ownerMemberNickname": "张三",
  "status": 0,
  "statusName": "正常",
  "startTime": "2026-12-17 00:00:00",
  "expireTime": "2027-12-18 00:00:00",
  "remainingDays": 365,
  "expiringSoon": false,
  "expired": false,
  "syncStatus": 1,
  "syncTime": "2026-12-17 10:00:00",
  "syncError": null,
  "lastReportTime": "2026-12-17 12:00:00",
  "lastReportValid": true,
  "lastReportExpireTime": "2027-12-18 00:00:00",
  "lastRefreshTime": "2026-12-17 11:30:00",
  "pendingAlertCount": 0,
  "remark": ""
}
```

> 到期展示：`expireTime` 为排他时间（最后有效日次日 00:00），响应同时给出展示用
> `expireDate`（如 `2027-12-17`）与 `remainingDays`，前端不自行计算月末/天数。

### 1.2 汇总统计

`GET /admin-api/member/dongle/summary`

响应：

```json
{
  "total": 120,
  "normal": 110,
  "disabled": 3,
  "lost": 2,
  "unbound": 10,
  "unauthorized": 5,
  "expiringSoon": 8,
  "expired": 6,
  "syncFailed": 1,
  "pendingAlerts": 4
}
```

### 1.3 详情

`GET /admin-api/member/dongle/get?id=1`

响应在列表项基础上增加：

```json
{
  "ownerMember": { "id": 1001, "mobile": "138****0000", "nickname": "张三" },
  "virboxLicenseId": "xxx",
  "virboxTemplateId": "xxx",
  "lastReportAppVersion": "1.4.7",
  "lastReportMember": { "id": 1001, "mobile": "138****0000" },
  "licenses": [ /* 授权流水，字段见 2.1 */ ],
  "bindLogs": [ /* 绑定日志，字段见 3.1 */ ],
  "orders": [ /* 关联订单摘要：id, no, payPrice, status, createTime */ ],
  "alerts": [ /* 最近告警，字段同告警列表 */ ]
}
```

### 1.4 登记锁号（可同时绑定+首期授权）

`POST /admin-api/member/dongle/create` — 权限 `member:dongle:create`

```json
{
  "lockNo": "112200000001",
  "ownerMemberId": 1001,
  "grantMode": "PERIOD",         // NONE | PERIOD | SET_TIME
  "periodMonths": 12,            // grantMode=PERIOD 必填
  "startTime": null,             // grantMode=SET_TIME 必填
  "expireTime": null,            // grantMode=SET_TIME 必填（> startTime）
  "remark": "",
  "reason": "首期授权"            // 授权原因（写流水备注）
}
```

校验与行为：

- `lockNo` 服务端去空白、转大写，仅允许字母/数字且长度 1~64（当前锁如 `A7F900000001`，不强制 12 位）；重复返回业务错误「锁号已存在」。
- `ownerMemberId` 可空；非空时校验会员存在并写绑定日志（action=1）。
- `grantMode != NONE` 时：计算有效期（`PERIOD` 从当前时间起算 N 个自然月；
  `SET_TIME` 使用请求起止），写入锁档案与一笔 `action=1` 流水，然后调用 Virbox 下发；
  下发失败不影响接口成功返回（`syncStatus=2` + 错误原因 + 告警），响应仍返回新档案 id。
- 响应：`{ "id": 1, "syncStatus": 1, "syncError": null }`

### 1.5 修改备注

`PUT /admin-api/member/dongle/update` — 权限 `member:dongle:update`

```json
{ "id": 1, "remark": "..." }
```

### 1.6 绑定 / 解绑 / 换绑

`POST /admin-api/member/dongle/bind` — 权限 `member:dongle:update`

```json
{ "id": 1, "memberId": 1002, "reason": "客户更换账号" }
```

- `memberId` 为空表示解绑（等价于解绑语义，也可用 `unbind`）；非空表示绑定或换绑。
- 校验会员存在；与原绑定相同时拒绝或无操作；写 `maxlabel_dongle_bind_log`；
  若窗口内换绑次数达到阈值触发 `REBIND_FREQUENT` 告警（同类型合并）。
- 响应：`{ "success": true }`

`POST /admin-api/member/dongle/unbind` — 权限 `member:dongle:update`

```json
{ "id": 1, "reason": "客户退货" }
```

### 1.7 停用 / 挂失 / 恢复

`POST /admin-api/member/dongle/update-status` — 权限 `member:dongle:update`

```json
{ "id": 1, "status": 1, "reason": "客户挂失" }
```

- `status`: 0 正常 / 1 停用 / 2 挂失；变更前后相同拒绝。
- 记录审计；状态改为 1/2 时调用 Virbox 收回/失效锁许可（失败则 `syncStatus=2` + 告警，
  不回滚状态）；恢复为 0 时按当前 `expireTime` 重新下发（未授权则仅记录状态）。
- 响应：`{ "success": true, "syncStatus": 1, "syncError": null }`

### 1.8 直接续费 / 设置有效期（代客直接调整）

`POST /admin-api/member/dongle/grant` — 权限 `member:dongle:grant`

```json
{
  "id": 1,
  "grantMode": "PERIOD",        // PERIOD | SET_TIME
  "periodMonths": 12,
  "startTime": null,
  "expireTime": null,
  "reason": "客服代续费（必填）"
}
```

- 校验锁存在；`SET_TIME` 时 `expireTime > startTime`；`reason` 必填。
- `PERIOD`：新终点 = `max(now, 当前 expireTime)` 顺延 N 个自然月（沿用订阅排他口径）；
  已过期从当前时间起算；`SET_TIME` 直接设置起止。
- 写 `action=3` 流水（`operatorId`、`reason`、`prevStartTime/prevEndTime`），更新档案，
  调用 Virbox；返回同步状态。
- 响应：`{ "id": 1, "expireTime": "2027-12-18 00:00:00", "syncStatus": 1, "syncError": null }`

### 1.9 重试 Virbox 同步

`POST /admin-api/member/dongle/sync` — 权限 `member:dongle:update`

```json
{ "id": 1 }
```

- 按当前锁状态与商城期望值重新调用 Virbox（正常→下发当前有效期；停用/挂失→收回）；
  成功更新 `syncStatus=1`、`syncTime`、清除 `syncError`，并按规则收敛 `SYNC_FAILED` 告警；
  失败更新 `syncStatus=2`、`syncError`，生成/合并告警。
- 响应：`{ "syncStatus": 1, "syncError": null, "syncTime": "..." }`

### 1.10 授权流水分页（可按锁过滤）

`GET /admin-api/member/dongle/license/page` — 权限 `member:dongle:query`

参数：`dongleId`（必填）、`pageNo`、`pageSize`。响应字段：

```json
{
  "id": 10,
  "dongleId": 1,
  "lockNo": "112200000001",
  "ownerMemberId": 1001,
  "action": 2,
  "actionName": "订单续费",
  "periodMonths": 12,
  "startTime": "2027-12-18 00:00:00",
  "endTime": "2028-12-18 00:00:00",
  "prevStartTime": "2026-12-17 00:00:00",
  "prevEndTime": "2027-12-18 00:00:00",
  "edition": "enterprise",
  "sourceOrderId": 9001,
  "sourceOrderNo": "O202612170001",
  "refunded": false,
  "syncStatus": 1,
  "syncTime": "2026-12-17 10:00:00",
  "syncError": null,
  "operatorId": null,
  "remark": "",
  "createTime": "2026-12-17 09:59:00"
}
```

### 1.11 会员选择器（绑定/代客下单用）

`GET /admin-api/member/dongle/member-simple-list?mobile=&nickname=` — 权限
`member:dongle:query`

响应：`[{ "id": 1001, "mobile": "138****0000", "nickname": "张三" }]`（复用会员查询能力，
不新增会员数据暴露）。

`GET /admin-api/member/dongle/simple-list?ownerMemberId=1001` — 权限 `member:dongle:query`

供代客下单选择该客户名下可用锁：仅返回 `ownerMemberId` 匹配、状态=正常、已绑定的锁：
`[{ "id": 1, "lockNo": "112200000001", "expireTime": "..." }]`。

---

## 2. 告警

### 2.1 告警分页

`GET /admin-api/member/dongle/alert/page` — 权限 `member:dongle:alert:query`

参数：`pageNo`、`pageSize`、`alertType`、`status`（0/1/2）、`lockNo`、`ownerMemberMobile`、
`beginTime`/`endTime`（lastTime 区间）、`severity`。

响应 `list[]`：

```json
{
  "id": 100,
  "dongleId": 1,
  "lockNo": "112200000001",
  "ownerMemberId": 1001,
  "ownerMemberMobile": "138****0000",
  "alertType": "REFRESH_OVERDUE",
  "alertTypeName": "续费后超期未刷新",
  "severity": 2,
  "detail": "商城期望到期 2027-12-17，锁内上报 2026-12-17，已超过 72 小时未确认",
  "occurCount": 3,
  "firstTime": "2026-12-18 10:00:00",
  "lastTime": "2026-12-20 10:00:00",
  "status": 0,
  "statusName": "待处理",
  "resolvedBy": null,
  "resolvedTime": null,
  "resolveRemark": "",
  "autoResolved": false
}
```

### 2.2 告警详情

`GET /admin-api/member/dongle/alert/get?id=100` — 权限 `member:dongle:alert:query`
（字段同上，另含 `dongle` 摘要/最近流水可按需返回）。

### 2.3 处理 / 忽略告警

`POST /admin-api/member/dongle/alert/handle` — 权限 `member:dongle:alert:handle`

```json
{ "id": 100, "action": "HANDLE", "remark": "已联系客户刷新" }
```

- `action`: `HANDLE`（已处理）/ `IGNORE`（已忽略）；`remark` 选填但建议必填。
- 只允许从 `status=0` 处理；写 `resolved_by`（当前管理员）、`resolved_time`、`resolve_remark`、
  `status`；已处理/已忽略记录后续不再被自动合并/覆盖。
- 响应：`{ "success": true }`

---

## 3. 交易侧管理端扩展（现有接口的最小改动）

### 3.1 代客下单支持加密狗

复用 `specs/017-agent-order/contracts/admin-api.md` 的结算/创建订单接口：

- `AdminAgentOrderSettlementReqVO` / `AdminAgentOrderCreateReqVO` 增加
  `maxlabelDongleId`（Long，选填；下单加密狗计划 SKU 时必填）。
- 服务端校验：该锁存在、状态正常、已绑定且 `owner_member_id` = 代客订单客户 `userId`；
  加密狗授权订单只能单独下单、数量=1；否则返回业务错误（见 §4）。
- 其余代客规则（不传券/积分、支付方式、禁止用户自助退款、代客售后）不变。
- 订单详情/列表返回 `maxlabelDongleId` 与锁号摘要；现有订单详情接口可附带 `dongleLockNo`。

### 3.2 商品计划管理

`MaxLabelSubscriptionPlan` 管理接口的 `scope` 枚举新增 `3 加密狗`（`scopeName=加密狗`），
创建/更新时允许并校验；列表筛选支持。

---

## 4. 业务错误码（新增到 `ErrorCodeConstants`）

| 错误 | 提示（示例，具体文案以常量定义为准） |
|---|---|
| 锁号格式/已存在 | 锁号格式不正确 / 锁号已存在 |
| 锁不存在 | 加密狗不存在 |
| 锁已停用/挂失 | 加密狗已停用 / 已挂失，不能操作 |
| 锁未绑定/非本人 | 加密狗未绑定客户 / 不属于当前客户 |
| 有效期非法 | 结束时间必须晚于开始时间 |
| 加密狗订单规则 | 加密狗授权订单需单独下单且数量为 1 / 缺少加密狗编号 |
| 退款不可回滚 | 仅支持回滚该锁最近一笔未退款授权 / 已退款 |
| 计划配置 | 计划类别不支持 |
| 告警已处理 | 告警已处理，不能重复操作 |
| Virbox 调用失败（内部记录） | 不直接暴露给 C 端；管理端返回失败原因（脱敏）可读 |
