package cn.iocoder.yudao.module.trade.controller.app.order;

import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkSubmitReqVO;
import cn.iocoder.yudao.module.trade.service.order.AgentPayLinkService;
import jakarta.annotation.security.PermitAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AppAgentPayLinkControllerTest {

    @Mock
    private AgentPayLinkService agentPayLinkService;
    @InjectMocks
    private AppAgentPayLinkController controller;

    @Test
    void getPayLinkOrderDelegatesToService() {
        AppAgentPayLinkRespVO resp = new AppAgentPayLinkRespVO();
        resp.setOrderNo("O1");
        when(agentPayLinkService.getPayLinkOrder("t", true)).thenReturn(resp);

        assertEquals("O1", controller.getPayLinkOrder("t", true).getData().getOrderNo());
        verify(agentPayLinkService).getPayLinkOrder("t", true);
    }

    @Test
    void submitPayLinkDelegatesToService() {
        AppAgentPayLinkSubmitReqVO reqVO = new AppAgentPayLinkSubmitReqVO();
        reqVO.setToken("t");
        reqVO.setCode("code");
        reqVO.setState("state");

        controller.submitPayLink(reqVO);

        verify(agentPayLinkService).submitPayLink("t", "code", "state");
    }

    @Test
    void endpointsArePermitAll() throws Exception {
        // 支付链接页是公开页面：没有登录态，两个接口都必须放行
        assertNotNull(AppAgentPayLinkController.class
                .getMethod("getPayLinkOrder", String.class, Boolean.class)
                .getAnnotation(PermitAll.class));
        assertNotNull(AppAgentPayLinkController.class
                .getMethod("submitPayLink", AppAgentPayLinkSubmitReqVO.class)
                .getAnnotation(PermitAll.class));
    }

}
