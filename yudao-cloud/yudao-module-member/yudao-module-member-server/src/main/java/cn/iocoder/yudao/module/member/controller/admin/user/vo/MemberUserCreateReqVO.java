package cn.iocoder.yudao.module.member.controller.admin.user.vo;

import cn.iocoder.yudao.framework.common.validation.Mobile;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理后台 - 会员用户创建 Request VO
 *
 * 后台代客户注册账户：用户名写入会员昵称（member_user.nickname），
 * 客户之后可用「手机号 + 初始密码」或「手机号 + 短信验证码」登录。
 */
@Schema(description = "管理后台 - 会员用户创建 Request VO")
@Data
public class MemberUserCreateReqVO {

    @Schema(description = "用户名（写入会员昵称）", requiredMode = Schema.RequiredMode.REQUIRED, example = "李四")
    @NotBlank(message = "用户名不能为空")
    @Size(max = 30, message = "用户名长度不能超过 30 个字符")
    private String nickname;

    @Schema(description = "手机号", requiredMode = Schema.RequiredMode.REQUIRED, example = "15601691300")
    @NotBlank(message = "手机号不能为空")
    @Mobile
    private String mobile;

    @Schema(description = "公司名称", example = "某某印刷厂")
    @Size(max = 64, message = "公司名称长度不能超过 64 个字符")
    private String company;

    @Schema(description = "初始密码", requiredMode = Schema.RequiredMode.REQUIRED, example = "123456")
    @NotBlank(message = "初始密码不能为空")
    @Size(min = 4, max = 16, message = "密码长度为 4-16 位")
    private String password;

}
