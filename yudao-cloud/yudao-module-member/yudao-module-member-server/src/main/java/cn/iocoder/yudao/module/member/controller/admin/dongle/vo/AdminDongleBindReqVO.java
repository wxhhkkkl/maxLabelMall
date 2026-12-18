package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 加密狗绑定/解绑 Request VO")
@Data
public class AdminDongleBindReqVO {

    @NotNull(message = "编号不能为空")
    private Long id;

    /** 为空表示解绑 */
    private Long memberId;

    private String reason;

}
