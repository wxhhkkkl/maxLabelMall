package cn.iocoder.yudao.module.member.controller.admin.orgcert.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 企业认证审核 Request VO")
@Data
public class AdminMemberOrgCertReviewReqVO {

    @Schema(description = "申请编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "21")
    @NotNull(message = "申请编号不能为空")
    private Long id;

    /** 通过时忽略；驳回时必填 */
    @Schema(description = "驳回原因（驳回时必填）", example = "信用代码与营业执照不一致")
    private String reason;

}
