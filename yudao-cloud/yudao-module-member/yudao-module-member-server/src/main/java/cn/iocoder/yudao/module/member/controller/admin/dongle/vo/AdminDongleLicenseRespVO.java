package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗授权流水 Response VO")
@Data
public class AdminDongleLicenseRespVO {

    private Long id;
    private Long dongleId;
    private String lockNo;
    private Long ownerMemberId;
    private Integer action;
    private String actionName;
    private Integer periodMonths;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime prevStartTime;
    private LocalDateTime prevEndTime;
    private String edition;
    private Long sourceOrderId;
    private String sourceOrderNo;
    private Boolean refunded;
    private Integer syncStatus;
    private LocalDateTime syncTime;
    private String syncError;
    private Long operatorId;
    private String remark;
    private LocalDateTime createTime;

}
