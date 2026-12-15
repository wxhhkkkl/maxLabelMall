package cn.iocoder.yudao.module.trade.controller.app.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "用户 App - 企业版席位价格预览 Response VO")
@Data
public class AppEnterpriseSeatPriceRespVO {

    @Schema(description = "SKU 编号", example = "517")
    private Long skuId;

    @Schema(description = "席位数", example = "6")
    private Integer seats;

    @Schema(description = "单位原价（分）= SKU 当前售价", example = "16000")
    private Integer unitPrice;

    @Schema(description = "原价合计（分）", example = "96000")
    private Integer originalPrice;

    @Schema(description = "席位优惠（分）", example = "12000")
    private Integer discountPrice;

    @Schema(description = "应付金额（分）", example = "84000")
    private Integer payPrice;

    @Schema(description = "规则说明", example = "5 席 ¥680/年、10 席 ¥1280/年；其他席位数按 ¥160/席/年")
    private String ruleTip;

}
