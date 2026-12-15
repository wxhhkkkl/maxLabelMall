package cn.iocoder.yudao.module.member.controller.app.org.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "用户 App - 企业认证提交 Request VO")
@Data
public class AppMemberOrgCertSubmitReqVO {

    @Schema(description = "企业名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "南京路桥机械有限公司")
    @NotBlank(message = "请填写企业名称")
    @Size(max = 128, message = "企业名称不能超过 128 个字符")
    private String enterpriseName;

    @Schema(description = "统一社会信用代码（18 位，大小写不敏感）", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "91320104660690975E")
    @NotBlank(message = "请填写统一社会信用代码")
    @Pattern(regexp = "^[0-9A-Za-z]{18}$", message = "统一社会信用代码应为 18 位数字或字母")
    private String creditCode;

    @Schema(description = "联系人姓名（选填）", example = "张三")
    @Size(max = 64, message = "联系人姓名不能超过 64 个字符")
    private String contactName;

}
