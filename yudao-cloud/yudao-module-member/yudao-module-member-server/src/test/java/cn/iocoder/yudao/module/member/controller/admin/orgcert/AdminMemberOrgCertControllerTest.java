package cn.iocoder.yudao.module.member.controller.admin.orgcert;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.member.controller.admin.orgcert.vo.AdminMemberOrgCertPageReqVO;
import cn.iocoder.yudao.module.member.controller.admin.orgcert.vo.AdminMemberOrgCertRespVO;
import cn.iocoder.yudao.module.member.controller.admin.orgcert.vo.AdminMemberOrgCertReviewReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgCertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgCertStatusEnum;
import cn.iocoder.yudao.module.member.service.org.MaxLabelOrgCertService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_ORG_CERT_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AdminMemberOrgCertControllerTest {

    @Mock
    private MaxLabelOrgCertService certService;
    @Mock
    private MemberUserMapper memberUserMapper;
    @Mock
    private AdminUserApi adminUserApi;
    @InjectMocks
    private AdminMemberOrgCertController controller;

    private MaxLabelOrgCertDO cert() {
        return MaxLabelOrgCertDO.builder()
                .id(21L).memberId(1001L).enterpriseName("南京路桥机械有限公司")
                .creditCode("91320104660690975E").contactName("张三").contactMobile("13800138000")
                .status(MaxLabelOrgCertStatusEnum.PENDING.getStatus())
                .reviewerId(7L).build();
    }

    @Test
    void page_fillsMemberAndReviewerInBatch() {
        when(certService.getPage(eq("南京"), eq(0), any()))
                .thenReturn(new PageResult<>(List.of(cert()), 1L));
        when(memberUserMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                MemberUserDO.builder().id(1001L).nickname("张三").mobile("13800138000").build()));
        AdminUserRespDTO reviewer = new AdminUserRespDTO();
        reviewer.setId(7L);
        reviewer.setNickname("运营小王");
        when(adminUserApi.getUserList(anyCollection())).thenReturn(CommonResult.success(List.of(reviewer)));

        AdminMemberOrgCertPageReqVO reqVO = new AdminMemberOrgCertPageReqVO();
        reqVO.setKeyword("南京");
        reqVO.setStatus(0);
        PageResult<AdminMemberOrgCertRespVO> page = controller.getPage(reqVO).getData();

        assertEquals(1L, page.getTotal());
        AdminMemberOrgCertRespVO row = page.getList().get(0);
        assertEquals("张三", row.getMemberNickname());
        assertEquals("138****8000", row.getMemberMobile());
        assertEquals("运营小王", row.getReviewerNickname());
        assertEquals("南京路桥机械有限公司", row.getEnterpriseName());
    }

    @Test
    void get_missingApplicationThrows() {
        when(certService.getCert(404L)).thenReturn(null);

        ServiceException exception = assertThrows(ServiceException.class, () -> controller.get(404L));
        assertEquals(MEMBER_ORG_CERT_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    void approve_delegatesWithLoginUserId() {
        AdminMemberOrgCertReviewReqVO reqVO = new AdminMemberOrgCertReviewReqVO();
        reqVO.setId(21L);
        when(certService.approve(21L, 7L)).thenReturn(88L);

        try (MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class)) {
            mocked.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(7L);
            assertEquals(88L, controller.approve(reqVO).getData());
        }
    }

    @Test
    void reject_delegatesWithReasonAndLoginUserId() {
        AdminMemberOrgCertReviewReqVO reqVO = new AdminMemberOrgCertReviewReqVO();
        reqVO.setId(21L);
        reqVO.setReason("资料不全");

        try (MockedStatic<SecurityFrameworkUtils> mocked = mockStatic(SecurityFrameworkUtils.class)) {
            mocked.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(7L);
            assertTrue(controller.reject(reqVO).getData());
            verify(certService).reject(21L, 7L, "资料不全");
        }
    }

}
