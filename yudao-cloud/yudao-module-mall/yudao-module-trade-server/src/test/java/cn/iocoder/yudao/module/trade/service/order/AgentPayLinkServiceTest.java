package cn.iocoder.yudao.module.trade.service.order;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderSubmitReqDTO;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderSubmitRespDTO;
import cn.iocoder.yudao.module.system.api.social.SocialUserApi;
import cn.iocoder.yudao.module.system.api.social.dto.SocialUserRespDTO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkSubmitRespVO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderItemDO;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderItemMapper;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderMapper;
import cn.iocoder.yudao.module.trade.framework.order.config.TradeOrderProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.module.trade.enums.ErrorCodeConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@link AgentPayLinkServiceImpl} 单元测试（051）
 */
public class AgentPayLinkServiceTest extends BaseMockitoUnitTest {

    @InjectMocks
    private AgentPayLinkServiceImpl agentPayLinkService;

    @Mock
    private TradeOrderMapper tradeOrderMapper;
    @Mock
    private TradeOrderItemMapper tradeOrderItemMapper;
    @Mock
    private TradeOrderQueryService tradeOrderQueryService;
    @Mock
    private TradeOrderUpdateService tradeOrderUpdateService;
    @Mock
    private PayOrderApi payOrderApi;
    @Mock
    private SocialUserApi socialUserApi;
    @Mock
    private TradeOrderProperties tradeOrderProperties;

    @Test
    void createPayLinkStoresRandomTokenAndBuildsUrl() {
        when(tradeOrderProperties.getAgentPayLinkBaseUrl()).thenReturn("https://mall.example.com/");
        TradeOrderDO order = TradeOrderDO.builder().id(1L).build();

        String url = agentPayLinkService.createPayLink(order);

        ArgumentCaptor<TradeOrderDO> captor = ArgumentCaptor.forClass(TradeOrderDO.class);
        verify(tradeOrderMapper).updateById(captor.capture());
        String token = captor.getValue().getAgentPayToken();
        assertNotNull(token);
        assertEquals(32, token.length());
        assertEquals("https://mall.example.com/agent-pay?token=" + token, url);
        assertEquals(token, order.getAgentPayToken());
    }

    @Test
    void getPayLinkOrderRejectsUnknownToken() {
        when(tradeOrderMapper.selectByAgentPayToken("bad")).thenReturn(null);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> agentPayLinkService.getPayLinkOrder("bad", false));
        assertEquals(AGENT_ORDER_PAY_LINK_INVALID.getCode(), exception.getCode());
    }

    @Test
    void getPayLinkOrderRejectsSelfOrder() {
        when(tradeOrderMapper.selectByAgentPayToken("t")).thenReturn(
                TradeOrderDO.builder().id(1L).agentUserId(null).build());

        ServiceException exception = assertThrows(ServiceException.class,
                () -> agentPayLinkService.getPayLinkOrder("t", false));
        assertEquals(AGENT_ORDER_PAY_LINK_INVALID.getCode(), exception.getCode());
    }

    @Test
    void getPayLinkOrderReturnsItemsAndExpireTime() {
        LocalDateTime createTime = LocalDateTime.now().minusHours(1);
        when(tradeOrderProperties.getPayExpireTime()).thenReturn(Duration.ofHours(24));
        TradeOrderDO order = TradeOrderDO.builder().id(1L).agentUserId(9L).no("O1")
                .payPrice(2600).status(0).payStatus(false).build();
        order.setCreateTime(createTime);
        when(tradeOrderMapper.selectByAgentPayToken("t")).thenReturn(order);
        TradeOrderItemDO item = new TradeOrderItemDO();
        item.setSpuName("标签纸");
        item.setCount(2);
        item.setPayPrice(2000);
        item.setProperties(List.of(property("颜色", "红色"), property("尺寸", "大")));
        when(tradeOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(item));

        AppAgentPayLinkRespVO resp = agentPayLinkService.getPayLinkOrder("t", false);

        assertEquals("O1", resp.getOrderNo());
        assertEquals(2600, resp.getPayPrice());
        assertEquals(createTime.plusHours(24), resp.getExpireTime());
        assertFalse(resp.getPayStatus());
        assertEquals(1, resp.getItems().size());
        assertEquals("颜色：红色 / 尺寸：大", resp.getItems().get(0).getPropertiesText());
    }

    @Test
    void submitPayLinkRejectsPaidOrder() {
        when(tradeOrderMapper.selectByAgentPayToken("t")).thenReturn(TradeOrderDO.builder()
                .id(1L).agentUserId(9L).status(0).payStatus(true).payOrderId(2L).build());

        ServiceException exception = assertThrows(ServiceException.class,
                () -> agentPayLinkService.submitPayLink("t", "code", "state"));
        assertEquals(AGENT_ORDER_PAY_LINK_STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(socialUserApi, payOrderApi);
    }

    @Test
    void submitPayLinkRejectsExpiredOrder() {
        when(tradeOrderProperties.getPayExpireTime()).thenReturn(Duration.ofHours(24));
        TradeOrderDO order = TradeOrderDO.builder()
                .id(1L).agentUserId(9L).status(0).payStatus(false).payOrderId(2L).build();
        order.setCreateTime(LocalDateTime.now().minusHours(25));
        when(tradeOrderMapper.selectByAgentPayToken("t")).thenReturn(order);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> agentPayLinkService.submitPayLink("t", "code", "state"));
        assertEquals(AGENT_ORDER_PAY_LINK_STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(socialUserApi, payOrderApi);
    }

    @Test
    void submitPayLinkUsesOpenidAndWxPubChannel() {
        when(tradeOrderMapper.selectByAgentPayToken("t")).thenReturn(TradeOrderDO.builder()
                .id(1L).agentUserId(9L).status(0).payStatus(false).payOrderId(2L).build());
        SocialUserRespDTO socialUser = new SocialUserRespDTO();
        socialUser.setOpenid("OPENID-1");
        when(socialUserApi.getSocialUserByCode(any(), any(), eq("code"), eq("state")))
                .thenReturn(CommonResult.success(socialUser));
        PayOrderSubmitRespDTO payResp = new PayOrderSubmitRespDTO();
        payResp.setStatus(10);
        payResp.setDisplayMode("app");
        payResp.setDisplayContent("{\"appId\":\"wx\"}");
        when(payOrderApi.submitOrder(any(), any())).thenReturn(CommonResult.success(payResp));

        AppAgentPayLinkSubmitRespVO resp = agentPayLinkService.submitPayLink("t", "code", "state");

        ArgumentCaptor<PayOrderSubmitReqDTO> captor = ArgumentCaptor.forClass(PayOrderSubmitReqDTO.class);
        verify(payOrderApi).submitOrder(captor.capture(), any());
        assertEquals(2L, captor.getValue().getId());
        assertEquals("wx_pub", captor.getValue().getChannelCode());
        assertEquals("OPENID-1", captor.getValue().getChannelExtras().get("openid"));
        assertEquals("{\"appId\":\"wx\"}", resp.getDisplayContent());
    }

    @Test
    void submitPayLinkRejectsWhenAuthFails() {
        when(tradeOrderMapper.selectByAgentPayToken("t")).thenReturn(TradeOrderDO.builder()
                .id(1L).agentUserId(9L).status(0).payStatus(false).payOrderId(2L).build());
        when(socialUserApi.getSocialUserByCode(any(), any(), any(), any()))
                .thenReturn(CommonResult.error(500, "授权失败"));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> agentPayLinkService.submitPayLink("t", "code", "state"));
        assertEquals(AGENT_ORDER_PAY_LINK_AUTH_FAIL.getCode(), exception.getCode());
        verifyNoInteractions(payOrderApi);
    }

    private static TradeOrderItemDO.Property property(String name, String value) {
        TradeOrderItemDO.Property property = new TradeOrderItemDO.Property();
        property.setPropertyName(name);
        property.setValueName(value);
        return property;
    }

}
