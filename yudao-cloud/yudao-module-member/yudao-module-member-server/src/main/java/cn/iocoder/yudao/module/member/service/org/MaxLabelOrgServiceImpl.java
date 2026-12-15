package cn.iocoder.yudao.module.member.service.org;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import com.mzt.logapi.starter.annotation.LogRecord;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.member.api.org.dto.MemberOrgRespDTO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgDO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgMemberDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMemberMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgSeatMapper;
import cn.iocoder.yudao.module.member.dal.mysql.share.MaxLabelShareFolderMemberMapper;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgRoleEnum;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgStatusEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.member.enums.LogRecordConstants.*;

/**
 * MaxLabel 企业 Service 实现类
 */
@Service
@Validated
public class MaxLabelOrgServiceImpl implements MaxLabelOrgService {

    /** 操作人类型：后台系统用户 */
    private static final int OPERATOR_SYSTEM = 2;

    @Resource
    private MaxLabelOrgMapper orgMapper;
    @Resource
    private MaxLabelOrgMemberMapper orgMemberMapper;
    @Resource
    private MaxLabelOrgSeatMapper orgSeatMapper;
    @Resource
    private MaxLabelShareFolderMemberMapper shareFolderMemberMapper;
    @Resource
    private MemberUserMapper memberUserMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    @LogRecord(type = MEMBER_ORG_TYPE, subType = MEMBER_ORG_CREATE_SUB_TYPE, bizNo = "{{#name}}",
            success = MEMBER_ORG_CREATE_SUCCESS)
    public Long createOrg(String name, Long ownerMemberId, String remark) {
        return createOrg(name, ownerMemberId, remark, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @LogRecord(type = MEMBER_ORG_TYPE, subType = MEMBER_ORG_CREATE_SUB_TYPE, bizNo = "{{#name}}",
            success = MEMBER_ORG_CREATE_SUCCESS)
    public Long createOrg(String name, Long ownerMemberId, String remark, String creditCode) {
        if (StrUtil.isBlank(name) || ownerMemberId == null) {
            throw exception(MEMBER_ORG_NOT_EXISTS);
        }
        MemberUserDO owner = memberUserMapper.selectById(ownerMemberId);
        if (owner == null) {
            throw exception(USER_NOT_EXISTS);
        }
        // 一人一企业：唯一键兜底，这里先给可读报错
        if (orgMemberMapper.selectByMemberId(ownerMemberId) != null) {
            throw exception(MEMBER_ORG_MEMBER_IN_OTHER);
        }
        MaxLabelOrgDO org = MaxLabelOrgDO.builder()
                .name(name.trim())
                .creditCode(creditCode)
                .ownerMemberId(ownerMemberId)
                .status(MaxLabelOrgStatusEnum.ENABLE.getStatus())
                .remark(StrUtil.blankToDefault(remark, ""))
                .build();
        orgMapper.insert(org);
        orgMemberMapper.insert(MaxLabelOrgMemberDO.builder()
                .orgId(org.getId())
                .memberId(ownerMemberId)
                .role(MaxLabelOrgRoleEnum.OWNER.getRole())
                .joinedTime(LocalDateTime.now())
                .build());
        return org.getId();
    }

    @Override
    public void updateOrg(Long id, String name, String remark) {
        validateOrgExists(id);
        if (StrUtil.isBlank(name)) {
            throw exception(MEMBER_ORG_NOT_EXISTS);
        }
        orgMapper.updateById(new MaxLabelOrgDO().setId(id).setName(name.trim())
                .setRemark(StrUtil.blankToDefault(remark, "")));
    }

    @Override
    @LogRecord(type = MEMBER_ORG_TYPE, subType = MEMBER_ORG_UPDATE_STATUS_SUB_TYPE, bizNo = "{{#id}}",
            success = MEMBER_ORG_UPDATE_STATUS_SUCCESS)
    public void updateStatus(Long id, Integer status) {
        validateOrgExists(id);
        if (MaxLabelOrgStatusEnum.valueOf(status) == null) {
            throw exception(MEMBER_ORG_NOT_EXISTS);
        }
        orgMapper.updateById(new MaxLabelOrgDO().setId(id).setStatus(status));
    }

    @Override
    public MaxLabelOrgDO getOrg(Long id) {
        return orgMapper.selectById(id);
    }

    @Override
    public MaxLabelOrgDO validateOrgEnabled(Long id) {
        MaxLabelOrgDO org = validateOrgExists(id);
        if (!MaxLabelOrgStatusEnum.ENABLE.getStatus().equals(org.getStatus())) {
            throw exception(MEMBER_ORG_DISABLED);
        }
        return org;
    }

    @Override
    public PageResult<MaxLabelOrgDO> getOrgPage(String name, Integer status, PageParam pageParam) {
        return orgMapper.selectPage(name, status, pageParam);
    }

    @Override
    public MemberOrgRespDTO getMemberOrg(Long memberId) {
        MaxLabelOrgMemberDO relation = orgMemberMapper.selectByMemberId(memberId);
        if (relation == null) {
            return null;
        }
        MaxLabelOrgDO org = orgMapper.selectById(relation.getOrgId());
        if (org == null) {
            return null;
        }
        MemberOrgRespDTO resp = new MemberOrgRespDTO();
        resp.setOrgId(org.getId());
        resp.setOrgName(org.getName());
        resp.setRole(relation.getRole());
        resp.setStatus(org.getStatus());
        return resp;
    }

    @Override
    public MemberOrgRespDTO requireOrgAdmin(Long memberId) {
        MemberOrgRespDTO org = getMemberOrg(memberId);
        if (org == null) {
            throw exception(MEMBER_ORG_NOT_ADMIN);
        }
        if (!MaxLabelOrgStatusEnum.ENABLE.getStatus().equals(org.getStatus())) {
            throw exception(MEMBER_ORG_DISABLED);
        }
        if (!MaxLabelOrgRoleEnum.isAdmin(org.getRole())) {
            throw exception(MEMBER_ORG_NOT_ADMIN);
        }
        return org;
    }

    @Override
    public MaxLabelOrgDO lockOrg(Long id) {
        MaxLabelOrgDO org = orgMapper.selectByIdForUpdate(id);
        if (org == null) {
            throw exception(MEMBER_ORG_NOT_EXISTS);
        }
        if (!MaxLabelOrgStatusEnum.ENABLE.getStatus().equals(org.getStatus())) {
            throw exception(MEMBER_ORG_DISABLED);
        }
        return org;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @LogRecord(type = MEMBER_ORG_TYPE, subType = MEMBER_ORG_DISSOLVE_SUB_TYPE, bizNo = "{{#orgId}}",
            success = MEMBER_ORG_DISSOLVE_SUCCESS)
    public void dissolveOrg(Long orgId, Long operatorId) {
        // 锁企业行：与加入成员、移出成员、席位分配串行，避免"刚检查完又有人加进来"
        MaxLabelOrgDO org = orgMapper.selectByIdForUpdate(orgId);
        if (org == null) {
            throw exception(MEMBER_ORG_NOT_EXISTS);
        }
        List<MaxLabelOrgMemberDO> members = orgMemberMapper.selectListByOrgId(orgId);
        if (members.size() != 1) {
            throw exception(MEMBER_ORG_DISSOLVE_HAS_MEMBERS);
        }
        MaxLabelOrgMemberDO onlyMember = members.get(0);
        if (!MaxLabelOrgRoleEnum.OWNER.getRole().equals(onlyMember.getRole())
                || !Objects.equals(onlyMember.getMemberId(), org.getOwnerMemberId())) {
            throw exception(MEMBER_ORG_DISSOLVE_OWNER_ONLY);
        }
        // 释放席位（正常只剩 OWNER 一个；按企业整体撤销兜住历史脏数据）
        orgSeatMapper.updateRevokedByOrgId(orgId, OPERATOR_SYSTEM, operatorId, LocalDateTime.now());
        // 成员关系物理删除（uk_member 不含 deleted，逻辑删除会让该会员无法再加入/创建企业）
        orgMemberMapper.deleteByOrgIdAndMemberId(orgId, onlyMember.getMemberId());
        shareFolderMemberMapper.deleteByMemberId(onlyMember.getMemberId());
        // 软删除企业主体：授权批次、订单、共享内容保留留档，不再出现在有效统计中
        orgMapper.deleteById(orgId);
    }

    private MaxLabelOrgDO validateOrgExists(Long id) {
        MaxLabelOrgDO org = orgMapper.selectById(id);
        if (org == null) {
            throw exception(MEMBER_ORG_NOT_EXISTS);
        }
        return org;
    }

}
