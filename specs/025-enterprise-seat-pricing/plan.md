# Implementation Plan: 企业版席位价格阶梯优惠

**Branch**: `025-enterprise-seat-pricing` | **Date**: 2026-12-15 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/025-enterprise-seat-pricing/spec.md`

## Summary

企业版仍为**一个按席位 SKU**（不拆套餐 SKU），在原价 ¥160/席/年的基础上，
服务端按购买后的总席位数 N 自动计算阶梯优惠：

- N < 5：160 × N
- 5 ≤ N < 10：680 + (N − 5) × 160
- N ≥ 10：1280 + (N − 10) × 160

技术路径：

1. 贸易价格计算链新增一个计算器，把席位优惠写入订单项/订单的「促销优惠」，
   结算与下单共用同一结果；
2. 新增价格预览接口，供门面站企业授权页实时展示原价 / 优惠 / 应付；
3. 门面站企业授权页接入预览，续费入口沿用「预填当前席位数」；
4. 通过配置脚本把企业 SKU 售价设为 ¥160；
5. Q75/Q78 发放与折算逻辑、订单/支付/授权结构**一律不动**。

## Technical Context

**Language/Version**: Java 25（`yudao-cloud`）；Vue 3.5 + TypeScript（storefront）

**Storage**: MySQL 8.0（仅数据配置：企业 SKU 售价改为 16000 分）；无表结构变更

**Testing**: JUnit 5（纯函数公式 + 计算器单测 + Controller 单测）；Vitest（门面站 API 与页面）

## Constitution Check

| 原则 | 检查 | 结论 |
|---|---|---|
| I. 测试先行 | 公式表、计算器、预览接口、页面展示均先写失败测试 | ✅ |
| II. 先澄清 | Q177 已由所有者确认（含 9 席/10 席倒挂知悉） | ✅ |
| III. 复用既有能力 | 复用价格计算器管道、`dividePrice`、`addPromotion`、既有企业计划接口与续费预填逻辑 | ✅ |
| IV. 最小改动 | 只加一个计算器、一个预览接口、页面价格展示与配置脚本；不改发放/折算/订单状态 | ✅ |
| V. 增量可验证 | SC-237~241 均可由单测与手工清单验证 | ✅ |
| 技术栈约束 | 仅 MySQL；C 端只走 `/app-api`；无新依赖 | ✅ |
| VI. 发版确认 | 实现与本地验证完成后停下，SQL/后端/门面站发布待所有者确认 | ✅ |

**Complexity Tracking**: 无违规。

## Project Structure

```text
yudao-cloud/
├── sql/mysql/054-enterprise-seat-pricing.sql          # 配置企业 SKU 售价 ¥160/席/年
├── yudao-module-mall/
│   ├── yudao-module-promotion-api/.../PromotionTypeEnum.java   # 新增 ENTERPRISE_SEAT(9)
│   └── yudao-module-trade-server/src/main/java/cn/iocoder/yudao/module/trade/
│       ├── service/price/EnterpriseSeatPricing.java            # 新增：唯一公式
│       ├── service/price/calculator/TradePriceCalculator.java  # ORDER_ENTERPRISE_SEAT = 15
│       ├── service/price/calculator/TradeEnterpriseSeatPriceCalculator.java  # 新增
│       ├── controller/app/order/AppTradeOrderController.java   # 新增预览接口
│       └── controller/app/order/vo/AppEnterpriseSeatPriceRespVO.java          # 新增
│       └── src/test/java/.../
│           ├── service/price/EnterpriseSeatPricingTest.java
│           ├── service/price/calculator/TradeEnterpriseSeatPriceCalculatorTest.java
│           └── controller/app/order/AppTradeOrderControllerEnterprisePriceTest.java
└── storefront/
    ├── src/api/enterprisePlan.ts / .spec.ts                    # 预览 API
    └── src/views/EnterprisePlanView.vue / .spec.ts             # 实时价格展示
    └── src/views/EnterpriseCenterView.vue / .spec.ts           # 续费按钮文案与 renew 参数
```

## 价格计算顺序

- 新增 `TradePriceCalculator.ORDER_ENTERPRISE_SEAT = 15`：
  在限时折扣（10）之后、满减送（20）/优惠券（30）之前；
- 计算器先按 SKU 找到启用中的**企业版计划**商品项，合计席位数 N，
  取订单项单价（SKU 售价）计算优惠额，用 `dividePrice` 分摊到企业版订单项，
  累加到 `discountPrice` 并 `recountPayPrice` / `recountAllPrice`；
- 同时通过 `addPromotion` 写入一条「企业版席位优惠」明细；
- 优惠 <= 0 时不产生明细。

## 上线顺序与回滚

1. 执行 `054-enterprise-seat-pricing.sql`（把企业 SKU 售价配成 ¥160/席/年）；
2. 发布后端；
3. 发布门面站；
4. 管理端不变。

回滚：三端回退 + 把企业 SKU 售价改回原值（脚本回滚段附原价 ¥1380）。
无数据库结构回滚。
