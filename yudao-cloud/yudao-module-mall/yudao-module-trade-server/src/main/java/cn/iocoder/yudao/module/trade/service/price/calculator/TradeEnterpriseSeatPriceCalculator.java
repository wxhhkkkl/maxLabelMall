package cn.iocoder.yudao.module.trade.service.price.calculator;

import cn.hutool.core.util.ObjectUtil;
import cn.iocoder.yudao.module.product.api.subscriptionplan.ProductSubscriptionPlanApi;
import cn.iocoder.yudao.module.product.api.subscriptionplan.dto.ProductSubscriptionPlanRespDTO;
import cn.iocoder.yudao.module.product.enums.subscriptionplan.MaxLabelSubscriptionScopeEnum;
import cn.iocoder.yudao.module.promotion.enums.common.PromotionTypeEnum;
import cn.iocoder.yudao.module.trade.enums.order.TradeOrderTypeEnum;
import cn.iocoder.yudao.module.trade.service.price.EnterpriseSeatPricing;
import cn.iocoder.yudao.module.trade.service.price.bo.TradePriceCalculateReqBO;
import cn.iocoder.yudao.module.trade.service.price.bo.TradePriceCalculateRespBO;
import jakarta.annotation.Resource;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 企业版席位价格阶梯优惠的计算器（025 / Q177）
 *
 * <p>把企业版授权商品（启用中的企业计划 SKU）的订单项按总席位数计算优惠，
 * 写入订单项/订单的 discountPrice（「促销优惠」）并记录营销明细。
 *
 * <p>只作用于普通订单；非企业版商品、未选中的订单项不参与。
 */
@Component
@Order(TradePriceCalculator.ORDER_ENTERPRISE_SEAT)
public class TradeEnterpriseSeatPriceCalculator implements TradePriceCalculator {

    /** 营销明细编号用固定 0（非活动来源） */
    private static final Long PROMOTION_ID = 0L;

    @Resource
    private ProductSubscriptionPlanApi productSubscriptionPlanApi;

    @Override
    public void calculate(TradePriceCalculateReqBO param, TradePriceCalculateRespBO result) {
        if (ObjectUtil.notEqual(result.getType(), TradeOrderTypeEnum.NORMAL.getType())) {
            return;
        }
        // 1. 找出企业版授权商品的订单项
        List<TradePriceCalculateRespBO.OrderItem> enterpriseItems = new ArrayList<>();
        Map<Long, Boolean> enterpriseCache = new HashMap<>();
        for (TradePriceCalculateRespBO.OrderItem item : result.getItems()) {
            if (!Boolean.TRUE.equals(item.getSelected())) {
                continue;
            }
            if (isEnterprisePlan(item.getSkuId(), enterpriseCache)) {
                enterpriseItems.add(item);
            }
        }
        if (enterpriseItems.isEmpty()) {
            return;
        }

        // 2. 总席位数 = 企业版订单项数量之和；原价取 SKU 单价（当前只有一个企业版 SKU）
        int seats = enterpriseItems.stream()
                .mapToInt(item -> item.getCount() == null ? 0 : item.getCount())
                .sum();
        int unitPrice = enterpriseItems.get(0).getPrice() == null ? 0 : enterpriseItems.get(0).getPrice();
        int discountPrice = EnterpriseSeatPricing.discountPrice(seats, unitPrice);
        if (discountPrice <= 0) {
            return;
        }

        // 3. 分摊优惠并更新订单项/订单金额
        List<Integer> shares = TradePriceCalculatorHelper.dividePrice(enterpriseItems, discountPrice);
        TradePriceCalculatorHelper.addPromotion(result, enterpriseItems, PROMOTION_ID,
                "企业版席位优惠", PromotionTypeEnum.ENTERPRISE_SEAT.getType(),
                "已省 " + TradePriceCalculatorHelper.formatPrice(discountPrice) + " 元", shares);
        for (int i = 0; i < enterpriseItems.size(); i++) {
            TradePriceCalculateRespBO.OrderItem item = enterpriseItems.get(i);
            int current = item.getDiscountPrice() == null ? 0 : item.getDiscountPrice();
            item.setDiscountPrice(current + shares.get(i));
            TradePriceCalculatorHelper.recountPayPrice(item);
        }
        TradePriceCalculatorHelper.recountAllPrice(result);
    }

    private boolean isEnterprisePlan(Long skuId, Map<Long, Boolean> cache) {
        return cache.computeIfAbsent(skuId, id -> {
            ProductSubscriptionPlanRespDTO plan = productSubscriptionPlanApi.getBySkuId(id).getCheckedData();
            return plan != null && Boolean.TRUE.equals(plan.getEnabled())
                    && MaxLabelSubscriptionScopeEnum.ENTERPRISE.getScope().equals(plan.getScope());
        });
    }

}
