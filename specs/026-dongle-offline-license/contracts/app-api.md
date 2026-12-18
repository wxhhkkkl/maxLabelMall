# C 端 API 契约：我的加密狗、续费下单与桌面端上报（`/app-api`）

所有接口返回 yudao `CommonResult<T>`。除标注 `@PermitAll` 外均需 C 端会员登录态
（`Authorization: Bearer <token>`），且只能访问当前登录会员自己的锁与订单。

---

## 1. 我的加密狗（需登录）

### 1.1 我的锁列表

`GET /app-api/member/dongle/list`

响应 `data` 为数组（当前会员绑定且未删除的锁；按到期时间升序、空到期在前）：

```json
[
  {
    "id": 1,
    "lockNo": "112200000001",
    "status": 0,
    "statusName": "正常",
    "startTime": "2026-12-17 00:00:00",
    "expireTime": "2027-12-18 00:00:00",
    "expireDate": "2027-12-17",
    "remainingDays": 365,
    "expiringSoon": false,
    "expired": false,
    "authorized": true,
    "refreshPending": false,
    "lastRefreshTime": "2026-12-17 11:30:00",
    "syncStatus": 1,
    "renewable": true,
    "notice": ""
  }
]
```

字段口径：

| 字段 | 说明 |
|---|---|
| `lockNo` | 锁号（外壳编号）；客户需与锁外壳镭雕核对 |
| `status` / `statusName` | 0 正常 / 1 停用 / 2 挂失 |
| `expireTime` / `expireDate` | 排他时间 / 展示用最后有效日（服务端计算） |
| `remainingDays` | 未过期按自然日向上取整；已过期 ≤ 0；未授权为 null |
| `expiringSoon` | 未过期且剩余天数 ≤ 配置提醒天数（默认 30） |
| `expired` | 已授权且 `expireTime <= now` |
| `authorized` | 是否存在有效授权记录/到期时间；未授权 false |
| `refreshPending` | 最近一笔订单续费/调整已下发且锁尚未上报确认最新到期时间 |
| `renewable` | 状态正常 && 已绑定（当前会员可见即已绑定）&& 非停用/挂失 |
| `notice` | 服务端可下发提示（如停用/未授权/需刷新），空字符串表示无；前端不可自行编造业务原因 |

空列表表示当前会员没有绑定锁；前端提示联系管理员/客服登记绑定，不提供自助绑定入口。

### 1.2 我的锁详情（含流水与指引提示）

`GET /app-api/member/dongle/get?id=1`

- 校验 `id` 属于当前登录会员，否则返回业务错误/404 语义（不泄露他人锁是否存在）。
- 响应在列表项基础上增加：
  - `refreshGuidance`: 服务端配置的刷新指引（含 Virbox 用户工具下载地址
    `https://lm.virbox.com/tools.html`；步骤文案由配置下发，前端不写死业务事实）；
  - `recentLicenses`: 最近授权流水摘要（最多 10 条）：`action`、`actionName`、`startTime`、
    `endTime`、`createTime`、`remark`（订单号可脱敏/展示）；
  - `recentOrders`: 最近加密狗授权订单摘要（订单号、金额、时间、状态），可选。

### 1.3 加密狗授权周期（续费选项）

`GET /app-api/product/subscription-plan/dongle/list`

- 需登录（也可允许未登录只展示？本需求购买需登录，故要求登录；未登录返回 401）。
- 返回启用中的加密狗计划（scope=3），按 `sort` 排序；价格取 SKU 售价，由服务端返回，
  前端不自行计算/写死周期：

```json
[
  {
    "id": 7,
    "planId": 7,
    "spuId": 931,
    "skuId": 518,
    "name": "加密狗授权 12 个月",
    "spuName": "MaxLabel 加密狗授权",
    "periodMonths": 12,
    "price": 100000,
    "priceYuan": "1000.00",
    "enabled": true,
    "sort": 1
  }
]
```

> 字段命名沿用现有 `AppMaxLabelSubscriptionPlanRespVO` 风格；`price` 单位为分，
> `priceYuan` 为展示字符串（如既有接口不返回 priceYuan，则前端按分格式化，不自行计算价格规则）。

---

## 2. 结算与下单扩展（复用现有交易接口）

### 2.1 结算预览

现有 `GET /app-api/trade/order/settlement`（`AppTradeOrderSettlementReqVO`）新增参数：

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `maxlabelDongleId` | Long | 下单加密狗计划 SKU 时必填 | 本次续费关联的锁 |

- 校验：登录会员存在该锁、锁绑定当前会员、状态正常；订单项只能含 1 个加密狗 SKU 且数量=1，
  不得与其它商品混单；否则返回业务错误。
- 价格/优惠/金额计算沿用现有管道（加密狗商品不参与企业席位优惠等）；响应结构不变。

### 2.2 创建订单

现有 `POST /app-api/trade/order/create`（`AppTradeOrderCreateReqVO`，继承结算参数）新增
`maxlabelDongleId`：

- 同上校验；创建订单时快照 `trade_order.maxlabel_dongle_id`。
- 订单配送方式为虚拟商品（纯虚拟单，免收货地址），支付成功后订单直接置「已完成」。
- 返回结构不变（订单 id / 支付参数等沿用现有）。

错误码（新增，示例）：锁不存在/非本人/已停用/已挂失/未绑定、加密狗订单需单独下单且数量为 1、
缺少加密狗编号。

### 2.3 订单详情 / 列表字段

`GET /app-api/trade/order/get-detail`、`/page` 响应增加（或通过已有字段透出）：

- `maxlabelDongleId`：关联锁编号（其他订单为 null）
- `dongleLockNo`：锁号（快照/关联，可能为 null）
- 加密狗授权订单在订单详情中展示刷新指引（复用 §1.2 的 `refreshGuidance` 或前端按订单
  类型展示服务端下发文案）。

### 2.4 退款/售后守卫

现有 `POST /app-api/trade/after-sale/create` 等用户端售后入口对 `maxlabel_dongle_id` 非空的
订单 MUST 拒绝并返回可理解提示（与个人订阅/企业授权订单同口径）；订单详情不显示申请退款/
售后入口（沿用现有前端判断，新增加密狗订单条件）。

---

## 3. 桌面端上报接口（`@PermitAll`）

### 3.1 上报锁状态

`POST /app-api/member/dongle/report`

- 无需登录令牌也可调用；如果携带有效 token，服务端从令牌取 `memberId`（不信任请求体中的
  会员 id）；令牌无效时按未登录处理（不报 401，除非 token 存在且格式错误？约定：
  接口 `@PermitAll`，`SecurityFrameworkUtils.getLoginUserId()` 为空则 null）。
- 请求体：

```json
{
  "lockNo": "112200000001",
  "licenseValid": true,
  "licenseExpireTime": "2027-12-18 00:00:00",
  "appVersion": "1.4.7",
  "reportTime": "2026-12-17 12:00:00"
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `lockNo` | string | 是 | 外壳编号（服务端规范化后匹配） |
| `licenseValid` | boolean | 是 | 桌面端厂商 SDK 校验结果 |
| `licenseExpireTime` | number | 否 | 锁内可读到期时间（epoch 毫秒；读不到为空） |
| `appVersion` | string | 是 | 桌面端版本号 |
| `reportTime` | number | 否 | 客户端时间（yudao LocalDateTime 统一为 epoch 毫秒）；告警判断一律使用服务器时间，客户端时间仅记录 |
| `memberId` | - | - | 不接受请求体传入；以登录令牌为准 |

- 服务端行为：
  1. 规范化 `lockNo`，按档案匹配；更新 `last_report_time/valid/expire_time/app_version/member_id`；
  2. 未登记 → 记录/合并 `UNKNOWN_DONGLE` 告警，响应 `status=UNKNOWN`；
  3. 已登记且状态非正常（停用/挂失）→ `DISABLED_DONGLE_USED` 告警，响应 `deny=true`；
  4. 正常且有效 → 比对到期时间/绑定会员/续期后超时未刷新，生成相应告警；若上报到期时间
     与商城一致则更新 `last_refresh_time` 并按规则自动收敛 `REFRESH_OVERDUE`（不覆盖人工已处理）；
  5. 未登录上报（无 token）不触发 `MULTI_ACCOUNT`；有 token 且会员 ≠ 绑定会员时触发
     `MULTI_ACCOUNT`；窗口内多个不同登录会员也触发合并告警。
- 响应：

```json
{
  "status": "OK",                 // OK | UNKNOWN | DISABLED | EXPIRED | MISMATCH
  "deny": false,                  // true 时桌面端在线按无效处理
  "expectedExpireTime": "2027-12-18 00:00:00",
  "refreshRequired": false,
  "message": ""                   // 服务端可下发的提示（脱敏、可空）
}
```

- 频控：同一 IP/锁号轻量限流（可配置，默认宽松），异常不返回敏感信息。
- 不做登录校验错误页；请求过大/字段非法按 yudao 校验返回 400。

---

## 4. 兼容性与安全

- C 端所有 `/app-api/member/dongle/*`（除 `report`）必须登录；按当前会员过滤，
  按 id 查他人锁返回业务错误且不返回数据。
- 不透出绑定会员手机号等隐私给未授权方；响应中不包含 Virbox 密钥/配置。
- 现有会员订阅接口 `/app-api/member/subscription/get` 行为不变：加密狗不改变会员 edition。
