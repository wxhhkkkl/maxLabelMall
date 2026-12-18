package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 处理加密狗告警 Request VO")
@Data
public class AdminDongleAlertHandleReqVO {

    @NotNull(message = "编号不能为空")
    private Long id;

    /** HANDLE / IGNORE */
    @NotBlank(message = "处理动作不能为空")
    private String action;

    private String remark;

}
