package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 修改加密狗备注 Request VO")
@Data
public class AdminDongleUpdateReqVO {

    @NotNull(message = "编号不能为空")
    private Long id;

    private String remark;

}
