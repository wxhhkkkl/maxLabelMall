package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 登记加密狗 Request VO")
@Data
public class AdminDongleCreateReqVO {

    @NotBlank(message = "锁号不能为空")
    private String lockNo;

    private Long ownerMemberId;

    /** NONE / PERIOD / SET_TIME */
    private String grantMode;

    private Integer periodMonths;

    private LocalDateTime startTime;
    private LocalDateTime expireTime;

    private String remark;
    private String reason;

}
