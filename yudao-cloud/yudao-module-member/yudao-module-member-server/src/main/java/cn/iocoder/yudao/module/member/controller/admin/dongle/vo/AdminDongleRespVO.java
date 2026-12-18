package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗 Response VO")
@Data
public class AdminDongleRespVO {

    private Long id;
    private String lockNo;
    private Long ownerMemberId;
    private String ownerMemberMobile;
    private String ownerMemberNickname;
    private Integer status;
    private String statusName;
    private LocalDateTime startTime;
    private LocalDateTime expireTime;
    private LocalDate expireDate;
    private Long remainingDays;
    private Boolean expiringSoon;
    private Boolean expired;
    private Integer syncStatus;
    private LocalDateTime syncTime;
    private String syncError;
    private LocalDateTime lastReportTime;
    private Boolean lastReportValid;
    private LocalDateTime lastReportExpireTime;
    private LocalDateTime lastRefreshTime;
    private Long pendingAlertCount;
    private String remark;
    private String virboxLicenseId;
    private String lastReportAppVersion;

}
