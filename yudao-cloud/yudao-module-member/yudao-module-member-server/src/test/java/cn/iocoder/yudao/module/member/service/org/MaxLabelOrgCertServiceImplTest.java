package cn.iocoder.yudao.module.member.service.org;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.member.controller.app.org.vo.AppMemberOrgCertSubmitReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgCertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgDO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgMemberDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgCertMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgLicenseMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMemberMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgSeatMapper;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgCertStatusEnum;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgRoleEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 企业认证：提交 / 通过 / 驳回 / 判重 / 状态机。
 */
@Import({MaxLabelOrgCertServiceImpl.class, MaxLabelOrgServiceImpl.class})
public class MaxLabelOrgCertServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MaxLabelOrgCertService certService;
    @Resource
    private MaxLabelOrgService orgService;
    @Resource
    private MaxLabelOrgCertMapper certMapper;
    @Resource
    private MaxLabelOrgMapper orgMapper;
    @Resource
    private MaxLabelOrgMemberMapper orgMemberMapper;
    @Resource
    private MaxLabelOrgSeatMapper seatMapper;
    @Resource
    private MaxLabelOrgLicenseMapper licenseMapper;
    @Resource
    private MemberUserMapper userMapper;

    private static final String CREDIT_CODE = "91320104660690975E";
    private static final Long REVIEWER_ID = 9001L;

    private Long memberId;

    @BeforeEach
    void setUp() {
        memberId = addMember("13800138001");
    }

    private Long addMember(String mobile) {
        MemberUserDO user = MemberUserDO.builder()
                .mobile(mobile).nickname("会员" + mobile).status(0).registerIp("127.0.0.1").build();
        userMapper.insert(user);
        return user.getId();
    }

    private AppMemberOrgCertSubmitReqVO req(String name, String creditCode) {
        AppMemberOrgCertSubmitReqVO reqVO = new AppMemberOrgCertSubmitReqVO();
        reqVO.setEnterpriseName(name);
        reqVO.setCreditCode(creditCode);
        reqVO.setContactName("张三");
        return reqVO;
    }

    private Long insertCert(Long memberId, String name, String creditCode, Integer status) {
        MaxLabelOrgCertDO cert = MaxLabelOrgCertDO.builder()
                .memberId(memberId).enterpriseName(name).creditCode(creditCode)
                .contactName("张三").contactMobile("13800138000").status(status).build();
        certMapper.insert(cert);
        return cert.getId();
    }

    private void assertCode(Integer expected, Runnable runnable) {
        ServiceException exception = assertThrows(ServiceException.class, runnable::run);
        assertEquals(expected, exception.getCode());
    }

    // ==================== 提交 ====================

    @Test
    void submit_writesPendingAndUppercasesCreditCode() {
        Long id = certService.submit(memberId, req("南京路桥机械有限公司", "91320104660690975e"));

        MaxLabelOrgCertDO cert = certMapper.selectById(id);
        assertEquals(MaxLabelOrgCertStatusEnum.PENDING.getStatus(), cert.getStatus());
        assertEquals("南京路桥机械有限公司", cert.getEnterpriseName());
        assertEquals(CREDIT_CODE, cert.getCreditCode());
        assertEquals(memberId, cert.getMemberId());
    }

    @Test
    void submit_rejectsDuplicatePending() {
        certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));

        assertCode(MEMBER_ORG_CERT_PENDING_EXISTS.getCode(),
                () -> certService.submit(memberId, req("另一家公司", CREDIT_CODE)));
    }

    @Test
    void submit_rejectsMemberAlreadyInOrg() {
        orgService.createOrg("已有企业", memberId, "");

        assertCode(MEMBER_ORG_CERT_ALREADY_IN_ORG.getCode(),
                () -> certService.submit(memberId, req("新企业", CREDIT_CODE)));
    }

    @Test
    void submit_rejectsInvalidFields() {
        assertCode(MEMBER_ORG_CERT_NAME_REQUIRED.getCode(),
                () -> certService.submit(memberId, req("  ", CREDIT_CODE)));
        assertCode(MEMBER_ORG_CERT_CREDIT_CODE_INVALID.getCode(),
                () -> certService.submit(memberId, req("公司", "9132010466069097")));
        AppMemberOrgCertSubmitReqVO longContact = req("公司", CREDIT_CODE);
        longContact.setContactName("张".repeat(65));
        assertCode(MEMBER_ORG_CERT_CONTACT_TOO_LONG.getCode(),
                () -> certService.submit(memberId, longContact));
    }

    @Test
    void submit_allowsBlankContactName_andStoresEmptyContactMobile() {
        AppMemberOrgCertSubmitReqVO reqVO = req("南京路桥机械有限公司", CREDIT_CODE);
        reqVO.setContactName("  ");

        Long id = certService.submit(memberId, reqVO);

        MaxLabelOrgCertDO cert = certMapper.selectById(id);
        assertEquals("", cert.getContactName());
        assertEquals("", cert.getContactMobile());
    }

    @Test
    void resubmit_afterReject_createsNewRowAndKeepsHistory() {
        Long first = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));
        certService.reject(first, REVIEWER_ID, "资料不全");

        Long second = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));

        assertNotEquals(first, second);
        assertEquals(MaxLabelOrgCertStatusEnum.REJECTED.getStatus(), certMapper.selectById(first).getStatus());
        assertEquals(MaxLabelOrgCertStatusEnum.PENDING.getStatus(), certMapper.selectById(second).getStatus());
        assertEquals(second, certService.getLatestByMember(memberId).getId());
    }

    // ==================== 通过 ====================

    @Test
    void approve_createsOrgOwnerAndUpdatesCertAtomically() {
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));

        Long orgId = certService.approve(certId, REVIEWER_ID);

        MaxLabelOrgDO org = orgMapper.selectById(orgId);
        assertNotNull(org);
        assertEquals("南京路桥机械有限公司", org.getName());
        assertEquals(CREDIT_CODE, org.getCreditCode());
        assertEquals(memberId, org.getOwnerMemberId());
        MaxLabelOrgMemberDO relation = orgMemberMapper.selectByMemberId(memberId);
        assertEquals(orgId, relation.getOrgId());
        assertEquals(MaxLabelOrgRoleEnum.OWNER.getRole(), relation.getRole());

        MaxLabelOrgCertDO cert = certMapper.selectById(certId);
        assertEquals(MaxLabelOrgCertStatusEnum.APPROVED.getStatus(), cert.getStatus());
        assertEquals(orgId, cert.getOrgId());
        assertEquals(REVIEWER_ID, cert.getReviewerId());
        assertNotNull(cert.getReviewTime());

        // FR-625：通过后不发放授权或席位
        assertEquals(0, seatMapper.selectActiveCountByOrgId(orgId));
        assertTrue(licenseMapper.selectListByOrgId(orgId).isEmpty());
    }

    @Test
    void approve_rejectsDuplicateName() {
        Long otherId = addMember("13800138002");
        orgService.createOrg("南京路桥机械有限公司", otherId, "");
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));

        assertCode(MEMBER_ORG_CERT_ORG_EXISTS.getCode(), () -> certService.approve(certId, REVIEWER_ID));
        assertEquals(1L, orgMapper.selectCount(null));
        assertNull(orgMemberMapper.selectByMemberId(memberId));
    }

    @Test
    void approve_rejectsDuplicateCreditCode() {
        Long otherId = addMember("13800138003");
        orgService.createOrg("另一家公司", otherId, "", CREDIT_CODE);
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));

        assertCode(MEMBER_ORG_CERT_ORG_EXISTS.getCode(), () -> certService.approve(certId, REVIEWER_ID));
        assertEquals(1L, orgMapper.selectCount(null));
    }

    @Test
    void approve_allowsSameNameWhenExistingOrgSoftDeleted() {
        Long otherId = addMember("13800138004");
        Long oldOrgId = orgService.createOrg("南京路桥机械有限公司", otherId, "");
        orgMapper.deleteById(oldOrgId);
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));

        Long orgId = certService.approve(certId, REVIEWER_ID);

        assertNotNull(orgId);
        assertNotEquals(oldOrgId, orgId);
        assertEquals(memberId, orgMapper.selectById(orgId).getOwnerMemberId());
    }

    @Test
    void approve_rejectsApplicantAlreadyInOrg() {
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));
        orgService.createOrg("其他企业", memberId, "");

        assertCode(MEMBER_ORG_CERT_APPLICANT_IN_ORG.getCode(),
                () -> certService.approve(certId, REVIEWER_ID));
    }

    @Test
    void approve_rejectsApplicantMissing() {
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));
        userMapper.deleteById(memberId);

        assertCode(MEMBER_ORG_CERT_APPLICANT_NOT_FOUND.getCode(),
                () -> certService.approve(certId, REVIEWER_ID));
    }

    @Test
    void approve_rejectsNonPendingAndRepeat() {
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));
        certService.approve(certId, REVIEWER_ID);

        assertCode(MEMBER_ORG_CERT_STATUS_NOT_PENDING.getCode(),
                () -> certService.approve(certId, REVIEWER_ID));
        assertEquals(1L, orgMapper.selectCount(null));
    }

    // ==================== 驳回 ====================

    @Test
    void reject_requiresReasonAndDoesNotTouchOrg() {
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));

        assertCode(MEMBER_ORG_CERT_REJECT_REASON_REQUIRED.getCode(),
                () -> certService.reject(certId, REVIEWER_ID, "  "));

        certService.reject(certId, REVIEWER_ID, "信用代码与营业执照不一致");
        MaxLabelOrgCertDO cert = certMapper.selectById(certId);
        assertEquals(MaxLabelOrgCertStatusEnum.REJECTED.getStatus(), cert.getStatus());
        assertEquals("信用代码与营业执照不一致", cert.getRejectReason());
        assertEquals(REVIEWER_ID, cert.getReviewerId());
        assertNotNull(cert.getReviewTime());
        assertEquals(0L, orgMapper.selectCount(null));
    }

    @Test
    void reject_rejectsNonPending() {
        Long certId = insertCert(memberId, "南京路桥机械有限公司", CREDIT_CODE,
                MaxLabelOrgCertStatusEnum.APPROVED.getStatus());

        assertCode(MEMBER_ORG_CERT_STATUS_NOT_PENDING.getCode(),
                () -> certService.reject(certId, REVIEWER_ID, "原因"));
    }

    @Test
    void reject_afterApproveClearsNothing() {
        Long certId = certService.submit(memberId, req("南京路桥机械有限公司", CREDIT_CODE));
        certService.approve(certId, REVIEWER_ID);

        assertCode(MEMBER_ORG_CERT_STATUS_NOT_PENDING.getCode(),
                () -> certService.reject(certId, REVIEWER_ID, "原因"));
        assertEquals(1L, orgMapper.selectCount(null));
    }

}
