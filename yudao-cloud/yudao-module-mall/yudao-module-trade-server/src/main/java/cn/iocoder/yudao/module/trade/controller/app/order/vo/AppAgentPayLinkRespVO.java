package cn.iocoder.yudao.module.trade.controller.app.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户 APP - 代客订单微信支付链接详情 Response VO（051）
 *
 * 公开接口：拿到链接的任何人可查看与支付，因此只返回订单号、商品、金额与状态，
 * **不返回**客户姓名、手机号、地址等隐私信息。
 */
@Schema(description = "用户 APP - 代客订单微信支付链接详情 Response VO")
@Data
public class AppAgentPayLinkRespVO {

    @Schema(description = "订单号", requiredMode = Schema.RequiredMode.REQUIRED, example = "O202612030001")
    private String orderNo;

    @Schema(description = "应付金额，单位：分", requiredMode = Schema.RequiredMode.REQUIRED, example = "2600")
    private Integer payPrice;

    @Schema(description = "订单状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "0")
    private Integer orderStatus;

    @Schema(description = "是否已支付", requiredMode = Schema.RequiredMode.REQUIRED, example = "false")
    private Boolean payStatus;

    @Schema(description = "支付截止时间（订单创建时间 + 支付超时配置）")
    private LocalDateTime expireTime;

    @Schema(description = "商品项")
    private List<Item> items;

    @Data
    @Schema(description = "用户 APP - 代客订单微信支付链接商品项")
    public static class Item {

        @Schema(description = "商品名称", example = "热敏标签纸")
        private String spuName;

        @Schema(description = "规格文案", example = "颜色：红色 / 尺寸：大")
        private String propertiesText;

        @Schema(description = "数量", example = "2")
        private Integer count;

        @Schema(description = "订单项实付金额，单位：分", example = "2000")
        private Integer payPrice;

    }

}
