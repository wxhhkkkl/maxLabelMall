package cn.iocoder.yudao.module.member.service.dongle.virbox;

import java.time.LocalDateTime;

/**
 * Virbox 云签硬件锁适配器（026）
 */
public interface VirboxLicenseClient {

    /** 下发/覆盖锁许可（首期授权、续费、设置有效期） */
    VirboxSyncResult publish(String shellNumber, LocalDateTime startTime, LocalDateTime endTime, String remark);

    /** 收回锁许可（停用/挂失：删除许可 + 锁定） */
    VirboxSyncResult revoke(String shellNumber, String reason);

    /** 恢复锁许可（解锁 + 重新下发当前有效期） */
    VirboxSyncResult restore(String shellNumber, LocalDateTime startTime, LocalDateTime endTime, String remark);

    /** 开启在线自动升级（失败不阻断主流程） */
    void ensureAutoUpgrade(String shellNumber);

    /** 查询锁许可详情（排障/刷新确认；失败返回 null） */
    VirboxLicenseInfo queryLicense(String shellNumber);

}
