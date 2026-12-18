package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗绑定日志 Response VO")
@Data
public class AdminDongleBindLogRespVO {

    private Long id;
    private Long dongleId;
    private String lockNo;
    private Integer action;
    private String actionName;
    private Long fromMemberId;
    private Long toMemberId;
    private Long operatorId;
    private String reason;
    private LocalDateTime createTime;

}
