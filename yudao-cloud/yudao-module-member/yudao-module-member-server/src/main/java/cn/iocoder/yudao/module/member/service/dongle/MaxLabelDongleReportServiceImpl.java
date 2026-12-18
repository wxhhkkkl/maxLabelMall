package cn.iocoder.yudao.module.member.service.dongle;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleDetailRespVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportReqVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportRespVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleRespVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleAlertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleLicenseDO;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleAlertMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleLicenseMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleMapper;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertTypeEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleLicenseActionEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleStatusEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleSyncStatusEnum;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxLicenseClient;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxLicenseInfo;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_DONGLE_NOT_EXISTS;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_DONGLE_NOT_OWNER;

@Slf4j
@Service
@Validated
public class MaxLabelDongleReportServiceImpl implements MaxLabelDongleReportService {

    @Resource
    private MaxLabelDongleMapper dongleMapper;
    @Resource
    private MaxLabelDongleLicenseMapper licenseMapper;
    @Resource
    private MaxLabelDongleAlertMapper alertMapper;
    @Resource
    private MaxLabelDongleService dongleService;
    @Resource
    private MaxLabelDongleAlertService alertService;
    @Resource
    private VirboxLicenseClient virboxLicenseClient;
    @Resource
    private MaxLabelDongleProperties properties;

    @Override
    public AppDongleReportRespVO report(AppDongleReportReqVO reqVO, Long loginMemberId) {
        AppDongleReportRespVO resp = new AppDongleReportRespVO();
        resp.setDeny(false);
        resp.setRefreshRequired(false);
        resp.setMessage("");
        String lockNo = DongleValidityCalculator.normalizeLockNo(reqVO.getLockNo());
        if (lockNo == null) {
            resp.setStatus("UNKNOWN");
            resp.setMessage("锁号格式不正确");
            return resp;
        }
        MaxLabelDongleDO dongle = dongleMapper.selectByLockNo(lockNo);
        if (dongle == null) {
            alertService.record(lockNo, null, null, MaxLabelDongleAlertTypeEnum.UNKNOWN_DONGLE,
                    "桌面端上报的锁号未在商城登记：" + lockNo);
            resp.setStatus("UNKNOWN");
            resp.setMessage("加密狗未登记，请联系客服");
            return resp;
        }
        LocalDateTime now = LocalDateTime.now();
        Long previousMemberId = dongle.getLastReportMemberId();

        // 更新上报信息（登录会员以令牌为准，匿名上报不覆盖已有会员）
        LambdaUpdateWrapper<MaxLabelDongleDO> update = new LambdaUpdateWrapper<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getId, dongle.getId())
                .set(MaxLabelDongleDO::getLastReportTime, now)
                .set(MaxLabelDongleDO::getLastReportValid, Boolean.TRUE.equals(reqVO.getLicenseValid()))
                .set(MaxLabelDongleDO::getLastReportExpireTime, reqVO.getLicenseExpireTime())
                .set(MaxLabelDongleDO::getLastReportAppVersion,
                        StrUtil.maxLength(StrUtil.blankToDefault(reqVO.getAppVersion(), ""), 31));
        if (loginMemberId != null) {
            update.set(MaxLabelDongleDO::getLastReportMemberId, loginMemberId);
        }
        dongleMapper.update(null, update);

        // 停用/挂失：在线拒绝，并记录告警
        if (!MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus())) {
            alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                    MaxLabelDongleAlertTypeEnum.DISABLED_DONGLE_USED,
                    "锁状态=" + MaxLabelDongleStatusEnum.nameOf(dongle.getStatus()) + "，但桌面端仍上报");
            resp.setStatus("DISABLED");
            resp.setDeny(true);
            resp.setExpectedExpireTime(dongle.getExpireTime());
            resp.setMessage("加密狗已停用或挂失，请联系客服");
            return resp;
        }

        // 多账号 / 非绑定会员
        if (loginMemberId != null && dongle.getOwnerMemberId() != null
                && !Objects.equals(loginMemberId, dongle.getOwnerMemberId())) {
            alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                    MaxLabelDongleAlertTypeEnum.MULTI_ACCOUNT,
                    "上报登录会员(" + loginMemberId + ")非绑定会员(" + dongle.getOwnerMemberId() + ")");
        } else if (loginMemberId != null && previousMemberId != null
                && !Objects.equals(loginMemberId, previousMemberId)) {
            alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                    MaxLabelDongleAlertTypeEnum.MULTI_ACCOUNT,
                    "同一把锁出现不同登录会员：" + previousMemberId + " -> " + loginMemberId);
        }

        boolean mallAuthorized = dongle.getExpireTime() != null;
        boolean mallExpired = mallAuthorized && !dongle.getExpireTime().isAfter(now);
        boolean localValid = Boolean.TRUE.equals(reqVO.getLicenseValid());
        LocalDateTime localExpire = reqVO.getLicenseExpireTime();
        boolean mismatch = false;
        boolean refreshRequired = false;

        if (mallAuthorized && !mallExpired && !localValid) {
            mismatch = true;
            alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                    MaxLabelDongleAlertTypeEnum.LICENSE_MISMATCH,
                    "商城授权有效(至 " + dongle.getExpireTime() + ")，但锁内上报无效");
        } else if (mallAuthorized && !mallExpired && localValid) {
            if (localExpire != null && !sameWithinGrace(localExpire, dongle.getExpireTime())) {
                mismatch = true;
                refreshRequired = true;
                alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                        MaxLabelDongleAlertTypeEnum.LICENSE_MISMATCH,
                        "锁内到期=" + localExpire + "，商城期望=" + dongle.getExpireTime());
            } else if (localExpire == null) {
                refreshRequired = true;
            } else {
                dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                        .eq(MaxLabelDongleDO::getId, dongle.getId())
                        .set(MaxLabelDongleDO::getLastRefreshTime, now));
                alertService.autoResolve(dongle.getLockNo(),
                        MaxLabelDongleAlertTypeEnum.REFRESH_OVERDUE, "锁内到期时间已与商城一致");
            }
        } else if (!mallAuthorized && localValid) {
            mismatch = true;
            refreshRequired = true;
            alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                    MaxLabelDongleAlertTypeEnum.LICENSE_MISMATCH,
                    "商城未授权，但锁内上报有效");
        } else if (mallExpired && localValid) {
            mismatch = true;
            alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                    MaxLabelDongleAlertTypeEnum.LICENSE_MISMATCH,
                    "商城授权已过期(" + dongle.getExpireTime() + ")，但锁内仍有效");
        }

        resp.setStatus(mismatch ? "MISMATCH" : (mallExpired ? "EXPIRED" : "OK"));
        resp.setExpectedExpireTime(dongle.getExpireTime());
        resp.setRefreshRequired(refreshRequired);
        if (refreshRequired) {
            resp.setMessage("续费/授权已变更，请联网刷新加密狗");
        } else if (mismatch) {
            resp.setMessage("锁内授权与商城记录不一致，请联系客服");
        } else if (mallExpired) {
            resp.setMessage("加密狗授权已过期，请续费");
        }
        return resp;
    }

    @Override
    public List<AppDongleRespVO> getMyDongles(Long memberId) {
        List<MaxLabelDongleDO> dongles = dongleService.getMyDongles(memberId);
        List<AppDongleRespVO> result = new ArrayList<>(dongles.size());
        for (MaxLabelDongleDO dongle : dongles) {
            result.add(toAppResp(dongle));
        }
        return result;
    }

    @Override
    public AppDongleDetailRespVO getMyDongleDetail(Long memberId, Long id) {
        MaxLabelDongleDO dongle = dongleMapper.selectById(id);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        if (!Objects.equals(dongle.getOwnerMemberId(), memberId)) {
            throw exception(MEMBER_DONGLE_NOT_OWNER);
        }
        AppDongleDetailRespVO resp = new AppDongleDetailRespVO();
        fillAppResp(resp, dongle);
        resp.setRefreshGuidance(properties.getReportGuidance());
        List<AppDongleDetailRespVO.AppDongleLicenseRespVO> licenses = licenseMapper
                .selectListByDongleId(dongle.getId()).stream().limit(10).map(license -> {
                    AppDongleDetailRespVO.AppDongleLicenseRespVO vo = new AppDongleDetailRespVO.AppDongleLicenseRespVO();
                    vo.setAction(license.getAction());
                    vo.setActionName(MaxLabelDongleLicenseActionEnum.nameOf(license.getAction()));
                    vo.setStartTime(license.getStartTime());
                    vo.setEndTime(license.getEndTime());
                    vo.setCreateTime(license.getCreateTime());
                    vo.setRemark(license.getRemark());
                    return vo;
                }).toList();
        resp.setRecentLicenses(licenses);
        return resp;
    }

    @Override
    public void scanExpiringAndOverdue() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime remindBefore = now.plusDays(properties.getExpireRemindDays());
        // 1. 到期提醒 / 已过期
        List<MaxLabelDongleDO> expiring = dongleMapper.selectList(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .isNotNull(MaxLabelDongleDO::getExpireTime)
                .le(MaxLabelDongleDO::getExpireTime, remindBefore));
        for (MaxLabelDongleDO dongle : expiring) {
            if (DongleValidityCalculator.isExpired(dongle.getExpireTime(), now)) {
                alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                        MaxLabelDongleAlertTypeEnum.EXPIRING_SOON,
                        "授权已过期（到期时间 " + DongleValidityCalculator.displayEndDate(dongle.getExpireTime()) + "）");
            } else {
                long days = DongleValidityCalculator.remainingDays(dongle.getExpireTime(), now);
                alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                        MaxLabelDongleAlertTypeEnum.EXPIRING_SOON,
                        "即将到期（到期日 " + DongleValidityCalculator.displayEndDate(dongle.getExpireTime())
                                + "，剩余 " + days + " 天）");
            }
        }
        // 收敛已续期/已不在提醒窗口内的到期提醒
        for (MaxLabelDongleAlertDO alert : alertMapper.selectPendingListByType(
                MaxLabelDongleAlertTypeEnum.EXPIRING_SOON.getType())) {
            MaxLabelDongleDO dongle = dongleMapper.selectByLockNo(alert.getLockNo());
            if (dongle == null || dongle.getExpireTime() == null
                    || dongle.getExpireTime().isAfter(remindBefore)) {
                alertService.autoResolve(alert.getLockNo(), MaxLabelDongleAlertTypeEnum.EXPIRING_SOON, "已续期或不再临近到期");
            }
        }
        // 2. 续费/调整后超时未刷新
        LocalDateTime overdueBefore = now.minusHours(properties.getRefreshOverdueHours());
        List<MaxLabelDongleDO> synced = dongleMapper.selectList(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getSyncStatus, MaxLabelDongleSyncStatusEnum.SUCCESS.getStatus())
                .isNotNull(MaxLabelDongleDO::getSyncTime)
                .le(MaxLabelDongleDO::getSyncTime, overdueBefore));
        for (MaxLabelDongleDO dongle : synced) {
            if (dongle.getExpireTime() == null
                    || sameWithinGrace(dongle.getLastReportExpireTime(), dongle.getExpireTime())) {
                alertService.autoResolve(dongle.getLockNo(), MaxLabelDongleAlertTypeEnum.REFRESH_OVERDUE,
                        "锁内到期时间已确认");
                continue;
            }
            // 可选：向 Virbox 查询升级结果作为辅助确认
            boolean confirmed = false;
            try {
                VirboxLicenseInfo info = virboxLicenseClient.queryLicense(dongle.getLockNo());
                if (info != null && Objects.equals(info.getStatus(), 0)
                        && sameWithinGrace(info.getEndTime(), dongle.getExpireTime())) {
                    confirmed = true;
                }
            } catch (Exception ignored) {
                // 查询失败不影响主判断
            }
            if (confirmed) {
                dongleMapper.update(null, new LambdaUpdateWrapper<MaxLabelDongleDO>()
                        .eq(MaxLabelDongleDO::getId, dongle.getId())
                        .set(MaxLabelDongleDO::getLastRefreshTime, now));
                alertService.autoResolve(dongle.getLockNo(), MaxLabelDongleAlertTypeEnum.REFRESH_OVERDUE,
                        "Virbox 查询确认许可已升级");
            } else {
                alertService.record(dongle.getLockNo(), dongle.getId(), dongle.getOwnerMemberId(),
                        MaxLabelDongleAlertTypeEnum.REFRESH_OVERDUE,
                        "商城期望到期 " + dongle.getExpireTime() + "，锁内上报 "
                                + (dongle.getLastReportExpireTime() == null ? "未上报" : dongle.getLastReportExpireTime())
                                + "，已超过 " + properties.getRefreshOverdueHours() + " 小时未确认刷新");
            }
        }
    }

    @Override
    public void retryFailedSync() {
        List<MaxLabelDongleDO> failed = dongleMapper.selectList(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getSyncStatus, MaxLabelDongleSyncStatusEnum.FAILED.getStatus())
                .orderByAsc(MaxLabelDongleDO::getId)
                .last("LIMIT 20"));
        for (MaxLabelDongleDO dongle : failed) {
            try {
                dongleService.retrySync(dongle.getId(), null);
            } catch (Exception e) {
                log.warn("[retryFailedSync][锁({}) 重试同步异常：{}]", dongle.getLockNo(), e.getClass().getSimpleName());
            }
        }
    }

    private AppDongleRespVO toAppResp(MaxLabelDongleDO dongle) {
        AppDongleRespVO resp = new AppDongleRespVO();
        fillAppResp(resp, dongle);
        return resp;
    }

    private void fillAppResp(AppDongleRespVO resp, MaxLabelDongleDO dongle) {
        LocalDateTime now = LocalDateTime.now();
        resp.setId(dongle.getId());
        resp.setLockNo(dongle.getLockNo());
        resp.setStatus(dongle.getStatus());
        resp.setStatusName(MaxLabelDongleStatusEnum.nameOf(dongle.getStatus()));
        resp.setStartTime(dongle.getStartTime());
        resp.setExpireTime(dongle.getExpireTime());
        resp.setExpireDate(DongleValidityCalculator.displayEndDate(dongle.getExpireTime()));
        resp.setRemainingDays(DongleValidityCalculator.remainingDays(dongle.getExpireTime(), now));
        boolean authorized = dongle.getExpireTime() != null;
        boolean expired = authorized && DongleValidityCalculator.isExpired(dongle.getExpireTime(), now);
        boolean expiringSoon = authorized && !expired
                && !dongle.getExpireTime().isAfter(now.plusDays(properties.getExpireRemindDays()));
        boolean refreshPending = authorized && (dongle.getLastReportExpireTime() == null
                || !sameWithinGrace(dongle.getLastReportExpireTime(), dongle.getExpireTime()));
        boolean normal = MaxLabelDongleStatusEnum.NORMAL.getStatus().equals(dongle.getStatus());
        resp.setAuthorized(authorized);
        resp.setExpired(expired);
        resp.setExpiringSoon(expiringSoon);
        resp.setRefreshPending(refreshPending);
        resp.setLastRefreshTime(dongle.getLastRefreshTime());
        resp.setSyncStatus(dongle.getSyncStatus());
        resp.setRenewable(normal);
        String notice = "";
        if (MaxLabelDongleStatusEnum.DISABLED.getStatus().equals(dongle.getStatus())) {
            notice = "加密狗已停用，请联系客服";
        } else if (MaxLabelDongleStatusEnum.LOST.getStatus().equals(dongle.getStatus())) {
            notice = "加密狗已挂失，请联系客服";
        } else if (!authorized) {
            notice = "加密狗未授权，请联系客服";
        } else if (expired) {
            notice = "授权已过期，请续费后按指引刷新";
        } else if (refreshPending) {
            notice = "授权已变更，请按指引联网刷新加密狗";
        } else if (expiringSoon) {
            notice = "授权即将到期，请及时续费";
        }
        resp.setNotice(notice);
    }

    private boolean sameWithinGrace(LocalDateTime a, LocalDateTime b) {
        if (a == null || b == null) {
            return false;
        }
        long seconds = Math.abs(Duration.between(a, b).getSeconds());
        return seconds <= (long) properties.getMismatchGraceHours() * 3600;
    }

}
