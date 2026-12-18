package cn.iocoder.yudao.module.member.service.dongle;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleAlertPageReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleAlertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleAlertMapper;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertStatusEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertTypeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_DONGLE_ALERT_ALREADY_HANDLED;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_DONGLE_ALERT_NOT_FOUND;

@Service
@Validated
public class MaxLabelDongleAlertServiceImpl implements MaxLabelDongleAlertService {

    @Resource
    private MaxLabelDongleAlertMapper alertMapper;
    @Resource
    private MemberUserMapper memberUserMapper;

    @Override
    public MaxLabelDongleAlertDO record(String lockNo, Long dongleId, Long ownerMemberId,
                                        MaxLabelDongleAlertTypeEnum type, String detail) {
        LocalDateTime now = LocalDateTime.now();
        String safeDetail = StrUtil.maxLength(StrUtil.blankToDefault(detail, ""), 1000);
        MaxLabelDongleAlertDO pending = alertMapper.selectPendingByLockNoAndType(lockNo, type.getType());
        if (pending != null) {
            pending.setOccurCount((pending.getOccurCount() == null ? 0 : pending.getOccurCount()) + 1);
            pending.setLastTime(now);
            pending.setDetail(safeDetail);
            pending.setSeverity(type.getDefaultSeverity());
            if (dongleId != null) {
                pending.setDongleId(dongleId);
            }
            if (ownerMemberId != null) {
                pending.setOwnerMemberId(ownerMemberId);
            }
            alertMapper.updateById(pending);
            return pending;
        }
        MaxLabelDongleAlertDO alert = MaxLabelDongleAlertDO.builder()
                .dongleId(dongleId)
                .lockNo(lockNo)
                .ownerMemberId(ownerMemberId)
                .alertType(type.getType())
                .severity(type.getDefaultSeverity())
                .detail(safeDetail)
                .occurCount(1)
                .firstTime(now)
                .lastTime(now)
                .status(MaxLabelDongleAlertStatusEnum.PENDING.getStatus())
                .resolveRemark("")
                .autoResolved(false)
                .build();
        alertMapper.insert(alert);
        return alert;
    }

    @Override
    public void autoResolve(String lockNo, MaxLabelDongleAlertTypeEnum type, String detail) {
        if (StrUtil.isBlank(lockNo)) {
            return;
        }
        MaxLabelDongleAlertDO pending = alertMapper.selectPendingByLockNoAndType(lockNo, type.getType());
        if (pending == null) {
            return;
        }
        pending.setStatus(MaxLabelDongleAlertStatusEnum.HANDLED.getStatus());
        pending.setAutoResolved(true);
        pending.setResolvedTime(LocalDateTime.now());
        pending.setResolveRemark(StrUtil.maxLength(StrUtil.blankToDefault(detail, "条件已恢复，系统自动收敛"), 240));
        alertMapper.updateById(pending);
    }

    @Override
    public void handleAlert(Long id, String action, String remark, Long operatorId) {
        MaxLabelDongleAlertDO alert = alertMapper.selectById(id);
        if (alert == null) {
            throw exception(MEMBER_DONGLE_ALERT_NOT_FOUND);
        }
        if (!MaxLabelDongleAlertStatusEnum.PENDING.getStatus().equals(alert.getStatus())) {
            throw exception(MEMBER_DONGLE_ALERT_ALREADY_HANDLED);
        }
        Integer targetStatus;
        if ("HANDLE".equalsIgnoreCase(action)) {
            targetStatus = MaxLabelDongleAlertStatusEnum.HANDLED.getStatus();
        } else if ("IGNORE".equalsIgnoreCase(action)) {
            targetStatus = MaxLabelDongleAlertStatusEnum.IGNORED.getStatus();
        } else {
            throw exception(MEMBER_DONGLE_ALERT_NOT_FOUND);
        }
        alert.setStatus(targetStatus);
        alert.setResolvedBy(operatorId);
        alert.setResolvedTime(LocalDateTime.now());
        alert.setResolveRemark(StrUtil.maxLength(StrUtil.blankToDefault(remark, ""), 240));
        alert.setAutoResolved(false);
        alertMapper.updateById(alert);
    }

    @Override
    public MaxLabelDongleAlertDO getAlert(Long id) {
        return alertMapper.selectById(id);
    }

    @Override
    public PageResult<MaxLabelDongleAlertDO> getAlertPage(AdminDongleAlertPageReqVO reqVO) {
        LambdaQueryWrapperX<MaxLabelDongleAlertDO> query = new LambdaQueryWrapperX<MaxLabelDongleAlertDO>()
                .eqIfPresent(MaxLabelDongleAlertDO::getAlertType, reqVO.getAlertType())
                .eqIfPresent(MaxLabelDongleAlertDO::getStatus, reqVO.getStatus())
                .eqIfPresent(MaxLabelDongleAlertDO::getSeverity, reqVO.getSeverity())
                .likeIfPresent(MaxLabelDongleAlertDO::getLockNo, reqVO.getLockNo())
                .betweenIfPresent(MaxLabelDongleAlertDO::getLastTime, reqVO.getBeginTime(), reqVO.getEndTime())
                .orderByDesc(MaxLabelDongleAlertDO::getLastTime)
                .orderByDesc(MaxLabelDongleAlertDO::getId);
        if (StrUtil.isNotBlank(reqVO.getOwnerMemberMobile())) {
            List<MemberUserDO> users = memberUserMapper.selectList(new LambdaQueryWrapperX<MemberUserDO>()
                    .like(MemberUserDO::getMobile, reqVO.getOwnerMemberMobile()));
            Set<Long> memberIds = users.stream().map(MemberUserDO::getId).collect(java.util.stream.Collectors.toSet());
            if (CollUtil.isEmpty(memberIds)) {
                return new PageResult<>(List.of(), 0L);
            }
            query.in(MaxLabelDongleAlertDO::getOwnerMemberId, memberIds);
        }
        return alertMapper.selectPage(reqVO, query);
    }

    @Override
    public List<MaxLabelDongleAlertDO> getListByDongleId(Long dongleId) {
        return alertMapper.selectListByDongleId(dongleId);
    }

    @Override
    public long countPending() {
        return alertMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleAlertDO>()
                .eq(MaxLabelDongleAlertDO::getStatus, MaxLabelDongleAlertStatusEnum.PENDING.getStatus()));
    }

    @Override
    public long countPendingByLockNo(String lockNo) {
        return alertMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleAlertDO>()
                .eq(MaxLabelDongleAlertDO::getLockNo, lockNo)
                .eq(MaxLabelDongleAlertDO::getStatus, MaxLabelDongleAlertStatusEnum.PENDING.getStatus()));
    }

}
