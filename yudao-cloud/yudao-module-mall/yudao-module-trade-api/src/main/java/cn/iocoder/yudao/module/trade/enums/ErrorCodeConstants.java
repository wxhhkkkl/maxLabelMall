package cn.iocoder.yudao.module.trade.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Trade 错误码枚举类
 * trade 系统，使用 1-011-000-000 段
 *
 * @author LeeYan9
 * @since 2022-08-26
 */
public interface ErrorCodeConstants {

    // ========== Order 模块 1-011-000-000 ==========
    ErrorCode ORDER_ITEM_NOT_FOUND = new ErrorCode(1_011_000_010, "交易订单项不存在");
    ErrorCode ORDER_NOT_FOUND = new ErrorCode(1_011_000_011, "交易订单不存在");
    ErrorCode ORDER_ITEM_UPDATE_AFTER_SALE_STATUS_FAIL = new ErrorCode(1_011_000_012, "交易订单项更新售后状态失败，请重试");
    ErrorCode ORDER_UPDATE_PAID_STATUS_NOT_UNPAID = new ErrorCode(1_011_000_013, "交易订单更新支付状态失败，订单不是【未支付】状态");
    ErrorCode ORDER_UPDATE_PAID_FAIL_PAY_ORDER_ID_ERROR = new ErrorCode(1_011_000_014, "交易订单更新支付状态失败，支付单编号不匹配");
    ErrorCode ORDER_UPDATE_PAID_FAIL_PAY_ORDER_STATUS_NOT_SUCCESS = new ErrorCode(1_011_000_015, "交易订单更新支付状态失败，支付单状态不是【支付成功】状态");
    ErrorCode ORDER_UPDATE_PAID_FAIL_PAY_PRICE_NOT_MATCH = new ErrorCode(1_011_000_016, "交易订单更新支付状态失败，支付单金额不匹配");
    ErrorCode ORDER_DELIVERY_FAIL_STATUS_NOT_UNDELIVERED = new ErrorCode(1_011_000_017, "交易订单发货失败，订单不是【待发货】状态");
    ErrorCode ORDER_RECEIVE_FAIL_STATUS_NOT_DELIVERED = new ErrorCode(1_011_000_018, "交易订单收货失败，订单不是【待收货】状态");
    ErrorCode ORDER_COMMENT_FAIL_STATUS_NOT_COMPLETED = new ErrorCode(1_011_000_019, "创建交易订单项的评价失败，订单不是【已完成】状态");
    ErrorCode ORDER_COMMENT_STATUS_NOT_FALSE = new ErrorCode(1_011_000_020, "创建交易订单项的评价失败，订单已评价");
    ErrorCode ORDER_DELIVERY_FAIL_REFUND_STATUS_NOT_NONE = new ErrorCode(1_011_000_021, "交易订单发货失败，订单已退款或部分退款");
    ErrorCode ORDER_DELIVERY_FAIL_COMBINATION_RECORD_STATUS_NOT_SUCCESS = new ErrorCode(1_011_000_022, "交易订单发货失败，拼团未成功");
    ErrorCode ORDER_DELIVERY_FAIL_BARGAIN_RECORD_STATUS_NOT_SUCCESS = new ErrorCode(1_011_000_023, "交易订单发货失败，砍价未成功");
    ErrorCode ORDER_DELIVERY_FAIL_DELIVERY_TYPE_NOT_EXPRESS = new ErrorCode(1_011_000_024, "交易订单发货失败，发货类型不是快递");
    ErrorCode ORDER_DELIVERY_FROM_ADDRESS_REQUIRED = new ErrorCode(1_011_000_025, "发货地址不能为空");
    ErrorCode ORDER_CANCEL_FAIL_STATUS_NOT_UNPAID = new ErrorCode(1_011_000_025, "交易订单取消失败，订单不是【待支付】状态");
    ErrorCode ORDER_UPDATE_PRICE_FAIL_PAID = new ErrorCode(1_011_000_026, "支付订单调价失败，原因：支付订单已付款,不能调价");
    ErrorCode ORDER_UPDATE_PRICE_FAIL_PRICE_ERROR = new ErrorCode(1_011_000_028, "支付订单调价失败，原因：调整后支付价格不能小于 0.01 元");
    ErrorCode ORDER_DELETE_FAIL_STATUS = new ErrorCode(1_011_000_029, "交易订单删除失败，只有【已取消】或【已完成】的订单可以删除");
    ErrorCode ORDER_RECEIVE_FAIL_DELIVERY_TYPE_NOT_PICK_UP = new ErrorCode(1_011_000_030, "交易订单自提失败，收货方式不是【用户自提】");
    ErrorCode ORDER_UPDATE_ADDRESS_FAIL_STATUS_NOT_DELIVERED = new ErrorCode(1_011_000_031, "交易订单修改收货地址失败，原因：订单不是【待发货】状态");
    ErrorCode ORDER_CREATE_FAIL_EXIST_UNPAID = new ErrorCode(1_011_000_032, "交易订单创建失败，原因：存在未付款订单");
    ErrorCode ORDER_CANCEL_PAID_FAIL = new ErrorCode(1_011_000_033, "交易订单取消支付失败，原因：订单不是【{}】状态");
    ErrorCode ORDER_UPDATE_PAID_ORDER_REFUNDED_FAIL_REFUND_NOT_FOUND = new ErrorCode(1_011_000_034, "交易订单更新支付订单退款状态失败，原因：退款单不存在");
    ErrorCode ORDER_UPDATE_PAID_ORDER_REFUNDED_FAIL_REFUND_STATUS_NOT_SUCCESS = new ErrorCode(1_011_000_035, "交易订单更新支付订单退款状态失败，原因：退款单状态不是【退款成功】");
    ErrorCode ORDER_PICK_UP_FAIL_NOT_VERIFY_USER = new ErrorCode(1_011_000_036, "交易订单自提失败，原因：你没有核销该门店订单的权限");
    ErrorCode ORDER_PICK_UP_FAIL_COMBINATION_NOT_SUCCESS = new ErrorCode(1_011_000_037, "交易订单自提失败，原因：商品拼团记录不是【成功】状态");
    ErrorCode ORDER_CREATE_FAIL_INSUFFICIENT_USER_POINTS = new ErrorCode(1_011_000_038, "交易订单创建失败，原因：用户积分不足");
    ErrorCode ORDER_PICK_UP_FAIL_STATUS_NOT_UNDELIVERED = new ErrorCode(1_011_000_039, "交易订单自提失败，订单不是【待核销】状态");

    // ========== After Sale 模块 1-011-000-100 ==========
    ErrorCode AFTER_SALE_NOT_FOUND = new ErrorCode(1_011_000_100, "售后单不存在");
    ErrorCode AFTER_SALE_CREATE_FAIL_REFUND_PRICE_ERROR = new ErrorCode(1_011_000_101, "申请退款金额错误");
    ErrorCode AFTER_SALE_CREATE_FAIL_ORDER_STATUS_CANCELED = new ErrorCode(1_011_000_102, "订单已关闭，无法申请售后");
    ErrorCode AFTER_SALE_CREATE_FAIL_ORDER_STATUS_NO_PAID = new ErrorCode(1_011_000_103, "订单未支付，无法申请售后");
    ErrorCode AFTER_SALE_CREATE_FAIL_ORDER_STATUS_NO_DELIVERED = new ErrorCode(1_011_000_104, "订单未发货，无法申请【退货退款】售后");
    ErrorCode AFTER_SALE_CREATE_FAIL_ORDER_ITEM_APPLIED = new ErrorCode(1_011_000_105, "订单项已申请售后，无法重复申请");
    ErrorCode AFTER_SALE_AUDIT_FAIL_STATUS_NOT_APPLY = new ErrorCode(1_011_000_106, "审批失败，售后状态不处于审批中");
    ErrorCode AFTER_SALE_UPDATE_STATUS_FAIL = new ErrorCode(1_011_000_107, "操作售后单失败，请刷新后重试");
    ErrorCode AFTER_SALE_DELIVERY_FAIL_STATUS_NOT_SELLER_AGREE = new ErrorCode(1_011_000_108, "退货失败，售后单状态不处于【待买家退货】");
    ErrorCode AFTER_SALE_CONFIRM_FAIL_STATUS_NOT_BUYER_DELIVERY = new ErrorCode(1_011_000_109, "确认收货失败，售后单状态不处于【待确认收货】");
    ErrorCode AFTER_SALE_REFUND_FAIL_STATUS_NOT_WAIT_REFUND = new ErrorCode(1_011_000_110, "退款失败，售后单状态不是【待退款】");
    ErrorCode AFTER_SALE_REFUND_FAIL_REFUND_NOT_FOUND = new ErrorCode(1_011_000_111, "退款失败，退款单不存在");
    ErrorCode AFTER_SALE_REFUND_FAIL_REFUND_NOT_SUCCESS_OR_FAILURE = new ErrorCode(1_011_000_112, "退款失败，退款单未退款");
    ErrorCode AFTER_SALE_REFUND_FAIL_REFUND_PRICE_NOT_MATCH = new ErrorCode(1_011_000_113, "退款失败，退款金额不匹配");
    ErrorCode AFTER_SALE_REFUND_FAIL_REFUND_ORDER_ID_ERROR = new ErrorCode(1_011_000_114, "退款失败，退款单不匹配");
    ErrorCode AFTER_SALE_CANCEL_FAIL_STATUS_NOT_APPLY_OR_AGREE_OR_BUYER_DELIVERY =
            new ErrorCode(1_011_000_115, "取消售后单失败，售后单状态不是【待审核】或【卖家同意】或【商家待收货】");
    ErrorCode AFTER_SALE_CREATE_FAIL_ORDER_STATUS_COMBINATION_IN_PROGRESS = new ErrorCode(1_011_000_116, "订单拼团中，无法申请售后");
    // 008 对公转账：下单时只需要判"要不要走线下"，别的渠道是**支付时**才选的
    ErrorCode ORDER_CREATE_FAIL_PAY_CHANNEL_CODE_INVALID = new ErrorCode(1_011_000_117, "支付渠道不正确：下单时仅支持「对公转账」，其余渠道请在支付时选择");
    ErrorCode ORDER_CREATE_FAIL_OFFLINE_PAY_DISABLED = new ErrorCode(1_011_000_118, "对公转账已关闭，暂时无法使用");
    // 008 确认收款（财务动作）
    ErrorCode ORDER_CONFIRM_OFFLINE_PAID_FAIL_NOT_OFFLINE_ORDER = new ErrorCode(1_011_000_119, "该订单不是对公转账订单，无法确认收款");
    /** 已收款（含重复提交）—— 幂等的边界：第二次提交就该报这个，而不是再记一遍 */
    ErrorCode ORDER_CONFIRM_OFFLINE_PAID_FAIL_ALREADY_PAID = new ErrorCode(1_011_000_120, "该订单已收款，请勿重复确认");
    ErrorCode ORDER_CONFIRM_OFFLINE_PAID_FAIL_CANCELED = new ErrorCode(1_011_000_121, "订单已取消，无法确认收款");

    // ========== Cart 模块 1-011-002-000 ==========
    ErrorCode CARD_ITEM_NOT_FOUND = new ErrorCode(1_011_002_000, "购物车项不存在");

    // ========== Price 相关 1-011-003-000 ============
    ErrorCode PRICE_CALCULATE_PAY_PRICE_ILLEGAL = new ErrorCode(1_011_003_000, "支付价格计算异常，原因：价格小于等于 0");
    ErrorCode PRICE_CALCULATE_DELIVERY_PRICE_TEMPLATE_NOT_FOUND = new ErrorCode(1_011_003_001, "计算快递运费异常，找不到对应的运费模板");
    ErrorCode PRICE_CALCULATE_COUPON_NOT_MATCH_NORMAL_ORDER = new ErrorCode(1_011_003_002, "参与秒杀、拼团、砍价的营销商品，无法使用优惠劵");
    ErrorCode PRICE_CALCULATE_SECKILL_TOTAL_LIMIT_COUNT = new ErrorCode(1_011_003_003, "参与秒杀的商品，超过了秒杀总限购数量");
    ErrorCode PRICE_CALCULATE_POINT_TOTAL_LIMIT_COUNT = new ErrorCode(1_011_003_004, "参与积分活动的商品，超过了积分活动商品总限购数量");
    ErrorCode PRICE_CALCULATE_DELIVERY_PRICE_TYPE_ILLEGAL = new ErrorCode(1_011_003_005, "计算快递运费异常，配送方式不匹配");
    ErrorCode PRICE_CALCULATE_COUPON_CAN_NOT_USE = new ErrorCode(1_011_003_006, "该优惠劵无法使用，原因：{}」");

    // ========== 物流 Express 模块 1-011-004-000 ==========
    ErrorCode EXPRESS_NOT_EXISTS = new ErrorCode(1_011_004_000, "快递公司不存在");
    ErrorCode EXPRESS_CODE_DUPLICATE = new ErrorCode(1_011_004_001, "已经存在该编码的快递公司");
    ErrorCode EXPRESS_CLIENT_NOT_PROVIDE = new ErrorCode(1_011_004_002, "需要接入快递服务商，比如【快递100】");
    ErrorCode EXPRESS_STATUS_NOT_ENABLE = new ErrorCode(1_011_004_003, "快递公司未启用");

    ErrorCode EXPRESS_API_QUERY_ERROR = new ErrorCode(1_011_004_101, "快递查询接口异常");
    // ⚠️ 文案**不含第三方原文**：三方原因只进服务端日志（FR-259 / FR-274）
    ErrorCode EXPRESS_API_QUERY_FAILED = new ErrorCode(1_011_004_102, "暂时无法获取物流信息，请稍后重试");
    // 快递公司没有可用的快递100 编码（如「安能」分不清产品线）—— 前端显示「暂不支持查询」
    ErrorCode EXPRESS_QUERY_NOT_SUPPORTED = new ErrorCode(1_011_004_103, "该快递公司暂不支持物流查询");
    // 物流地图：未配置发货地址/地图模板，或订单缺少收件地区
    ErrorCode EXPRESS_MAP_NOT_CONFIGURED = new ErrorCode(1_011_004_104, "物流地图未配置发货地址");
    ErrorCode EXPRESS_MAP_NOT_AVAILABLE = new ErrorCode(1_011_004_105, "该订单无法生成物流地图");

    // ========== 物流 Template 模块 1-011-005-000 ==========
    ErrorCode EXPRESS_TEMPLATE_NAME_DUPLICATE = new ErrorCode(1_011_005_000, "已经存在该运费模板名");
    ErrorCode EXPRESS_TEMPLATE_NOT_EXISTS = new ErrorCode(1_011_005_001, "运费模板不存在");

    // ==========  物流 PICK_UP 模块 1-011-006-000 ==========
    ErrorCode PICK_UP_STORE_NOT_EXISTS = new ErrorCode(1_011_006_000, "自提门店不存在");
    ErrorCode PICK_UP_STORE_STAFF_NOT_EXISTS = new ErrorCode(1_011_006_000, "自提门店店员不存在");

    // ========== 分销用户 模块 1-011-007-000 ==========
    ErrorCode BROKERAGE_USER_NOT_EXISTS = new ErrorCode(1_011_007_000, "分销用户不存在");
    ErrorCode BROKERAGE_USER_FROZEN_PRICE_NOT_ENOUGH = new ErrorCode(1_011_007_001, "用户冻结佣金({})数量不足");
    ErrorCode BROKERAGE_BIND_SELF = new ErrorCode(1_011_007_002, "不能绑定自己");
    ErrorCode BROKERAGE_BIND_USER_NOT_ENABLED = new ErrorCode(1_011_007_003, "绑定用户没有推广资格");
    ErrorCode BROKERAGE_BIND_CONDITION_ADMIN = new ErrorCode(1_011_007_004, "仅可在后台绑定推广员");
    ErrorCode BROKERAGE_BIND_MODE_REGISTER = new ErrorCode(1_011_007_005, "只有在注册时可以绑定");
    ErrorCode BROKERAGE_BIND_OVERRIDE = new ErrorCode(1_011_007_006, "已绑定了推广人");
    ErrorCode BROKERAGE_BIND_LOOP = new ErrorCode(1_011_007_007, "下级不能绑定自己的上级");
    ErrorCode BROKERAGE_USER_LEVEL_NOT_SUPPORT = new ErrorCode(1_011_007_008, "目前只支持 level 小于等于 2");
    ErrorCode BROKERAGE_CREATE_USER_EXISTS = new ErrorCode(1_011_007_009, "分销用户已存在");

    // ========== 分销提现 模块 1-011-008-000 ==========
    ErrorCode BROKERAGE_WITHDRAW_NOT_EXISTS = new ErrorCode(1_011_008_000, "佣金提现记录不存在");
    ErrorCode BROKERAGE_WITHDRAW_STATUS_NOT_AUDITING = new ErrorCode(1_011_008_001, "佣金提现记录状态不是审核中");
    ErrorCode BROKERAGE_WITHDRAW_MIN_PRICE = new ErrorCode(1_011_008_002, "提现金额不能低于 {} 元");
    ErrorCode BROKERAGE_WITHDRAW_USER_BALANCE_NOT_ENOUGH = new ErrorCode(1_011_008_003, "您当前最多可提现 {} 元");
    ErrorCode BROKERAGE_WITHDRAW_UPDATE_STATUS_FAIL_PAY_TRANSFER_ID_ERROR = new ErrorCode(1_011_008_005, "提现单更新转账状态失败，转账单不匹配");
    ErrorCode BROKERAGE_WITHDRAW_UPDATE_STATUS_FAIL_PAY_TRANSFER_STATUS_NOT_SUCCESS_OR_CLOSED = new ErrorCode(1_011_008_006, "提现单更新转账状态失败，转账单状态不是成功或关闭状态");
    ErrorCode BROKERAGE_WITHDRAW_UPDATE_STATUS_FAIL_PAY_PRICE_NOT_MATCH = new ErrorCode(1_011_008_007, "提现单更新转账状态失败，转账单金额不匹配");
    ErrorCode BROKERAGE_WITHDRAW_UPDATE_STATUS_FAIL_PAY_MERCHANT_EXISTS = new ErrorCode(1_011_008_008, "提现单更新转账状态失败，转账单的商户订单不匹配");
    ErrorCode BROKERAGE_WITHDRAW_UPDATE_STATUS_FAIL_PAY_CHANNEL_NOT_MATCH = new ErrorCode(1_011_008_009, "提现单更新转账状态失败，转账渠道不匹配");

    // ========== 开票 模块 1-011-009-000 ==========
    // 申请：下单时提交 / 订单详情补开，两处共用同一套校验（InvoiceValidator）
    ErrorCode INVOICE_ORDER_NOT_PAID = new ErrorCode(1_011_009_000, "订单还未支付，付款后可申请开票");
    ErrorCode INVOICE_ORDER_CANCELED = new ErrorCode(1_011_009_001, "订单已取消，无法申请开票");
    ErrorCode INVOICE_ORDER_AMOUNT_ZERO = new ErrorCode(1_011_009_002, "本单实付金额为 0，无需开票");
    ErrorCode INVOICE_ORDER_EXISTS = new ErrorCode(1_011_009_003, "该订单已提交过开票申请");
    ErrorCode INVOICE_TYPE_INVALID = new ErrorCode(1_011_009_004, "发票类型不正确");
    /** 必填项缺失，占位符是字段名（例如「纳税人识别号」）—— 报错要**指明缺哪一项**（FR-156） */
    ErrorCode INVOICE_TITLE_FIELD_REQUIRED = new ErrorCode(1_011_009_005, "{} 不能为空");
    ErrorCode INVOICE_TAX_NO_INVALID = new ErrorCode(1_011_009_006, "纳税人识别号格式不正确（应为 15 / 18 / 20 位数字或大写字母）");
    ErrorCode INVOICE_TITLE_KIND_INVALID = new ErrorCode(1_011_009_007, "抬头类型不正确");
    ErrorCode INVOICE_TITLE_KIND_PERSONAL_SPECIAL = new ErrorCode(1_011_009_008, "增值税专用发票只能开给企业，个人抬头请改选电子普通发票或收据");
    ErrorCode INVOICE_EMAIL_INVALID = new ErrorCode(1_011_009_009, "邮箱格式不正确");
    // 抬头簿
    ErrorCode INVOICE_TITLE_NOT_FOUND = new ErrorCode(1_011_009_020, "发票抬头不存在");
    // 后台开具
    ErrorCode INVOICE_NOT_FOUND = new ErrorCode(1_011_009_040, "开票申请不存在");
    ErrorCode INVOICE_ISSUE_FAIL_STATUS_CANCELED = new ErrorCode(1_011_009_041, "该开票申请已作废，不能开具");
    ErrorCode INVOICE_FILE_TYPE_NOT_ALLOWED = new ErrorCode(1_011_009_042, "发票文件格式不支持，只允许 PDF 或图片（jpg / jpeg / png）");
    ErrorCode INVOICE_ISSUE_FAIL_ORDER_NOT_PAID = new ErrorCode(1_011_009_043, "订单还未支付，不能开具发票");
    // 后台代客户改开票信息
    ErrorCode INVOICE_UPDATE_FAIL_STATUS_NOT_WAITING = new ErrorCode(1_011_009_044, "只有待开票的申请可以修改发票信息");

    // ========== MaxLabel 企业授权订单 1-011-010-000 ==========
    ErrorCode ENTERPRISE_ORDER_BUYER_NOT_ADMIN = new ErrorCode(1_011_010_000, "仅企业管理员可购买企业授权");
    ErrorCode ENTERPRISE_ORDER_INVOICE_TITLE_REQUIRED = new ErrorCode(1_011_010_001, "企业授权订单必须使用企业类型的发票抬头");
    ErrorCode ENTERPRISE_PRODUCT_NOT_AVAILABLE = new ErrorCode(1_011_010_002, "企业商品仅可由企业管理员在企业中心购买");
    // 企业授权订单**用户端不允许退款**（Q79）：运营后台仍保留人工退款通道
    ErrorCode ENTERPRISE_ORDER_REFUND_NOT_SUPPORTED = new ErrorCode(1_011_010_003, "企业授权订单不支持退款，如有特殊情况请联系平台处理");
    // 个人会员订阅订单**用户端同样不允许退款**（2026-10-27）：后台人工通道保留
    ErrorCode SUBSCRIPTION_ORDER_REFUND_NOT_SUPPORTED = new ErrorCode(1_011_010_004, "会员订阅订单不支持退款，如有特殊情况请联系平台处理");
    ErrorCode DONGLE_ORDER_REFUND_NOT_SUPPORTED = new ErrorCode(1_011_010_007, "加密狗授权订单不支持退款，如有特殊情况请联系平台处理");
    ErrorCode DONGLE_ORDER_SINGLE_ONLY = new ErrorCode(1_011_010_008, "加密狗授权订单需单独下单且数量为 1");
    ErrorCode DONGLE_ORDER_LOCK_REQUIRED = new ErrorCode(1_011_010_009, "请选择要续费的加密狗");
    // 商品浏览等级（019）：不可见商品的加购 / 结算 / 下单统一提示，不泄露商品存在性
    ErrorCode PRODUCT_SPU_NOT_VISIBLE = new ErrorCode(1_011_010_005, "商品不存在或不可购买");
    // 授权订单退款权益回滚（2026-12-16）：只允许退最近一期
    ErrorCode LICENSE_ORDER_REFUND_NOT_LATEST = new ErrorCode(1_011_010_006, "授权订单只能退最近一期，请先处理后续订单或权益变更");

    // ========== 印刷定制 1-011-011-000 ==========
    ErrorCode CUSTOMIZATION_MATERIAL_NOT_AVAILABLE = new ErrorCode(1_011_011_000, "该材质不存在或已停用");
    ErrorCode CUSTOMIZATION_SPEC_OUT_OF_RANGE = new ErrorCode(1_011_011_001, "尺寸或数量超出该材质的允许范围");
    ErrorCode CUSTOMIZATION_AREA_NOT_MATCHED = new ErrorCode(1_011_011_002, "当前面积没有对应的计价区间，请联系客服");
    ErrorCode CUSTOMIZATION_AREA_RULE_INVALID = new ErrorCode(1_011_011_003, "面积区间配置不合法（重叠、倒挂或断档）");
    ErrorCode CUSTOMIZATION_FILE_INVALID = new ErrorCode(1_011_011_004, "设计文件不合规（数量 1~5、PDF/AI/CDR/JPG/PNG、单文件不超过 16MB）");
    ErrorCode CUSTOMIZATION_PRICE_CHANGED = new ErrorCode(1_011_011_005, "价格已更新，请确认后重新提交");
    ErrorCode CUSTOMIZATION_ORDER_SUBMIT_TOO_FAST = new ErrorCode(1_011_011_006, "请勿重复提交，请稍后再试");

    // ========== 代客下单 1-011-012-000 ==========
    ErrorCode AGENT_ORDER_CUSTOMER_NOT_FOUND = new ErrorCode(1_011_012_000, "目标客户不存在");
    ErrorCode AGENT_ORDER_CUSTOMER_DISABLED = new ErrorCode(1_011_012_001, "目标客户已被禁用，无法代客下单");
    ErrorCode AGENT_ORDER_PICKUP_NOT_SUPPORTED = new ErrorCode(1_011_012_002, "该商品仅支持门店自提，暂不支持代客下单");
    ErrorCode AGENT_ORDER_CHANNEL_NOT_SUPPORTED = new ErrorCode(1_011_012_003, "代客下单仅支持微信扫码、支付宝扫码与对公转账");
    ErrorCode AGENT_ORDER_PAY_FAIL_NOT_AGENT_ORDER = new ErrorCode(1_011_012_004, "该订单不是代客订单，无法在后台发起支付");
    ErrorCode AGENT_ORDER_PAY_FAIL_STATUS = new ErrorCode(1_011_012_005, "订单当前状态不可发起支付");
    ErrorCode AGENT_ORDER_CANCEL_NOT_SUPPORTED = new ErrorCode(1_011_012_006, "代客订单不支持客户自行取消，请联系客服");
    ErrorCode AGENT_ORDER_AFTER_SALE_NOT_SUPPORTED = new ErrorCode(1_011_012_007, "代客订单不支持客户自助退款，请联系客服处理");
    ErrorCode AGENT_ORDER_CUSTOMIZATION_NOT_SUPPORTED = new ErrorCode(1_011_012_009, "印刷定制商品不支持代客下单，请让客户在 C 端使用定制向导");
    ErrorCode AGENT_ORDER_ADDRESS_REQUIRED = new ErrorCode(1_011_012_010, "请选择客户的收货地址；客户没有地址时，请先在 C 端添加");
    ErrorCode AGENT_ORDER_PAY_LINK_INVALID = new ErrorCode(1_011_012_011, "支付链接无效或已失效");
    ErrorCode AGENT_ORDER_PAY_LINK_AUTH_FAIL = new ErrorCode(1_011_012_012, "微信授权失败，请重新打开链接");
    ErrorCode AGENT_ORDER_PAY_LINK_STATUS_INVALID = new ErrorCode(1_011_012_013, "订单当前状态不可支付");
    ErrorCode AGENT_ORDER_PAY_LINK_AMOUNT_ZERO = new ErrorCode(1_011_012_014, "订单应付金额为 0，无需生成支付链接");
    ErrorCode AGENT_ORDER_PAY_LINK_OFFLINE_CONFLICT = new ErrorCode(1_011_012_015, "对公转账订单不能生成微信支付链接");

    // ========== 客户服务 1-011-013-000 ==========
    ErrorCode CUSTOMER_SERVICE_TICKET_NOT_EXISTS = new ErrorCode(1_011_013_000, "工单不存在");
    ErrorCode CUSTOMER_SERVICE_TICKET_HANDLED = new ErrorCode(1_011_013_001, "该工单已处理，请勿重复操作");
    ErrorCode CUSTOMER_SERVICE_REPAIR_NOT_EXISTS = new ErrorCode(1_011_013_002, "维修申请不存在");
    ErrorCode CUSTOMER_SERVICE_REPAIR_STATUS_INVALID = new ErrorCode(1_011_013_003, "当前状态不允许该操作");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_EXISTS = new ErrorCode(1_011_013_004, "该维修申请已生成维修订单，请勿重复开单");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_NOT_EXISTS = new ErrorCode(1_011_013_005, "维修订单不存在");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_NOT_PAYABLE = new ErrorCode(1_011_013_006, "该维修订单当前不可支付");
    ErrorCode CUSTOMER_SERVICE_REPAIR_NOT_PAID = new ErrorCode(1_011_013_007, "请先完成支付后再寄件");
    ErrorCode CUSTOMER_SERVICE_REPAIR_NOT_SHIPPABLE = new ErrorCode(1_011_013_008, "当前状态不允许标记已寄出");
    ErrorCode CUSTOMER_SERVICE_REPAIR_SHIP_NO_REQUIRED = new ErrorCode(1_011_013_009, "请填写寄出运单号");
    ErrorCode CUSTOMER_SERVICE_OFFLINE_NOT_ALLOWED = new ErrorCode(1_011_013_010, "当前未开启对公转账");
    ErrorCode CUSTOMER_SERVICE_OFFLINE_CONFIRM_FAIL = new ErrorCode(1_011_013_011, "该维修订单不在待确认收款状态");
    ErrorCode CUSTOMER_SERVICE_ADDRESS_NOT_CONFIGURED = new ErrorCode(1_011_013_012, "回收邮寄地址尚未配置，请联系客服");
    ErrorCode CUSTOMER_SERVICE_FILE_INVALID = new ErrorCode(1_011_013_013, "图片不合规（最多 5 张，仅 JPG/PNG/WEBP，单张不超过 10MB）");
    ErrorCode CUSTOMER_SERVICE_MEMBER_NOT_EXISTS = new ErrorCode(1_011_013_014, "会员不存在，无法代建工单");
    ErrorCode CUSTOMER_SERVICE_TICKET_INVALID = new ErrorCode(1_011_013_015, "工单内容不合法：请检查类型、内容（1~1000 字）与 11 位联系手机号");
    ErrorCode CUSTOMER_SERVICE_TICKET_HANDLE_REMARK_REQUIRED = new ErrorCode(1_011_013_016, "请填写处理说明（不超过 500 字）");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_PAID_REFUND_FIRST = new ErrorCode(1_011_013_017, "维修订单已支付，请先完成人工退款后再取消");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_INVALID = new ErrorCode(1_011_013_018, "维修费用不合法：两项费用必须 ≥ 0，且需填写费用说明");
    ErrorCode CUSTOMER_SERVICE_REPAIR_CONTACT_REQUIRED = new ErrorCode(1_011_013_019, "请填写电话联系结果（不超过 500 字）");
    ErrorCode CUSTOMER_SERVICE_REPAIR_CANCEL_REASON_REQUIRED = new ErrorCode(1_011_013_020, "请填写取消原因（不超过 255 字）");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_NOT_REFUNDABLE = new ErrorCode(1_011_013_021, "仅已支付且未退款的维修订单可以退款");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_REFUND_REASON_REQUIRED = new ErrorCode(1_011_013_022, "请填写退款原因（不超过 200 字）");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_REFUND_NOTIFY_INVALID = new ErrorCode(1_011_013_023, "退款回调与维修订单不匹配");
    ErrorCode CUSTOMER_SERVICE_TICKET_LIMIT = new ErrorCode(1_011_013_024, "最多同时提交 10 条待处理投诉咨询，请等待处理完成后再提交");
    ErrorCode CUSTOMER_SERVICE_REPAIR_LIMIT = new ErrorCode(1_011_013_025, "最多同时提交 10 台设备的维修申请，请等待维修完成或取消后再提交");
    ErrorCode CUSTOMER_SERVICE_REPAIR_ORDER_NOT_COMPLETABLE = new ErrorCode(1_011_013_026, "当前维修订单不可完成（需已支付且已寄出/维修中，且未退款）");

    //========== MaxLabel 企业版席位定价 1-011-014-000 ==========
    ErrorCode ENTERPRISE_SEAT_COUNT_INVALID = new ErrorCode(1_011_014_000, "席位数必须大于 0");

}
