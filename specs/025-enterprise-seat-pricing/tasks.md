---
description: "Task list for 025 企业版席位价格阶梯优惠"
---

# Tasks: 企业版席位价格阶梯优惠

**Input**: Design documents from `specs/025-enterprise-seat-pricing/`
**Tests**: 宪法原则 I → 每条行为先写失败测试。

## Phase 1: 基础

- [X] T001 新增 `yudao-cloud/sql/mysql/054-enterprise-seat-pricing.sql`：把企业 SKU/SPU 价格配置为 16000 分，附回滚注释。
- [X] T002 在 `yudao-cloud/yudao-module-mall/yudao-module-promotion-api/.../PromotionTypeEnum.java` 增加 `ENTERPRISE_SEAT(9, "企业席位优惠")`；在 `TradePriceCalculator.java` 增加 `ORDER_ENTERPRISE_SEAT = 15`。
- [X] T003 [P] 写 `.../service/price/EnterpriseSeatPricingTest.java`：1~12 席逐项断言、5/9/10 边界、优惠下限为 0。先失败。

## Phase 2: 公式与计算器

- [X] T004 新增 `.../service/price/EnterpriseSeatPricing.java`（唯一公式 + ruleTip），使 T003 通过。
- [X] T005 [P] 写 `.../service/price/calculator/TradeEnterpriseSeatPriceCalculatorTest.java`：企业 SKU 5/10/6 席优惠、promotion 明细；个人 SKU / 非企业 SKU / 未选中项不优惠。先失败。
- [X] T006 新增 `.../service/price/calculator/TradeEnterpriseSeatPriceCalculator.java`（识别启用中的企业计划、合计席位、分摊优惠、写入促销明细），使 T005 通过。

## Phase 3: 预览接口

- [X] T007 [P] 写 `.../controller/app/order/AppTradeOrderControllerEnterprisePriceTest.java`：企业 SKU 返回四值与 ruleTip；非企业 SKU 优惠为 0；SKU 不存在报错。先失败。
- [X] T008 新增 `.../controller/app/order/vo/AppEnterpriseSeatPriceRespVO.java`，在 `AppTradeOrderController` 增加 `GET /trade/order/enterprise-seat-price`，使 T007 通过。

## Phase 4: 门面站

- [X] T009 [P] 在 `storefront/src/api/enterprisePlan.spec.ts` 增加预览 API 路径/参数断言。先失败。
- [X] T010 在 `storefront/src/api/enterprisePlan.ts` 新增 `getEnterpriseSeatPrice` 与类型，使 T009 通过。
- [X] T011 [P] 在 `storefront/src/views/EnterprisePlanView.spec.ts` 增加断言：按预览接口显示原价/优惠/应付；5 席 ¥680；预览失败有错误。先失败。
- [X] T012 修改 `storefront/src/views/EnterprisePlanView.vue`：调用预览（席位数变化时刷新）、展示优惠与规则说明、移除前端自行算价；更新续费文案。
- [X] T013 [P] 在 `storefront/src/views/EnterpriseCenterView.spec.ts` 增加续费/调整席位按钮断言。
- [X] T014 修改 `storefront/src/views/EnterpriseCenterView.vue`：已有席位时按钮显示「续费 / 调整席位」并带 `renew=1`。

## Phase 5: 收尾

- [X] T015 运行后端相关测试（`-am`，含 `-Dsurefire.failIfNoSpecifiedTests=false`）与门面站相关 Vitest。
- [X] T016 更新 `CLAUDE.md` 索引与 `specs/025-enterprise-seat-pricing` 文档；标记任务完成。
- [ ] T017 按 quickstart 手工核对（待发版后执行；不得自动发版）。
