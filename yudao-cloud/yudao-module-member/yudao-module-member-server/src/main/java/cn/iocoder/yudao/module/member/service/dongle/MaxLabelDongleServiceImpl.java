package cn.iocoder.yudao.module.member.service.dongle;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleGrantReqDTO;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleRespDTO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleCreateReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleGrantReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleOperationRespVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDonglePageReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleSummaryRespVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleUpdateReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleAlertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleBindLogDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleLicenseDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleAlertMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleBindLogMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleLicenseMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleMapper;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertStatusEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertTypeEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleBindActionEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleLicenseActionEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleStatusEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleSyncStatusEnum;
import cn.iocoder.yudao.module.member.service.dongle.DongleValidityCalculator.ValidityRange;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxLicenseClient;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxSyncResult;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.*;

@Service
@Validated
public class MaxLabelDongleServiceImpl implements MaxLabelDongleService {

    private static final String EDITION_DEFAULT = "enterprise";
    private static final String MODE_NONE = "NONE";
    private static final String MODE_PERIOD = "PERIOD";
    private static final String MODE_SET_TIME = "SET_TIME";

    @Resource
    private MaxLabelDongleMapper dongleMapper;
    @Resource
    private MaxLabelDongleLicenseMapper licenseMapper;
    @Resource
    private MaxLabelDongleBindLogMapper bindLogMapper;
    @Resource
    private MaxLabelDongleAlertMapper alertMapper;
    @Resource
    private MemberUserMapper memberUserMapper;
    @Resource
    private MaxLabelDongleAlertService alertService;
    @Resource
    private VirboxLicenseClient virboxLicenseClient;
    @Resource
    private MaxLabelDongleProperties properties;

    // ==================== 管理端：登记/修改/绑定/状态 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDongle(AdminDongleCreateReqVO reqVO, Long operatorId) {
        String lockNo = DongleValidityCalculator.normalizeLockNo(reqVO.getLockNo());
        if (lockNo == null) {
            throw exception(MEMBER_DONGLE_LOCK_NO_INVALID);
        }
        if (dongleMapper.selectByLockNo(lockNo) != null) {
            throw exception(MEMBER_DONGLE_LOCK_NO_EXISTS);
        }
        if (reqVO.getOwnerMemberId() != null && memberUserMapper.selectById(reqVO.getOwnerMemberId()) == null) {
            throw exception(USER_NOT_EXISTS);
        }
        String grantMode = StrUtil.blankToDefault(reqVO.getGrantMode(), MODE_NONE);
        LocalDateTime now = LocalDateTime.now();
        ValidityRange range = null;
        Integer periodMonths = null;
        if (MODE_PERIOD.equals(grantMode)) {
            periodMonths = validatePeriod(reqVO.getPeriodMonths());
            range = DongleValidityCalculator.initial(now, periodMonths);
        } else if (MODE_SET_TIME.equals(grantMode)) {
            if (!DongleValidityCalculator.isValidRange(reqVO.getStartTime(), reqVO.getExpireTime())) {
                throw exception(MEMBER_DONGLE_TIME_RANGE_INVALID);
            }
            range = new ValidityRange(reqVO.getStartTime(), reqVO.getExpireTime());
        } else if (!MODE_NONE.equals(grantMode)) {
            throw exception(MEMBER_DONGLE_GRANT_MODE_INVALID);
        }

        MaxLabelDongleDO dongle = MaxLabelDongleDO.builder()
                .lockNo(lockNo)
                .ownerMemberId(reqVO.getOwnerMemberId())
                .status(MaxLabelDongleStatusEnum.NORMAL.getStatus())
                .edition(EDITION_DEFAULT)
                .startTime(range == null ? null : range.startTime())
                .expireTime(range == null ? null : range.endTime())
                .syncStatus(MaxLabelDongleSyncStatusEnum.PENDING.getStatus())
                .remark(StrUtil.blankToDefault(StrUtil.trim(reqVO.getRemark()), ""))
                .build();
        try {
            dongleMapper.insert(dongle);
        } catch (DuplicateKeyException e) {
            throw exception(MEMBER_DONGLE_LOCK_NO_EXISTS);
        }
        if (dongle.getOwnerMemberId() != null) {
            bindLogMapper.insert(MaxLabelDongleBindLogDO.builder()
                    .dongleId(dongle.getId()).lockNo(lockNo)
                    .action(MaxLabelDongleBindActionEnum.BIND.getAction())
                    .fromMemberId(null).toMemberId(dongle.getOwnerMemberId())
                    .operatorId(operatorId).reason(StrUtil.blankToDefault(reqVO.getReason(), "登记绑定"))
                    .build());
        }
        try {
            virboxLicenseClient.ensureAutoUpgrade(lockNo);
        } catch (Exception ignored) {
            // 自动升级失败不阻断登记
        }
        if (range != null) {
            MaxLabelDongleLicenseDO license = MaxLabelDongleLicenseDO.builder()
                    .dongleId(dongle.getId()).lockNo(lockNo)
                    .ownerMemberId(dongle.getOwnerMemberId())
                    .action(MaxLabelDongleLicenseActionEnum.INITIAL.getAction())
                    .periodMonths(periodMonths)
                    .startTime(range.startTime()).endTime(range.endTime())
                    .edition(EDITION_DEFAULT)
                    .refunded(false)
                    .syncStatus(MaxLabelDongleSyncStatusEnum.PENDING.getStatus())
                    .operatorId(operatorId)
                    .remark(StrUtil.blankToDefault(reqVO.getReason(), "首次授权"))
                    .build();
            licenseMapper.insert(license);
            VirboxSyncResult result = safePublish(lockNo, range.startTime(), range.endTime(), license.getRemark());
            applySyncResult(dongle, license, result);
        }
        return dongle.getId();
    }

    @Override
    public void updateRemark(AdminDongleUpdateReqVO reqVO) {
        MaxLabelDongleDO dongle = validateDongle(reqVO.getId());
        dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getRemark, StrUtil.blankToDefault(StrUtil.trim(reqVO.getRemark()), "")));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bind(Long id, Long memberId, String reason, Long operatorId) {
        if (memberId == null) {
            unbind(id, reason, operatorId);
            return;
        }
        MaxLabelDongleDO dongle = dongleMapper.selectByIdForUpdate(id);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        if (memberUserMapper.selectById(memberId) == null) {
            throw exception(USER_NOT_EXISTS);
        }
        if (Objects.equals(dongle.getOwnerMemberId(), memberId)) {
            return;
        }
        Long fromMemberId = dongle.getOwnerMemberId();
        dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getOwnerMemberId, memberId));
        Integer action = fromMemberId == null
                ? MaxLabelDongleBindActionEnum.BIND.getAction()
                : MaxLabelDongleBindActionEnum.REBIND.getAction();
        bindLogMapper.insert(MaxLabelDongleBindLogDO.builder()
                .dongleId(dongle.getId()).lockNo(dongle.getLockNo())
                .action(action).fromMemberId(fromMemberId).toMemberId(memberId)
                .operatorId(operatorId).reason(StrUtil.blankToDefault(StrUtil.trim(reason), ""))
                .build());
        long bindTimes = bindLogMapper.countBindSince(dongle.getId(),
                LocalDateTime.now().minusDays(properties.getRebindWindowDays()));
        if (bindTimes >= properties.getRebindMaxTimes()) {
            alertService.record(dongle.getLockNo(), dongle.getId(), memberId,
                    MaxLabelDongleAlertTypeEnum.REBIND_FREQUENT,
                    StrUtil.format("{} 天内绑定/换绑 {} 次（阈值 {} 次）",
                            properties.getRebindWindowDays(), bindTimes, properties.getRebindMaxTimes()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbind(Long id, String reason, Long operatorId) {
        MaxLabelDongleDO dongle = dongleMapper.selectByIdForUpdate(id);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        Long fromMemberId = dongle.getOwnerMemberId();
        if (fromMemberId == null) {
            return;
        }
        dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getOwnerMemberId, null));
        bindLogMapper.insert(MaxLabelDongleBindLogDO.builder()
                .dongleId(dongle.getId()).lockNo(dongle.getLockNo())
                .action(MaxLabelDongleBindActionEnum.UNBIND.getAction())
                .fromMemberId(fromMemberId).toMemberId(null)
                .operatorId(operatorId).reason(StrUtil.blankToDefault(StrUtil.trim(reason), ""))
                .build());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status, String reason, Long operatorId) {
        MaxLabelDongleStatusEnum target = MaxLabelDongleStatusEnum.valueOf(status);
        if (target == null) {
            throw exception(MEMBER_DONGLE_STATUS_INVALID);
        }
        if (StrUtil.isBlank(reason)) {
            throw exception(MEMBER_DONGLE_REASON_REQUIRED);
        }
        MaxLabelDongleDO dongle = dongleMapper.selectByIdForUpdate(id);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        if (Objects.equals(dongle.getStatus(), status)) {
            throw exception(MEMBER_DONGLE_STATUS_INVALID);
        }
        dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getStatus, status));
        dongle.setStatus(status);

        VirboxSyncResult result;
        if (MaxLabelDongleStatusEnum.NORMAL.equals(target)) {
            if (dongle.getStartTime() != null && dongle.getExpireTime() != null) {
                result = safeRestore(dongle.getLockNo(), dongle.getStartTime(), dongle.getExpireTime(), reason);
            } else {
                result = VirboxSyncResult.ok(null);
            }
        } else {
            result = safeRevoke(dongle.getLockNo(), reason);
        }
        applySyncResult(dongle, null, result);
    }

    // ==================== 管理端：授权/重试/查询 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminDongleOperationRespVO grant(AdminDongleGrantReqVO reqVO, Long operatorId) {
        if (StrUtil.isBlank(reqVO.getReason())) {
            throw exception(MEMBER_DONGLE_REASON_REQUIRED);
        }
        MaxLabelDongleDO dongle = dongleMapper.selectByIdForUpdate(reqVO.getId());
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime prevStart = dongle.getStartTime();
        LocalDateTime prevEnd = dongle.getExpireTime();
        ValidityRange range;
        Integer periodMonths = null;
        String grantMode = StrUtil.blankToDefault(reqVO.getGrantMode(), MODE_PERIOD);
        if (MODE_PERIOD.equals(grantMode)) {
            periodMonths = validatePeriod(reqVO.getPeriodMonths());
            range = DongleValidityCalculator.extend(prevStart, prevEnd, now, periodMonths);
        } else if (MODE_SET_TIME.equals(grantMode)) {
            if (!DongleValidityCalculator.isValidRange(reqVO.getStartTime(), reqVO.getExpireTime())) {
                throw exception(MEMBER_DONGLE_TIME_RANGE_INVALID);
            }
            range = new ValidityRange(reqVO.getStartTime(), reqVO.getExpireTime());
        } else {
            throw exception(MEMBER_DONGLE_GRANT_MODE_INVALID);
        }
        dongle.setStartTime(range.startTime());
        dongle.setExpireTime(range.endTime());
        MaxLabelDongleLicenseDO license = MaxLabelDongleLicenseDO.builder()
                .dongleId(dongle.getId()).lockNo(dongle.getLockNo())
                .ownerMemberId(dongle.getOwnerMemberId())
                .action(MaxLabelDongleLicenseActionEnum.ADMIN_ADJUST.getAction())
                .periodMonths(periodMonths)
                .startTime(range.startTime()).endTime(range.endTime())
                .prevStartTime(prevStart).prevEndTime(prevEnd)
                .edition(dongle.getEdition() == null ? EDITION_DEFAULT : dongle.getEdition())
                .refunded(false)
                .syncStatus(MaxLabelDongleSyncStatusEnum.PENDING.getStatus())
                .operatorId(operatorId)
                .remark(StrUtil.maxLength(StrUtil.trim(reqVO.getReason()), 250))
                .build();
        licenseMapper.insert(license);
        dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getStartTime, range.startTime())
                .set(MaxLabelDongleDO::getExpireTime, range.endTime()));
        if (MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus())) {
            VirboxSyncResult result = safePublish(dongle.getLockNo(), range.startTime(), range.endTime(), license.getRemark());
            applySyncResult(dongle, license, result);
        }
        alertService.autoResolve(dongle.getLockNo(), MaxLabelDongleAlertTypeEnum.EXPIRING_SOON, "已续期/调整有效期");
        return toOperationResp(dongle);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminDongleOperationRespVO retrySync(Long id, Long operatorId) {
        MaxLabelDongleDO dongle = dongleMapper.selectByIdForUpdate(id);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        MaxLabelDongleLicenseDO latest = licenseMapper.selectLatestNonRefundedGrant(dongle.getId());
        VirboxSyncResult result;
        if (!MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus())) {
            result = safeRevoke(dongle.getLockNo(), "重试收回许可");
        } else if (dongle.getStartTime() != null && dongle.getExpireTime() != null) {
            result = safePublish(dongle.getLockNo(), dongle.getStartTime(), dongle.getExpireTime(),
                    latest == null ? null : latest.getRemark());
        } else {
            result = VirboxSyncResult.ok(null);
        }
        applySyncResult(dongle, latest, result);
        return toOperationResp(dongle);
    }

    @Override
    public PageResult<MaxLabelDongleDO> getPage(AdminDonglePageReqVO reqVO) {
        LambdaQueryWrapperX<MaxLabelDongleDO> query = new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .likeIfPresent(MaxLabelDongleDO::getLockNo, normalizeQueryLockNo(reqVO.getLockNo()))
                .eqIfPresent(MaxLabelDongleDO::getStatus, reqVO.getStatus())
                .eqIfPresent(MaxLabelDongleDO::getSyncStatus, reqVO.getSyncStatus())
                .orderByDesc(MaxLabelDongleDO::getId);
        if (Boolean.TRUE.equals(reqVO.getBound())) {
            query.isNotNull(MaxLabelDongleDO::getOwnerMemberId);
        } else if (Boolean.FALSE.equals(reqVO.getBound())) {
            query.isNull(MaxLabelDongleDO::getOwnerMemberId);
        }
        LocalDateTime now = LocalDateTime.now();
        if (reqVO.getExpireStart() != null) {
            query.ge(MaxLabelDongleDO::getExpireTime, reqVO.getExpireStart());
        }
        if (reqVO.getExpireEnd() != null) {
            query.le(MaxLabelDongleDO::getExpireTime, reqVO.getExpireEnd());
        }
        if (Boolean.TRUE.equals(reqVO.getExpiringSoon())) {
            query.gt(MaxLabelDongleDO::getExpireTime, now)
                    .le(MaxLabelDongleDO::getExpireTime, now.plusDays(properties.getExpireRemindDays()));
        }
        if (Boolean.TRUE.equals(reqVO.getExpired())) {
            query.isNotNull(MaxLabelDongleDO::getExpireTime).le(MaxLabelDongleDO::getExpireTime, now);
        }
        if (StrUtil.isNotBlank(reqVO.getOwnerMemberMobile())) {
            List<MemberUserDO> users = memberUserMapper.selectList(new LambdaQueryWrapperX<MemberUserDO>()
                    .like(MemberUserDO::getMobile, reqVO.getOwnerMemberMobile()));
            if (CollUtil.isEmpty(users)) {
                return new PageResult<>(List.of(), 0L);
            }
            query.in(MaxLabelDongleDO::getOwnerMemberId,
                    users.stream().map(MemberUserDO::getId).collect(Collectors.toSet()));
        }
        if (Boolean.TRUE.equals(reqVO.getHasAlert())) {
            List<MaxLabelDongleAlertDO> pending = alertMapper.selectList(new LambdaQueryWrapperX<MaxLabelDongleAlertDO>()
                    .eq(MaxLabelDongleAlertDO::getStatus, MaxLabelDongleAlertStatusEnum.PENDING.getStatus()));
            Set<String> lockNos = pending.stream().map(MaxLabelDongleAlertDO::getLockNo).collect(Collectors.toSet());
            if (lockNos.isEmpty()) {
                return new PageResult<>(List.of(), 0L);
            }
            query.in(MaxLabelDongleDO::getLockNo, lockNos);
        }
        return dongleMapper.selectPage(reqVO, query);
    }

    @Override
    public AdminDongleSummaryRespVO getSummary() {
        LocalDateTime now = LocalDateTime.now();
        AdminDongleSummaryRespVO resp = new AdminDongleSummaryRespVO();
        resp.setTotal(dongleMapper.selectCount(new LambdaQueryWrapperX<>()));
        resp.setNormal(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getStatus, MaxLabelDongleStatusEnum.NORMAL.getStatus())));
        resp.setDisabled(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getStatus, MaxLabelDongleStatusEnum.DISABLED.getStatus())));
        resp.setLost(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getStatus, MaxLabelDongleStatusEnum.LOST.getStatus())));
        resp.setUnbound(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .isNull(MaxLabelDongleDO::getOwnerMemberId)));
        resp.setUnauthorized(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .isNull(MaxLabelDongleDO::getExpireTime)));
        resp.setExpiringSoon(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .gt(MaxLabelDongleDO::getExpireTime, now)
                .le(MaxLabelDongleDO::getExpireTime, now.plusDays(properties.getExpireRemindDays()))));
        resp.setExpired(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .isNotNull(MaxLabelDongleDO::getExpireTime)
                .le(MaxLabelDongleDO::getExpireTime, now)));
        resp.setSyncFailed(dongleMapper.selectCount(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getSyncStatus, MaxLabelDongleSyncStatusEnum.FAILED.getStatus())));
        resp.setPendingAlerts(alertService.countPending());
        return resp;
    }

    @Override
    public MaxLabelDongleDO getDongle(Long id) {
        return dongleMapper.selectById(id);
    }

    @Override
    public List<MaxLabelDongleLicenseDO> getLicenses(Long dongleId) {
        return licenseMapper.selectListByDongleId(dongleId);
    }

    @Override
    public PageResult<MaxLabelDongleLicenseDO> getLicensePage(Long dongleId,
                                                              cn.iocoder.yudao.framework.common.pojo.PageParam pageParam) {
        return licenseMapper.selectPageByDongleId(pageParam, dongleId);
    }

    @Override
    public List<MaxLabelDongleBindLogDO> getBindLogs(Long dongleId) {
        return bindLogMapper.selectListByDongleId(dongleId);
    }

    @Override
    public List<MaxLabelDongleDO> getSimpleList(Long ownerMemberId) {
        return dongleMapper.selectList(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getOwnerMemberId, ownerMemberId)
                .eq(MaxLabelDongleDO::getStatus, MaxLabelDongleStatusEnum.NORMAL.getStatus())
                .orderByAsc(MaxLabelDongleDO::getExpireTime));
    }

    @Override
    public List<MaxLabelDongleDO> getMyDongles(Long memberId) {
        return dongleMapper.selectListByOwner(memberId);
    }

    // ==================== Member API ====================

    @Override
    public MemberDongleRespDTO getForMember(Long dongleId, Long memberId) {
        MaxLabelDongleDO dongle = dongleMapper.selectById(dongleId);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        if (dongle.getOwnerMemberId() == null) {
            throw exception(MEMBER_DONGLE_NOT_BOUND);
        }
        if (!Objects.equals(dongle.getOwnerMemberId(), memberId)) {
            throw exception(MEMBER_DONGLE_NOT_OWNER);
        }
        if (!MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus())) {
            throw exception(MEMBER_DONGLE_DISABLED);
        }
        return toDto(dongle);
    }

    @Override
    public MemberDongleRespDTO getDto(Long dongleId) {
        if (dongleId == null) {
            return null;
        }
        MaxLabelDongleDO dongle = dongleMapper.selectById(dongleId);
        return dongle == null ? null : toDto(dongle);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean grantByOrder(MemberDongleGrantReqDTO reqDTO) {
        validateGrantReq(reqDTO);
        MaxLabelDongleLicenseDO existing = licenseMapper.selectBySourceOrderItemId(reqDTO.getOrderItemId());
        if (existing != null) {
            return true;
        }
        MaxLabelDongleDO dongle = dongleMapper.selectByIdForUpdate(reqDTO.getDongleId());
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        if (dongle.getOwnerMemberId() == null) {
            throw exception(MEMBER_DONGLE_NOT_BOUND);
        }
        if (!Objects.equals(dongle.getOwnerMemberId(), reqDTO.getMemberId())) {
            throw exception(MEMBER_DONGLE_NOT_OWNER);
        }
        if (!MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus())) {
            throw exception(MEMBER_DONGLE_DISABLED);
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime prevStart = dongle.getStartTime();
        LocalDateTime prevEnd = dongle.getExpireTime();
        ValidityRange range = DongleValidityCalculator.extend(prevStart, prevEnd, now, reqDTO.getPeriodMonths());
        MaxLabelDongleLicenseDO license = MaxLabelDongleLicenseDO.builder()
                .dongleId(dongle.getId()).lockNo(dongle.getLockNo())
                .ownerMemberId(dongle.getOwnerMemberId())
                .action(MaxLabelDongleLicenseActionEnum.ORDER_RENEW.getAction())
                .periodMonths(reqDTO.getPeriodMonths())
                .startTime(range.startTime()).endTime(range.endTime())
                .prevStartTime(prevStart).prevEndTime(prevEnd)
                .edition(dongle.getEdition() == null ? EDITION_DEFAULT : dongle.getEdition())
                .sourceOrderId(reqDTO.getOrderId())
                .sourceOrderItemId(reqDTO.getOrderItemId())
                .sourceOrderNo(reqDTO.getOrderNo())
                .refunded(false)
                .syncStatus(MaxLabelDongleSyncStatusEnum.PENDING.getStatus())
                .remark(StrUtil.maxLength(StrUtil.blankToDefault(reqDTO.getRemark(), "订单续费"), 250))
                .build();
        try {
            licenseMapper.insert(license);
        } catch (DuplicateKeyException e) {
            return true;
        }
        dongle.setStartTime(range.startTime());
        dongle.setExpireTime(range.endTime());
        dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getStartTime, range.startTime())
                .set(MaxLabelDongleDO::getExpireTime, range.endTime()));
        VirboxSyncResult result = safePublish(dongle.getLockNo(), range.startTime(), range.endTime(), license.getRemark());
        applySyncResult(dongle, license, result);
        alertService.autoResolve(dongle.getLockNo(), MaxLabelDongleAlertTypeEnum.EXPIRING_SOON, "订单续费成功");
        return true;
    }

    @Override
    public boolean canRollbackByOrderItem(Long orderItemId) {
        MaxLabelDongleLicenseDO license = licenseMapper.selectBySourceOrderItemId(orderItemId);
        if (license == null) {
            return true;
        }
        if (Boolean.TRUE.equals(license.getRefunded())) {
            return false;
        }
        MaxLabelDongleLicenseDO latest = licenseMapper.selectLatestNonRefundedGrant(license.getDongleId());
        return latest != null && Objects.equals(latest.getId(), license.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rollbackByOrderItem(Long orderItemId, String reason) {
        MaxLabelDongleLicenseDO license = licenseMapper.selectBySourceOrderItemId(orderItemId);
        if (license == null) {
            return true;
        }
        if (Boolean.TRUE.equals(license.getRefunded())) {
            throw exception(MEMBER_DONGLE_REFUND_ALREADY);
        }
        MaxLabelDongleLicenseDO latest = licenseMapper.selectLatestNonRefundedGrant(license.getDongleId());
        if (latest == null || !Objects.equals(latest.getId(), license.getId())) {
            throw exception(MEMBER_DONGLE_REFUND_NOT_LATEST);
        }
        MaxLabelDongleDO dongle = dongleMapper.selectByIdForUpdate(license.getDongleId());
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        LocalDateTime restoreStart = license.getPrevStartTime();
        LocalDateTime restoreEnd = license.getPrevEndTime();
        dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getStartTime, restoreStart)
                .set(MaxLabelDongleDO::getExpireTime, restoreEnd));
        dongle.setStartTime(restoreStart);
        dongle.setExpireTime(restoreEnd);
        // 原流水标记已退款
        licenseMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleLicenseDO>()
                .eq(MaxLabelDongleLicenseDO::getId, license.getId())
                .set(MaxLabelDongleLicenseDO::getRefunded, true));
        LocalDateTime now = LocalDateTime.now();
        MaxLabelDongleLicenseDO rollback = MaxLabelDongleLicenseDO.builder()
                .dongleId(dongle.getId()).lockNo(dongle.getLockNo())
                .ownerMemberId(license.getOwnerMemberId())
                .action(MaxLabelDongleLicenseActionEnum.REFUND_ROLLBACK.getAction())
                .periodMonths(null)
                .startTime(restoreStart != null ? restoreStart : now)
                .endTime(restoreEnd != null ? restoreEnd : now)
                .prevStartTime(license.getStartTime()).prevEndTime(license.getEndTime())
                .edition(license.getEdition())
                .sourceOrderId(license.getSourceOrderId())
                .sourceOrderItemId(license.getSourceOrderItemId())
                .sourceOrderNo(license.getSourceOrderNo())
                .refunded(true)
                .syncStatus(MaxLabelDongleSyncStatusEnum.PENDING.getStatus())
                .remark(StrUtil.maxLength(StrUtil.blankToDefault(reason, "全额退款回滚"), 250))
                .build();
        licenseMapper.insert(rollback);
        VirboxSyncResult result;
        if (MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus())
                && restoreStart != null && restoreEnd != null) {
            result = safePublish(dongle.getLockNo(), restoreStart, restoreEnd, rollback.getRemark());
        } else if (MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus())) {
            result = safeRevoke(dongle.getLockNo(), rollback.getRemark());
        } else {
            result = VirboxSyncResult.ok(null);
        }
        applySyncResult(dongle, rollback, result);
        return true;
    }

    // ==================== 内部工具 ====================

    private MaxLabelDongleDO validateDongle(Long id) {
        MaxLabelDongleDO dongle = dongleMapper.selectById(id);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        return dongle;
    }

    private Integer validatePeriod(Integer periodMonths) {
        if (periodMonths == null || periodMonths <= 0 || periodMonths > 1200) {
            throw exception(MEMBER_DONGLE_PERIOD_INVALID);
        }
        return periodMonths;
    }

    private void validateGrantReq(MemberDongleGrantReqDTO reqDTO) {
        if (reqDTO == null || reqDTO.getDongleId() == null || reqDTO.getMemberId() == null
                || reqDTO.getOrderItemId() == null || reqDTO.getPeriodMonths() == null
                || reqDTO.getPeriodMonths() <= 0) {
            throw exception(MEMBER_DONGLE_PERIOD_INVALID);
        }
    }

    private VirboxSyncResult safePublish(String lockNo, LocalDateTime start, LocalDateTime end, String remark) {
        try {
            return virboxLicenseClient.publish(lockNo, start, end, remark);
        } catch (Exception e) {
            return VirboxSyncResult.fail("Virbox 调用异常：" + e.getClass().getSimpleName(), true);
        }
    }

    private VirboxSyncResult safeRevoke(String lockNo, String reason) {
        try {
            return virboxLicenseClient.revoke(lockNo, reason);
        } catch (Exception e) {
            return VirboxSyncResult.fail("Virbox 调用异常：" + e.getClass().getSimpleName(), true);
        }
    }

    private VirboxSyncResult safeRestore(String lockNo, LocalDateTime start, LocalDateTime end, String remark) {
        try {
            return virboxLicenseClient.restore(lockNo, start, end, remark);
        } catch (Exception e) {
            return VirboxSyncResult.fail("Virbox 调用异常：" + e.getClass().getSimpleName(), true);
        }
    }

    private void applySyncResult(MaxLabelDongleDO dongle, MaxLabelDongleLicenseDO license, VirboxSyncResult result) {
        LocalDateTime now = LocalDateTime.now();
        boolean success = result != null && result.isSuccess();
        String message = result == null ? "未知错误" : StrUtil.maxLength(StrUtil.blankToDefault(result.getMessage(), "同步失败"), 250);
        LambdaUpdateWrapper<MaxLabelDongleDO> dongleUpdate = new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getSyncStatus,
                        success ? MaxLabelDongleSyncStatusEnum.SUCCESS.getStatus()
                                : MaxLabelDongleSyncStatusEnum.FAILED.getStatus())
                .set(MaxLabelDongleDO::getSyncError, success ? null : message);
        if (success) {
            dongleUpdate.set(MaxLabelDongleDO::getSyncTime, now);
            String remoteRef = result.getRemoteRef();
            if (StrUtil.isNotBlank(remoteRef)) {
                dongle.setVirboxLicenseId(remoteRef);
                dongleUpdate.set(MaxLabelDongleDO::getVirboxLicenseId, remoteRef);
            }
        }
        dongleMapper.update(null, dongleUpdate);
        dongle.setSyncStatus(success ? MaxLabelDongleSyncStatusEnum.SUCCESS.getStatus()
                : MaxLabelDongleSyncStatusEnum.FAILED.getStatus());
        dongle.setSyncError(success ? null : message);
        if (success) {
            dongle.setSyncTime(now);
        }
        if (license != null) {
            licenseMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleLicenseDO>()
                    .eq(MaxLabelDongleLicenseDO::getId, license.getId())
                    .set(MaxLabelDongleLicenseDO::getSyncStatus,
                            success ? MaxLabelDongleSyncStatusEnum.SUCCESS.getStatus()
                                    : MaxLabelDongleSyncStatusEnum.FAILED.getStatus())
                    .set(MaxLabelDongleLicenseDO::getSyncError, success ? null : message)
                    .set(MaxLabelDongleLicenseDO::getSyncTime, now));
            license.setSyncStatus(success ? MaxLabelDongleSyncStatusEnum.SUCCESS.getStatus()
                    : MaxLabelDongleSyncStatusEnum.FAILED.getStatus());
            license.setSyncError(success ? null : message);
            license.setSyncTime(now);
        }
        if (success) {
            alertService.autoResolve(dongle.getLockNo(), MaxLabelDongleAlertTypeEnum.SYNC_FAILED, "Virbox 同步已成功");
        } else {
            alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                    MaxLabelDongleAlertTypeEnum.SYNC_FAILED, message);
        }
    }

    private AdminDongleOperationRespVO toOperationResp(MaxLabelDongleDO dongle) {
        return AdminDongleOperationRespVO.builder()
                .id(dongle.getId())
                .expireTime(dongle.getExpireTime())
                .syncStatus(dongle.getSyncStatus())
                .syncError(dongle.getSyncError())
                .syncTime(dongle.getSyncTime())
                .build();
    }

    private MemberDongleRespDTO toDto(MaxLabelDongleDO dongle) {
        MemberDongleRespDTO dto = new MemberDongleRespDTO();
        dto.setId(dongle.getId());
        dto.setLockNo(dongle.getLockNo());
        dto.setOwnerMemberId(dongle.getOwnerMemberId());
        dto.setStatus(dongle.getStatus());
        dto.setEdition(dongle.getEdition());
        dto.setStartTime(dongle.getStartTime());
        dto.setExpireTime(dongle.getExpireTime());
        return dto;
    }

    private String normalizeQueryLockNo(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        return raw.replaceAll("\\s+", "").toUpperCase(java.util.Locale.ROOT);
    }

}
