# 研究与决策（025 企业版席位价格阶梯优惠）

**Date**: 2026-12-15

## R1 不拆套餐 SKU，改用「SKU 原价 + 服务端席位折扣」

**Decision**: 企业版仍是一个按席位 SKU（¥160/席/年），下单时由贸易价格计算器按席位数
计算优惠；不新增 5 席/10 席套餐 SKU、不加 `seats` 列。

**Rationale**:

- 所有者公式是「原价 × N − 阶梯优惠」，天然属于价格计算，而不是商品定义；
- 拆套餐 SKU 会引入「超过 5 席怎么组合」「订单项数量与席位数不一致」「多订单项折算」等复杂度；
- 计算器方式下，订单项数量仍等于购买后的总席位数，Q75 校验、Q78 折算、发放与退款逻辑**一行都不用改**。

**Alternatives considered**:

- 固定套餐 SKU（5 席 / 10 席）+ 按席位 SKU 组合：需拆订单项并重做跨项折算，否。
- 优惠券/满减送配置：需要客户领券且不是自动价格，否。

## R2 价格公式只保留一处实现

**Decision**: 在 trade-server 定义纯函数 `EnterpriseSeatPricing`：

```java
totalPrice(N, unitPrice) =
    N < 5      : unitPrice * N
    5 <= N < 10: 68000 + (N - 5) * unitPrice
    N >= 10    : 128000 + (N - 10) * unitPrice
discountPrice(N, unitPrice) = max(0, unitPrice * N - totalPrice(N, unitPrice))
```

- 单位原价来自 SKU 当前售价（不写死在前端）；
- 套餐价 68000 / 128000 分写死为常量（所有者口径）；
- 折扣计算器与预览接口都调用它，避免两套公式。

## R3 预览接口放贸易模块

**Decision**: 在 `AppTradeOrderController` 增加
`GET /app-api/trade/order/enterprise-seat-price?skuId=&seats=`，返回
`{ skuId, seats, unitPrice, originalPrice, discountPrice, payPrice, ruleTip }`。

**Rationale**: 与价格计算器同模块，直接复用 `EnterpriseSeatPricing`；前端不实现价格规则；
需要登录（与企业授权页一致）；非企业版计划返回 0 优惠。

## R4 折扣计入「促销优惠」

**Decision**: 复用 `orderItem.discountPrice` 与 `price.discountPrice`（页面显示「促销优惠」），
并通过 `addPromotion` 写入营销明细；`PromotionTypeEnum` 新增 `ENTERPRISE_SEAT(9, "企业席位优惠")`。

**Rationale**: 结算页/订单详情已展示「促销优惠」，无需新增字段或改订单结构；
退款与支付金额都基于 `payPrice`，自动按优惠后金额处理。

## R5 续费体验

**Decision**: 企业中心套餐卡片在已有席位时按钮文案改为「续费 / 调整席位」并带 `renew=1`；
授权批次行「续费」保持原样；企业授权页预填当前有效席位数（既有行为），
接入服务端预览实时显示原价、优惠、应付与规则说明。

## R6 上线配置

**Decision**: `054-enterprise-seat-pricing.sql` 把企业 SKU（SPU 931 / SKU 517，或按企业计划定位）
售价与市场价更新为 16000 分，并同步 SPU 价格；脚本附原价回滚注释。

## R7 测试

- 纯函数：1~12 席逐项断言，含 5/9/10 边界与负数保护；
- 计算器：企业 SKU 5/10 席产生正确优惠与促销明细；个人 SKU、未选中项、非企业 SKU 不优惠；
- 预览接口：企业 SKU 返回正确四值 + 规则说明；非企业 SKU 优惠为 0；席位数 < 1 被拒；
- 门面站：API 路径/参数；授权页按预览显示原价/优惠/应付；错价或失败提示；续费预填。
