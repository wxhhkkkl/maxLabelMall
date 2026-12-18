package cn.iocoder.yudao.module.member.service.dongle.virbox;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Virbox 硬件锁许可详情（dlm/getLicenseDetail 摘要）
 */
@Data
public class VirboxLicenseInfo {

    private String licGuid;
    private String shellNumber;
    /** 0 正常 1 被删除 */
    private Integer status;
    private Boolean isForever;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 0/1 未升级 2 升级成功 3 升级失败 4 跳过升级 */
    private Integer upgradeStatus;
    private String failedMsg;

}
