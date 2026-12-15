package cn.iocoder.yudao.module.trade.service.price.calculator;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.product.api.subscriptionplan.ProductSubscriptionPlanApi;
import cn.iocoder.yudao.module.product.api.subscriptionplan.dto.ProductSubscriptionPlanRespDTO;
import cn.iocoder.yudao.module.promotion.enums.common.PromotionTypeEnum;
import cn.iocoder.yudao.module.trade.enums.order.TradeOrderTypeEnum;
import cn.iocoder.yudao.module.trade.service.price.bo.TradePriceCalculateReqBO;
import cn.iocoder.yudao.module.trade.service.price.bo.TradePriceCalculateRespBO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class TradeEnterpriseSeatPriceCalculatorTest {

    private static final Long ENTERPRISE_SKU = 517L;
    private static final Long PERSONAL_SKU = 514L;
    private static final Long NORMAL_SKU = 268L;

    @Mock
    private ProductSubscriptionPlanApi productSubscriptionPlanApi;
    @InjectMocks
    private TradeEnterpriseSeatPriceCalculator calculator;

    private ProductSubscriptionPlanRespDTO plan(Long skuId, Integer scope) {
        ProductSubscriptionPlanRespDTO plan = new ProductSubscriptionPlanRespDTO();
        plan.setSkuId(skuId);
        plan.setScope(scope);
        plan.setEnabled(true);
        return plan;
    }

    private TradePriceCalculateRespBO bo(Integer type, List<TradePriceCalculateRespBO.OrderItem> items) {
        TradePriceCalculateRespBO result = new TradePriceCalculateRespBO();
        result.setType(type);
        result.setPromotions(new ArrayList<>());
        result.setPrice(new TradePriceCalculateRespBO.Price());
        result.setItems(new ArrayList<>(items));
        // 与真实管道一致：buildCalculateResp 末尾会归集一次价格（把各字段初始化为 0）
        TradePriceCalculatorHelper.recountAllPrice(result);
        return result;
    }

    private TradePriceCalculateRespBO.OrderItem item(Long skuId, int count, boolean selected) {
        return new TradePriceCalculateRespBO.OrderItem()
                .setSkuId(skuId).setCount(count).setPrice(16000).setPayPrice(16000 * count)
                .setDiscountPrice(0).setDeliveryPrice(0).setCouponPrice(0)
                .setPointPrice(0).setVipPrice(0).setSelected(selected);
    }

    @Test
    void enterpriseFiveSeats_gets120Discount() {
        when(productSubscriptionPlanApi.getBySkuId(ENTERPRISE_SKU))
                .thenReturn(CommonResult.success(plan(ENTERPRISE_SKU, 2)));
        TradePriceCalculateRespBO result = bo(TradeOrderTypeEnum.NORMAL.getType(),
                List.of(item(ENTERPRISE_SKU, 5, true)));

        calculator.calculate(new TradePriceCalculateReqBO(), result);

        TradePriceCalculateRespBO.OrderItem row = result.getItems().get(0);
        assertEquals(12000, row.getDiscountPrice());
        assertEquals(68000, row.getPayPrice());
        assertEquals(80000, result.getPrice().getTotalPrice());
        assertEquals(12000, result.getPrice().getDiscountPrice());
        assertEquals(68000, result.getPrice().getPayPrice());
        assertEquals(1, result.getPromotions().size());
        assertEquals(PromotionTypeEnum.ENTERPRISE_SEAT.getType(), result.getPromotions().get(0).getType());
        assertEquals(12000, result.getPromotions().get(0).getDiscountPrice());
    }

    @Test
    void enterpriseTenSeats_gets320Discount() {
        when(productSubscriptionPlanApi.getBySkuId(ENTERPRISE_SKU))
                .thenReturn(CommonResult.success(plan(ENTERPRISE_SKU, 2)));
        TradePriceCalculateRespBO result = bo(TradeOrderTypeEnum.NORMAL.getType(),
                List.of(item(ENTERPRISE_SKU, 10, true)));

        calculator.calculate(new TradePriceCalculateReqBO(), result);

        assertEquals(32000, result.getItems().get(0).getDiscountPrice());
        assertEquals(128000, result.getPrice().getPayPrice());
        assertEquals(160000, result.getPrice().getTotalPrice());
    }

    @Test
    void enterpriseSixSeats_gets120Discount() {
        when(productSubscriptionPlanApi.getBySkuId(ENTERPRISE_SKU))
                .thenReturn(CommonResult.success(plan(ENTERPRISE_SKU, 2)));
        TradePriceCalculateRespBO result = bo(TradeOrderTypeEnum.NORMAL.getType(),
                List.of(item(ENTERPRISE_SKU, 6, true)));

        calculator.calculate(new TradePriceCalculateReqBO(), result);

        assertEquals(12000, result.getItems().get(0).getDiscountPrice());
        assertEquals(84000, result.getPrice().getPayPrice());
    }

    @Test
    void personalPlanOrUnknownSku_getsNoDiscount() {
        ProductSubscriptionPlanRespDTO none = null;
        when(productSubscriptionPlanApi.getBySkuId(PERSONAL_SKU))
                .thenReturn(CommonResult.success(plan(PERSONAL_SKU, 1)));
        when(productSubscriptionPlanApi.getBySkuId(NORMAL_SKU))
                .thenReturn(CommonResult.success(none));
        TradePriceCalculateRespBO result = bo(TradeOrderTypeEnum.NORMAL.getType(),
                List.of(item(PERSONAL_SKU, 5, true), item(NORMAL_SKU, 5, true)));

        calculator.calculate(new TradePriceCalculateReqBO(), result);

        assertEquals(0, result.getPrice().getDiscountPrice());
        assertTrue(result.getPromotions().isEmpty());
        assertEquals(0, result.getItems().get(0).getDiscountPrice());
    }

    @Test
    void unselectedEnterpriseItem_getsNoDiscount() {
        TradePriceCalculateRespBO result = bo(TradeOrderTypeEnum.NORMAL.getType(),
                List.of(item(ENTERPRISE_SKU, 5, false)));

        calculator.calculate(new TradePriceCalculateReqBO(), result);

        assertEquals(0, result.getPrice().getDiscountPrice());
        assertTrue(result.getPromotions().isEmpty());
    }

    @Test
    void nonNormalOrder_getsNoDiscount() {
        TradePriceCalculateRespBO result = bo(TradeOrderTypeEnum.SECKILL.getType(),
                List.of(item(ENTERPRISE_SKU, 5, true)));

        calculator.calculate(new TradePriceCalculateReqBO(), result);

        assertEquals(0, result.getPrice().getDiscountPrice());
        assertNull(result.getPromotions().stream().findFirst().orElse(null));
    }

}
