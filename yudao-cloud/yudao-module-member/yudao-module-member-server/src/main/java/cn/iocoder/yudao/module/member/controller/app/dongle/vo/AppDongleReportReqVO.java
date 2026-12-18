package cn.iocoder.yudao.module.member.controller.app.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "用户 App - 桌面端加密狗上报 Request VO")
@Data
public class AppDongleReportReqVO {

    @NotBlank(message = "锁号不能为空")
    private String lockNo;

    @NotNull(message = "授权状态不能为空")
    private Boolean licenseValid;

    private LocalDateTime licenseExpireTime;

    private String appVersion;

    /** 客户端时间（仅留痕，判断用服务器时间） */
    private LocalDateTime reportTime;

}
