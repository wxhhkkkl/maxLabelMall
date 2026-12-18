package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗告警 Response VO")
@Data
public class AdminDongleAlertRespVO {

    private Long id;
    private Long dongleId;
    private String lockNo;
    private Long ownerMemberId;
    private String ownerMemberMobile;
    private String alertType;
    private String alertTypeName;
    private Integer severity;
    private String detail;
    private Integer occurCount;
    private LocalDateTime firstTime;
    private LocalDateTime lastTime;
    private Integer status;
    private String statusName;
    private Long resolvedBy;
    private LocalDateTime resolvedTime;
    private String resolveRemark;
    private Boolean autoResolved;

}
