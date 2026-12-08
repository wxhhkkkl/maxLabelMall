package cn.iocoder.yudao.module.trade.controller.app.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 用户 APP - 代客订单微信支付链接提交 Request VO（051）
 *
 * `code` / `state` 来自公众号网页授权回跳地址；支付人无需登录。
 */
@Schema(description = "用户 APP - 代客订单微信支付链接提交 Request VO")
@Data
public class AppAgentPayLinkSubmitReqVO {

    @Schema(description = "支付链接令牌", requiredMode = Schema.RequiredMode.REQUIRED, example = "8f14e45fceea167a5a36dedd4bea2543")
    @NotBlank(message = "支付链接令牌不能为空")
    private String token;

    @Schema(description = "公众号网页授权 code", requiredMode = Schema.RequiredMode.REQUIRED, example = "CODE")
    @NotBlank(message = "授权 code 不能为空")
    private String code;

    @Schema(description = "公众号网页授权 state", requiredMode = Schema.RequiredMode.REQUIRED, example = "STATE")
    @NotBlank(message = "授权 state 不能为空")
    private String state;

}
