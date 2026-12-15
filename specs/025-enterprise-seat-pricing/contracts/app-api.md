# C 端接口契约（025 企业版席位价格阶梯优惠）

> 前缀：**只走 `/app-api`**（宪法）。统一响应 `{ code, data, msg }`。

---

## 1. `GET /app-api/trade/order/enterprise-seat-price` —— 企业席位价格预览

**权限**：需登录（与企业授权页一致）。

**查询参数**：

| 参数 | 必填 | 说明 |
|---|---|---|
| `skuId` | 是 | 企业版授权商品 SKU |
| `seats` | 是 | 购买后的总席位数，必须 ≥ 1 |

**响应**：

```jsonc
{
  "code": 0,
  "data": {
    "skuId": 517,
    "seats": 6,
    "unitPrice": 16000,        // SKU 当前售价（分）= ¥160
    "originalPrice": 96000,    // 原价合计 = unitPrice × seats
    "discountPrice": 12000,    // 席位优惠
    "payPrice": 84000,         // 应付 = 原价 - 优惠
    "ruleTip": "5 席 ¥680/年、10 席 ¥1280/年；其他席位数按 ¥160/席/年"
  },
  "msg": ""
}
```

**行为**：

- 企业版 SKU：按 `EnterpriseSeatPricing` 计算
  `N<5 → 160N`；`5≤N<10 → 680+(N−5)×160`；`N≥10 → 1280+(N−10)×160`（价格单位均为分，原价取 SKU 售价）；
- 非企业版计划或未启用计划：`discountPrice = 0`，`payPrice = originalPrice`，`ruleTip = ""`；
- `seats < 1`：参数校验失败（提示席位数必须大于 0）；
- 不存在的 SKU：返回 SKU 不存在错误。

---

## 2. 结算/下单

- 不新增接口；`GET /trade/order/settlement` 与 `POST /trade/order/create` 的价格计算器链
  已包含企业席位优惠，返回 `price.discountPrice`（页面「促销优惠」）与 `price.payPrice`。
- 前端 MUST NOT 自行计算最终价格；授权页用预览接口、结算页用结算接口。
