package cn.iocoder.yudao.module.trade.controller.app.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 用户 APP - 代客订单微信支付链接提交 Response VO（051）
 *
 * `displayContent` 是微信公众号 JSAPI 下单参数（JSON 字符串），前端交给
 * `WeixinJSBridge.invoke('getBrandWCPayRequest')` 唤起收银台。
 */
@Schema(description = "用户 APP - 代客订单微信支付链接提交 Response VO")
@Data
@Accessors(chain = true)
public class AppAgentPayLinkSubmitRespVO {

    @Schema(description = "支付单状态", example = "10")
    private Integer status;

    @Schema(description = "展示模式", example = "app")
    private String displayMode;

    @Schema(description = "展示内容（JSAPI 下单参数 JSON）")
    private String displayContent;

}
