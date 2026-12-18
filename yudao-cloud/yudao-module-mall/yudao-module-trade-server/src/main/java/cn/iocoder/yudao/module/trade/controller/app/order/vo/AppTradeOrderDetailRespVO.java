package cn.iocoder.yudao.module.trade.controller.app.order.vo;

import cn.iocoder.yudao.module.trade.controller.app.invoice.vo.AppOrderInvoiceRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.item.AppTradeOrderItemRespVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "用户 App - 订单交易的明细 Response VO")
@Data
public class AppTradeOrderDetailRespVO {

    // ========== 订单基本信息 ==========

    @Schema(description = "订单编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long id;

    @Schema(description = "订单流水号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1146347329394184195")
    private String no;

    @Schema(description = "订单类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "0")
    private Integer type;

    @Schema(description = "下单时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    /**
     * 对公转账信息（008）。**不是对公单时为 null** —— 前端据此渲染「待收款」区块
     */
    @Schema(description = "对公转账信息（不是对公单时为 null）")
    private AppOrderOfflinePayRespVO offlinePay;

    /**
     * 印刷定制（014）：**不是定制单时为 null** —— 前端据此渲染定制要求区块
     */
    @Schema(description = "是否定制订单")
    private Boolean customization;

    @Schema(description = "定制要求（不是定制单时为 null）")
    private AppCustomizationDetailRespVO customizationDetail;

    @Schema(description = "用户备注", requiredMode = Schema.RequiredMode.REQUIRED, example = "你猜")
    private String userRemark;

    @Schema(description = "订单状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Integer status;

    @Schema(description = "购买的商品数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    private Integer productCount;

    @Schema(description = "订单完成时间")
    private LocalDateTime finishTime;

    @Schema(description = "订单取消时间")
    private LocalDateTime cancelTime;

    @Schema(description = "是否评价", requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    private Boolean commentStatus;

    // ========== 价格 + 支付基本信息 ==========

    @Schema(description = "是否已支付", requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    private Boolean payStatus;

    @Schema(description = "支付订单编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long payOrderId;

    @Schema(description = "付款时间")
    private LocalDateTime payTime;

    @Schema(description = "付款超时时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime payExpireTime;

    @Schema(description = "支付渠道", example = "wx_lite_pay")
    private String payChannelCode;
    @Schema(description = "支付渠道名", example = "微信小程序支付")
    private String payChannelName;

    @Schema(description = "商品原价（总）", requiredMode = Schema.RequiredMode.REQUIRED, example = "1000")
    private Integer totalPrice;

    @Schema(description = "订单优惠（总）", requiredMode = Schema.RequiredMode.REQUIRED, example = "100")
    private Integer discountPrice;

    @Schema(description = "运费金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "100")
    private Integer deliveryPrice;

    @Schema(description = "订单调价（总）", requiredMode = Schema.RequiredMode.REQUIRED, example = "100")
    private Integer adjustPrice;

    @Schema(description = "应付金额（总）", requiredMode = Schema.RequiredMode.REQUIRED, example = "1000")
    private Integer payPrice;

    // ========== 收件 + 物流基本信息 ==========

    @Schema(description = "配送方式", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Integer deliveryType;

    /**
     * 是否企业授权订单（012 / Q79）。**用户端不允许申请退款** ——
     * 前端据此隐藏「申请退款」入口，后端在售后创建时同样会拒绝。
     */
    @Schema(description = "是否企业授权订单（用户端不支持退款）", example = "false")
    private Boolean enterprise;

    /**
     * 是否个人会员订阅订单（2026-10-27）。**用户端不允许申请退款** ——
     * 前端据此隐藏「申请退款」入口，后端在售后创建时同样会拒绝。
     */
    @Schema(description = "是否个人会员订阅订单（用户端不支持退款）", example = "false")
    private Boolean subscription;

    @Schema(description = "是否加密狗授权订单（用户端不支持退款）", example = "false")
    private Boolean dongle;

    @Schema(description = "加密狗编号（加密狗授权订单）", example = "1")
    private Long maxlabelDongleId;

    /**
     * 是否客服代下单（2026-11-06）。为 true 时：
     * ① C 端显示「客服代下单」中性标识；② 隐藏取消与退款入口；③ 后端在会员取消/售后入口拒绝。
     * 不暴露代下单的运营身份。
     */
    @Schema(description = "是否客服代下单", example = "false")
    private Boolean agentCreated;

    /** 能否「再次购买」：仅普通商品单；定制 / 企业授权 / 订阅单为 false */
    @Schema(description = "是否可以再次购买（仅普通商品单）", example = "true")
    private Boolean canReorder;

    @Schema(description = "发货物流公司编号", example = "10")
    private Long logisticsId;

    @Schema(description = "发货物流名称", example = "顺丰快递")
    private String logisticsName;

    @Schema(description = "发货物流单号", example = "1024")
    private String logisticsNo;

    @Schema(description = "发货时间")
    private LocalDateTime deliveryTime;

    @Schema(description = "收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "收件人名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "张三")
    private String receiverName;

    @Schema(description = "收件人手机", requiredMode = Schema.RequiredMode.REQUIRED, example = "13800138000")
    private String receiverMobile;

    @Schema(description = "收件人地区编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "110000")
    private Integer receiverAreaId;

    @Schema(description = "收件人地区名字", requiredMode = Schema.RequiredMode.REQUIRED, example = "上海 上海市 普陀区")
    private String receiverAreaName;

    @Schema(description = "收件人详细地址", requiredMode = Schema.RequiredMode.REQUIRED, example = "中关村大街 1 号")
    private String receiverDetailAddress;

    @Schema(description = "自提门店编号", example = "1088")
    private Long pickUpStoreId;

    @Schema(description = "自提核销码", example = "40964096")
    private String pickUpVerifyCode;

    // ========== 售后基本信息 ==========

    @Schema(description = "售后状态", example = "0")
    private Integer refundStatus;

    @Schema(description = "退款金额，单位：分", example = "100")
    private Integer refundPrice;

    // ========== 营销基本信息 ==========

    @Schema(description = "优惠劵编号", example = "1024")
    private Long couponId;

    @Schema(description = "优惠劵减免金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "100")
    private Integer couponPrice;

    @Schema(description = "积分抵扣的金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "100")
    private Integer pointPrice;

    @Schema(description = "VIP 减免金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "888")
    private Integer vipPrice;

    @Schema(description = "拼团记录编号", example = "100")
    private Long combinationRecordId;

    /**
     * 订单项数组
     */
    private List<AppTradeOrderItemRespVO> items;

    /**
     * 开票信息（006）
     *
     * ⚠️ **没有申请开票时为 `null`**（不是空对象）—— 前端据此决定"整块不渲染"
     * 还是"给申请开票入口"（FR-176 的四态）
     */
    private AppOrderInvoiceRespVO invoice;

}
