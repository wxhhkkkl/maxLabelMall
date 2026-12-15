package cn.iocoder.yudao.module.member.service.org;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.controller.app.org.vo.AppMemberOrgCertSubmitReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgCertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgCertMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMemberMapper;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgCertStatusEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.*;

/**
 * MaxLabel 企业认证 Service 实现类
 */
@Service
@Validated
public class MaxLabelOrgCertServiceImpl implements MaxLabelOrgCertService {

    private static final String CREDIT_CODE_REGEX = "^[0-9A-Z]{18}$";

    @Resource
    private MaxLabelOrgCertMapper certMapper;
    @Resource
    private MaxLabelOrgMapper orgMapper;
    @Resource
    private MaxLabelOrgMemberMapper orgMemberMapper;
    @Resource
    private MemberUserMapper memberUserMapper;
    @Resource
    private MaxLabelOrgService orgService;

    @Override
    public MaxLabelOrgCertDO getLatestByMember(Long memberId) {
        return certMapper.selectLatestByMemberId(memberId);
    }

    @Override
    public PageResult<MaxLabelOrgCertDO> getPage(String keyword, Integer status, PageParam pageParam) {
        Collection<Long> memberIds = null;
        if (StrUtil.isNotBlank(keyword)) {
            String value = keyword.trim();
            // ⚠️ 必须用 and(...) 把 OR 包起来：逻辑删除会追加 `AND deleted = 0`，
            // 不加括号会变成 `nickname LIKE ? OR (mobile LIKE ? AND deleted = 0)`。
            List<MemberUserDO> members = memberUserMapper.selectList(
                    new LambdaQueryWrapperX<MemberUserDO>()
                            .and(w -> w.like(MemberUserDO::getNickname, value)
                                    .or().like(MemberUserDO::getMobile, value)));
            memberIds = convertList(members, MemberUserDO::getId);
        }
        return certMapper.selectPage(keyword, memberIds, status, pageParam);
    }

    @Override
    public MaxLabelOrgCertDO getCert(Long id) {
        return certMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submit(Long memberId, AppMemberOrgCertSubmitReqVO reqVO) {
        // 1. 校验资料（服务端是权威；前端提示不替代）
        String enterpriseName = StrUtil.trim(reqVO.getEnterpriseName());
        if (StrUtil.isBlank(enterpriseName) || enterpriseName.length() > 128) {
            throw exception(MEMBER_ORG_CERT_NAME_REQUIRED);
        }
        String rawCreditCode = StrUtil.trim(reqVO.getCreditCode());
        String creditCode = rawCreditCode == null ? null : rawCreditCode.toUpperCase();
        if (creditCode == null || creditCode.length() > 32 || !creditCode.matches(CREDIT_CODE_REGEX)) {
            throw exception(MEMBER_ORG_CERT_CREDIT_CODE_INVALID);
        }
        // 联系人姓名改为选填；联系人手机号不再收集（新申请 contact_mobile 存空串）
        String contactName = StrUtil.trim(reqVO.getContactName());
        if (contactName != null && contactName.length() > 64) {
            throw exception(MEMBER_ORG_CERT_CONTACT_TOO_LONG);
        }

        // 2. 锁会员行，串行化「提交认证 / 加入企业」；保证同一时刻最多一条待审核
        MemberUserDO member = memberUserMapper.selectByIdForUpdate(memberId);
        if (member == null) {
            throw exception(USER_NOT_EXISTS);
        }
        if (orgMemberMapper.selectByMemberId(memberId) != null) {
            throw exception(MEMBER_ORG_CERT_ALREADY_IN_ORG);
        }
        if (certMapper.selectPendingByMemberId(memberId) != null) {
            throw exception(MEMBER_ORG_CERT_PENDING_EXISTS);
        }

        // 3. 落库（驳回后重新提交生成新行，历史保留）
        MaxLabelOrgCertDO cert = MaxLabelOrgCertDO.builder()
                .memberId(memberId)
                .enterpriseName(enterpriseName)
                .creditCode(creditCode)
                .contactName(StrUtil.blankToDefault(contactName, ""))
                .contactMobile("")
                .status(MaxLabelOrgCertStatusEnum.PENDING.getStatus())
                .build();
        certMapper.insert(cert);
        return cert.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long approve(Long id, Long reviewerId) {
        // 1. 锁申请行，只有待审核能审核
        MaxLabelOrgCertDO cert = certMapper.selectByIdForUpdate(id);
        if (cert == null) {
            throw exception(MEMBER_ORG_CERT_NOT_FOUND);
        }
        if (!MaxLabelOrgCertStatusEnum.PENDING.getStatus().equals(cert.getStatus())) {
            throw exception(MEMBER_ORG_CERT_STATUS_NOT_PENDING);
        }

        // 2. 申请人必须存在、且当前尚未加入任何企业
        MemberUserDO applicant = memberUserMapper.selectByIdForUpdate(cert.getMemberId());
        if (applicant == null) {
            throw exception(MEMBER_ORG_CERT_APPLICANT_NOT_FOUND);
        }
        if (orgMemberMapper.selectByMemberId(cert.getMemberId()) != null) {
            throw exception(MEMBER_ORG_CERT_APPLICANT_IN_ORG);
        }

        // 3. 判重：同名或同信用代码的未删除企业都不允许直接通过
        if (orgMapper.selectFirstByNameOrCreditCode(cert.getEnterpriseName(), cert.getCreditCode()) != null) {
            throw exception(MEMBER_ORG_CERT_ORG_EXISTS);
        }

        // 4. 原子创建企业 + OWNER（createOrg 内部还有一次校验）
        Long orgId;
        try {
            orgId = orgService.createOrg(cert.getEnterpriseName(), cert.getMemberId(),
                    "企业认证 #" + cert.getId(), cert.getCreditCode());
        } catch (ServiceException e) {
            if (MEMBER_ORG_MEMBER_IN_OTHER.getCode().equals(e.getCode())) {
                throw exception(MEMBER_ORG_CERT_APPLICANT_IN_ORG);
            }
            throw e;
        }

        // 5. 条件更新申请；影响行数 0 说明被其他审核抢先，整体回滚
        int updated = certMapper.updateToApproved(id, orgId, reviewerId, LocalDateTime.now());
        if (updated == 0) {
            throw exception(MEMBER_ORG_CERT_STATUS_NOT_PENDING);
        }
        return orgId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, Long reviewerId, String reason) {
        String trimmedReason = StrUtil.trim(reason);
        if (StrUtil.isBlank(trimmedReason) || trimmedReason.length() > 500) {
            throw exception(MEMBER_ORG_CERT_REJECT_REASON_REQUIRED);
        }

        MaxLabelOrgCertDO cert = certMapper.selectByIdForUpdate(id);
        if (cert == null) {
            throw exception(MEMBER_ORG_CERT_NOT_FOUND);
        }
        if (!MaxLabelOrgCertStatusEnum.PENDING.getStatus().equals(cert.getStatus())) {
            throw exception(MEMBER_ORG_CERT_STATUS_NOT_PENDING);
        }

        int updated = certMapper.updateToRejected(id, reviewerId, LocalDateTime.now(), trimmedReason);
        if (updated == 0) {
            throw exception(MEMBER_ORG_CERT_STATUS_NOT_PENDING);
        }
    }

}
