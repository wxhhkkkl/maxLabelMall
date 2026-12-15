package cn.iocoder.yudao.module.member.controller.app.org;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.member.controller.app.org.vo.AppMemberOrgCertRespVO;
import cn.iocoder.yudao.module.member.controller.app.org.vo.AppMemberOrgCertSubmitReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgCertDO;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgCertStatusEnum;
import cn.iocoder.yudao.module.member.service.org.MaxLabelOrgCertService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AppMemberOrgCertControllerTest {

    @Mock
    private MaxLabelOrgCertService certService;
    @InjectMocks
    private AppMemberOrgCertController controller;

    @Test
    void get_returnsLatestApplicationOfLoginMember() {
        when(certService.getLatestByMember(1001L)).thenReturn(MaxLabelOrgCertDO.builder()
                .id(21L).memberId(1001L).enterpriseName("南京路桥机械有限公司")
                .creditCode("91320104660690975E").contactName("张三").contactMobile("13800138000")
                .status(MaxLabelOrgCertStatusEnum.PENDING.getStatus()).build());

        try (MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class)) {
            mocked.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1001L);
            AppMemberOrgCertRespVO resp = controller.get().getData();
            assertEquals(21L, resp.getId());
            assertEquals("南京路桥机械有限公司", resp.getEnterpriseName());
            assertEquals(MaxLabelOrgCertStatusEnum.PENDING.getStatus(), resp.getStatus());
            verify(certService).getLatestByMember(1001L);
        }
    }

    @Test
    void get_noApplicationReturnsNull() {
        when(certService.getLatestByMember(1001L)).thenReturn(null);

        try (MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class)) {
            mocked.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1001L);
            assertNull(controller.get().getData());
        }
    }

    @Test
    void submit_usesLoginMemberNotRequestBody() {
        AppMemberOrgCertSubmitReqVO reqVO = new AppMemberOrgCertSubmitReqVO();
        reqVO.setEnterpriseName("南京路桥机械有限公司");
        reqVO.setCreditCode("91320104660690975E");
        reqVO.setContactName("张三");
        when(certService.submit(1001L, reqVO)).thenReturn(22L);

        try (MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class)) {
            mocked.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(1001L);
            assertEquals(22L, controller.submit(reqVO).getData());
            verify(certService).submit(1001L, reqVO);
        }
    }

}
