package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 加密狗状态变更 Request VO")
@Data
public class AdminDongleStatusReqVO {

    @NotNull(message = "编号不能为空")
    private Long id;

    @NotNull(message = "状态不能为空")
    private Integer status;

    private String reason;

}
