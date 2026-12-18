package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗直接续费/调整 Request VO")
@Data
public class AdminDongleGrantReqVO {

    @NotNull(message = "编号不能为空")
    private Long id;

    /** PERIOD / SET_TIME */
    private String grantMode;

    private Integer periodMonths;

    private LocalDateTime startTime;
    private LocalDateTime expireTime;

    private String reason;

}
