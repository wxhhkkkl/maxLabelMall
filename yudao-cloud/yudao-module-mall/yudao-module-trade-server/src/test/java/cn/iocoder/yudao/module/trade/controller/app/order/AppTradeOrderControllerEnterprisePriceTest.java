package cn.iocoder.yudao.module.trade.controller.app.order;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.product.api.sku.ProductSkuApi;
import cn.iocoder.yudao.module.product.api.sku.dto.ProductSkuRespDTO;
import cn.iocoder.yudao.module.product.api.subscriptionplan.ProductSubscriptionPlanApi;
import cn.iocoder.yudao.module.product.api.subscriptionplan.dto.ProductSubscriptionPlanRespDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AppTradeOrderControllerEnterprisePriceTest {

    @Mock
    private ProductSkuApi productSkuApi;
    @Mock
    private ProductSubscriptionPlanApi productSubscriptionPlanApi;
    @InjectMocks
    private AppTradeOrderController controller;

    private ProductSkuRespDTO sku(int price) {
        ProductSkuRespDTO sku = new ProductSkuRespDTO();
        sku.setId(517L);
        sku.setPrice(price);
        return sku;
    }

    private ProductSubscriptionPlanRespDTO plan(Integer scope) {
        ProductSubscriptionPlanRespDTO plan = new ProductSubscriptionPlanRespDTO();
        plan.setSkuId(517L);
        plan.setScope(scope);
        plan.setEnabled(true);
        return plan;
    }

    @Test
    void enterpriseSku_returnsTierPrice() {
        when(productSkuApi.getSku(517L)).thenReturn(CommonResult.success(sku(16000)));
        when(productSubscriptionPlanApi.getBySkuId(517L)).thenReturn(CommonResult.success(plan(2)));

        var resp = controller.getEnterpriseSeatPrice(517L, 6).getData();
        assertEquals(517L, resp.getSkuId());
        assertEquals(6, resp.getSeats());
        assertEquals(16000, resp.getUnitPrice());
        assertEquals(96000, resp.getOriginalPrice());
        assertEquals(12000, resp.getDiscountPrice());
        assertEquals(84000, resp.getPayPrice());
        assertEquals("5 席 ¥680/年、10 席 ¥1280/年；其他席位数按 ¥160/席/年", resp.getRuleTip());
    }

    @Test
    void nonEnterpriseSku_hasNoDiscount() {
        when(productSkuApi.getSku(517L)).thenReturn(CommonResult.success(sku(16000)));
        when(productSubscriptionPlanApi.getBySkuId(517L)).thenReturn(CommonResult.success(plan(1)));

        var resp = controller.getEnterpriseSeatPrice(517L, 5).getData();
        assertEquals(0, resp.getDiscountPrice());
        assertEquals(80000, resp.getPayPrice());
        assertEquals("", resp.getRuleTip());
    }

    @Test
    void missingSku_throws() {
        ProductSkuRespDTO none = null;
        when(productSkuApi.getSku(404L)).thenReturn(CommonResult.success(none));
        assertThrows(ServiceException.class, () -> controller.getEnterpriseSeatPrice(404L, 5));
    }

    @Test
    void invalidSeats_throws() {
        assertThrows(ServiceException.class, () -> controller.getEnterpriseSeatPrice(517L, 0));
    }

}
