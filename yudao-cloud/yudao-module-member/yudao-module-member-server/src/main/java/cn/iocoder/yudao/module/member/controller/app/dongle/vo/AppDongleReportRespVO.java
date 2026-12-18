package cn.iocoder.yudao.module.member.controller.app.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "用户 App - 桌面端加密狗上报 Response VO")
@Data
public class AppDongleReportRespVO {

    /** OK / UNKNOWN / DISABLED / EXPIRED / MISMATCH */
    private String status;
    private Boolean deny;
    private LocalDateTime expectedExpireTime;
    private Boolean refreshRequired;
    private String message;

}
