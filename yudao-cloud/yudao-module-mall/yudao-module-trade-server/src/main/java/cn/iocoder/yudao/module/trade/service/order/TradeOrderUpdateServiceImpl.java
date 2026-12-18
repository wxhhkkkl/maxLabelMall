package cn.iocoder.yudao.module.trade.service.order;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.lang.Assert;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.net.NetUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.iocoder.yudao.framework.common.enums.TerminalEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.number.MoneyUtils;
import cn.iocoder.yudao.module.member.api.address.MemberAddressApi;
import cn.iocoder.yudao.module.member.api.address.dto.MemberAddressRespDTO;
import cn.iocoder.yudao.module.member.api.dongle.MemberDongleApi;
import cn.iocoder.yudao.module.member.api.org.MemberOrgApi;
import cn.iocoder.yudao.module.member.api.org.dto.MemberOrgRespDTO;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderCreateReqDTO;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderRespDTO;
import cn.iocoder.yudao.module.pay.api.refund.PayRefundApi;
import cn.iocoder.yudao.module.pay.api.refund.dto.PayRefundCreateReqDTO;
import cn.iocoder.yudao.module.pay.api.refund.dto.PayRefundRespDTO;
import cn.iocoder.yudao.module.pay.enums.order.PayOrderStatusEnum;
import cn.iocoder.yudao.module.pay.enums.refund.PayRefundStatusEnum;
import cn.iocoder.yudao.module.product.api.comment.ProductCommentApi;
import cn.iocoder.yudao.module.product.api.comment.dto.ProductCommentCreateReqDTO;
import cn.iocoder.yudao.module.product.api.subscriptionplan.ProductSubscriptionPlanApi;
import cn.iocoder.yudao.module.product.api.subscriptionplan.dto.ProductSubscriptionPlanRespDTO;
import cn.iocoder.yudao.module.product.enums.subscriptionplan.MaxLabelSubscriptionScopeEnum;
import cn.iocoder.yudao.module.promotion.api.combination.CombinationRecordApi;
import cn.iocoder.yudao.module.promotion.api.combination.dto.CombinationRecordRespDTO;
import cn.iocoder.yudao.module.promotion.enums.combination.CombinationRecordStatusEnum;
import cn.iocoder.yudao.module.system.api.social.SocialClientApi;
import cn.iocoder.yudao.module.system.api.social.dto.SocialWxaSubscribeMessageSendReqDTO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderCancelReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderDeliveryReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderErpReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderOfflineConfirmReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderRemarkReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderUpdateAddressReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderUpdatePriceReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderCreateReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderSettlementReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderSettlementRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderUpdateAddressReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.item.AppTradeOrderItemCommentCreateReqVO;
import cn.iocoder.yudao.module.trade.convert.order.TradeOrderConvert;
import cn.iocoder.yudao.module.trade.dal.dataobject.cart.CartDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.delivery.DeliveryExpressDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.delivery.DeliveryPickUpStoreDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.config.TradeConfigDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderItemDO;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderItemMapper;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderMapper;
import cn.iocoder.yudao.module.trade.dal.redis.no.TradeNoRedisDAO;
import cn.iocoder.yudao.module.trade.enums.delivery.DeliveryTypeEnum;
import cn.iocoder.yudao.module.pay.enums.PayChannelEnum;
import cn.iocoder.yudao.module.trade.enums.order.*;
import cn.iocoder.yudao.module.trade.framework.order.config.TradeOrderProperties;
import cn.iocoder.yudao.module.trade.framework.order.core.annotations.TradeOrderLog;
import cn.iocoder.yudao.module.trade.framework.order.core.utils.TradeOrderLogUtils;
import cn.iocoder.yudao.module.trade.service.cart.CartService;
import cn.iocoder.yudao.module.trade.service.delivery.DeliveryExpressService;
import cn.iocoder.yudao.module.trade.service.delivery.DeliveryPickUpStoreService;
import cn.iocoder.yudao.module.trade.service.invoice.TradeOrderInvoiceService;
import cn.iocoder.yudao.module.trade.service.config.TradeConfigService;
import cn.iocoder.yudao.module.trade.service.offline.TradeOrderOfflinePaymentService;
import cn.iocoder.yudao.module.trade.service.offline.bo.TradeOrderOfflineConfirmReqBO;
import cn.iocoder.yudao.module.trade.service.message.TradeMessageService;
import cn.iocoder.yudao.module.trade.service.message.bo.TradeOrderMessageWhenDeliveryOrderReqBO;
import cn.iocoder.yudao.module.trade.service.order.handler.TradeOrderHandler;
import cn.iocoder.yudao.module.trade.service.customization.CustomizationPriceService;
import cn.iocoder.yudao.module.trade.service.customization.CustomizationSpecConvert;
import cn.iocoder.yudao.module.trade.service.price.TradePriceService;
import cn.iocoder.yudao.module.trade.service.price.bo.TradePriceCalculateReqBO;
import cn.iocoder.yudao.module.trade.service.price.bo.TradePriceCalculateRespBO;
import cn.iocoder.yudao.module.trade.service.price.calculator.TradePriceCalculatorHelper;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.*;
import static cn.iocoder.yudao.framework.common.util.date.LocalDateTimeUtils.minusTime;
import static cn.iocoder.yudao.framework.common.util.servlet.ServletUtils.getClientIP;
import static cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils.getTerminal;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_ORG_RENEWAL_SEATS_TOO_FEW;
import static cn.iocoder.yudao.module.trade.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.trade.enums.MessageTemplateConstants.WXA_ORDER_DELIVERY;

/**
 * 交易订单【写】Service 实现类
 *
 * @author LeeYan9
 * @since 2022-08-26
 */
@Service
@Slf4j
public class TradeOrderUpdateServiceImpl implements TradeOrderUpdateService {

    @Resource
    private TradeOrderMapper tradeOrderMapper;
    @Resource
    private TradeOrderItemMapper tradeOrderItemMapper;
    @Resource
    private TradeNoRedisDAO tradeNoRedisDAO;

    @Resource
    private List<TradeOrderHandler> tradeOrderHandlers;

    @Resource
    private CartService cartService;
    @Resource
    private TradeOrderInvoiceService tradeOrderInvoiceService;
    @Resource
    private TradeConfigService tradeConfigService;
    @Resource
    private TradeOrderOfflinePaymentService tradeOrderOfflinePaymentService;
    @Resource
    private TradePriceService tradePriceService;
    @Resource
    private CustomizationPriceService customizationPriceService;
    @Resource
    private DeliveryExpressService deliveryExpressService;
    @Resource
    private TradeMessageService tradeMessageService;
    @Resource
    private DeliveryPickUpStoreService pickUpStoreService;

    @Resource
    private PayOrderApi payOrderApi;
    @Resource
    private MemberAddressApi addressApi;
    @Resource
    private ProductCommentApi productCommentApi;
    @Resource
    private ProductSubscriptionPlanApi productSubscriptionPlanApi;
    @Resource
    private MemberOrgApi memberOrgApi;
    @Resource
    private MemberDongleApi memberDongleApi;
    @Resource
    public SocialClientApi socialClientApi;
    @Resource
    public PayRefundApi payRefundApi;
    @Resource
    private CombinationRecordApi combinationRecordApi;

    @Resource
    private TradeOrderProperties tradeOrderProperties;

    // =================== Order ===================

    @Override
    public AppTradeOrderSettlementRespVO settlementOrder(Long userId, AppTradeOrderSettlementReqVO settlementReqVO) {
        // 1. 获得收货地址
        MemberAddressRespDTO address = getAddress(userId, settlementReqVO.getAddressId());
        if (address != null) {
            settlementReqVO.setAddressId(address.getId());
        }

        // 2. 计算价格
        TradePriceCalculateRespBO calculateRespBO = calculatePrice(userId, settlementReqVO);
        // 2.1 企业商品：非企业管理员不允许结算（避免价格泄露）
        validateEnterpriseSettlement(userId, calculateRespBO.getItems());
        // 2.2 加密狗授权商品：校验锁归属/状态与单独下单规则
        validateDongleSettlement(userId, settlementReqVO, calculateRespBO.getItems());

        // 3. 拼接返回
        AppTradeOrderSettlementRespVO respVO = TradeOrderConvert.INSTANCE.convert(calculateRespBO, address);
        // 3.1 008 对公转账：只下发"开没开"与提示语 —— **账户明细不在这里给**
        //     （结算时还没下单，客户不需要看到完整账号；那是订单详情里逐个订单对照的信息）
        // ⚠️ 必须兜住"**租户根本没有 trade_config 行**"：`getTradeConfig()` 那时返回 **null**
        //     （线上租户 162 实测就是这种 —— 表里只有 tenant_id=1 的一行，2026-10-16 发版当天
        //      因此让**结算页对每个客户 500**）。没有配置的语义 = 对公转账不开放，不是崩掉。
        TradeConfigDO tradeConfig = ObjUtil.defaultIfNull(tradeConfigService.getTradeConfig(), new TradeConfigDO());
        respVO.setOfflinePayEnabled(Boolean.TRUE.equals(tradeConfig.getOfflinePayEnabled()));
        respVO.setOfflinePayTip(tradeConfig.getOfflinePayTip());
        // 3.2 本单是否含企业授权商品：结算页据此隐藏个人抬头（FR-296 / Q73）
        respVO.setEnterprise(calculateRespBO.getItems() != null
                && calculateRespBO.getItems().stream().anyMatch(item -> isEnterprisePlan(item.getSkuId())));
        return respVO;
    }

    /**
     * 获得用户地址
     *
     * @param userId    用户编号
     * @param addressId 地址编号
     * @return 地址
     */
    private MemberAddressRespDTO getAddress(Long userId, Long addressId) {
        if (addressId != null) {
            return addressApi.getAddress(addressId, userId).getCheckedData();
        }
        return addressApi.getDefaultAddress(userId).getCheckedData();
    }

    /**
     * 计算订单价格
     *
     * @param userId          用户编号
     * @param settlementReqVO 结算信息
     * @return 订单价格
     */
    private TradePriceCalculateRespBO calculatePrice(Long userId, AppTradeOrderSettlementReqVO settlementReqVO) {
        // 1. 如果来自购物车，则获得购物车的商品
        List<CartDO> cartList = cartService.getCartList(userId,
                convertSet(settlementReqVO.getItems(), AppTradeOrderSettlementReqVO.Item::getCartId));

        // 2. 计算价格
        TradePriceCalculateReqBO calculateReqBO = TradeOrderConvert.INSTANCE.convert(userId, settlementReqVO, cartList);
        calculateReqBO.getItems().forEach(item -> Assert.isTrue(item.getSelected(), // 防御性编程，保证都是选中的
                "商品({}) 未设置为选中", item.getSkuId()));
        return tradePriceService.calculateOrderPrice(calculateReqBO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.MEMBER_CREATE)
    public TradeOrderDO createOrder(Long userId, AppTradeOrderCreateReqVO createReqVO) {
        return createOrder0(userId, createReqVO, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_AGENT_CREATE)
    public TradeOrderDO createOrderByAdmin(Long operatorUserId, Long customerUserId,
                                           AppTradeOrderCreateReqVO createReqVO) {
        return createOrder0(customerUserId, createReqVO, operatorUserId);
    }

    /**
     * 会员 / 管理端代客下单共用同一段落库逻辑
     *
     * @param agentUserId 代下单的后台用户；会员下单为 null
     */
    private TradeOrderDO createOrder0(Long userId, AppTradeOrderCreateReqVO createReqVO, Long agentUserId) {
        // 0. 008 对公转账：先校验入参里的支付渠道（**越早失败越好** —— 别等订单建了一半才发现）
        validatePayChannelCode(createReqVO);
        // 1.1 价格计算：定制单由定制计价服务生成订单项（014 / R89），其余走既有链路
        TradePriceCalculateRespBO calculateRespBO = createReqVO.getCustomization() != null
                ? customizationPriceService.calculateOrderPrice(userId,
                        CustomizationSpecConvert.toSpec(createReqVO.getCustomization()))
                : calculatePrice(userId, createReqVO);
        // 1.2 构建订单
        TradeOrderDO order = buildTradeOrder(userId, createReqVO, calculateRespBO);
        // 1.2.1 代客下单：记录代下单人，来源固定为「后台代客」（017 / Q132）
        if (agentUserId != null) {
            order.setAgentUserId(agentUserId);
            order.setTerminal(TerminalEnum.ADMIN_AGENT.getTerminal());
        }
        List<TradeOrderItemDO> orderItems = buildTradeOrderItems(order, calculateRespBO);
        // 1.3 个人会员订阅订单：打快照标记（用户端禁止退款、支付后直接完成）
        markSubscriptionOrder(order, orderItems);
        // 1.4 企业订单：买家必须是企业 OWNER/ADMIN、必须用企业抬头，并快照企业
        validateEnterpriseOrder(userId, createReqVO, orderItems, order);
        // 1.5 加密狗授权订单：单独下单、数量 1、锁归属/状态正常，并快照加密狗
        validateDongleOrder(userId, createReqVO, orderItems, order);

        // 2. 订单创建前的逻辑
        tradeOrderHandlers.forEach(handler -> handler.beforeOrderCreate(order, orderItems));

        // 3. 保存订单
        tradeOrderMapper.insert(order);
        orderItems.forEach(orderItem -> orderItem.setOrderId(order.getId()));
        tradeOrderItemMapper.insertBatch(orderItems);

        // 4. 订单创建后的逻辑
        afterCreateTradeOrder(order, orderItems, createReqVO);
        return order;
    }

    /**
     * 校验下单入参里的**支付渠道**（008 对公转账）
     *
     * ⚠️ **下单时只接受 `offline`**：其余渠道是**支付时**才选的，下单这一刻客户只有
     * "要不要走线下打款"这一个决定。传了别的值一律拒，免得出现"单还没下就指定了微信"这种半截状态。
     *
     * 不传 / 传空 = 在线支付，**行为与改动前逐字一致**（FR-211）。
     */
    private void validatePayChannelCode(AppTradeOrderCreateReqVO createReqVO) {
        String payChannelCode = createReqVO.getPayChannelCode();
        if (StrUtil.isBlank(payChannelCode)) {
            return;
        }
        if (!PayChannelEnum.OFFLINE.getCode().equals(payChannelCode)) {
            throw exception(ORDER_CREATE_FAIL_PAY_CHANNEL_CODE_INVALID);
        }
        // 开关关了就**不让新下单**（FR-210）；⚠️ 已产生的待收款订单不受影响 —— 那两条路
        // （确认收款 / 取消）都不经过这里
        // 同上：没有配置行 = 没开（不是 NPE）
        TradeConfigDO tradeConfig = ObjUtil.defaultIfNull(tradeConfigService.getTradeConfig(), new TradeConfigDO());
        if (!Boolean.TRUE.equals(tradeConfig.getOfflinePayEnabled())) {
            throw exception(ORDER_CREATE_FAIL_OFFLINE_PAY_DISABLED);
        }
    }

    private TradeOrderDO buildTradeOrder(Long userId, AppTradeOrderCreateReqVO createReqVO,
                                         TradePriceCalculateRespBO calculateRespBO) {
        TradeOrderDO order = TradeOrderConvert.INSTANCE.convert(userId, createReqVO, calculateRespBO);
        order.setType(calculateRespBO.getType());
        // 定制单标记（014）：列表筛选与详情联查用
        order.setCustomization(createReqVO.getCustomization() != null);
        order.setNo(tradeNoRedisDAO.generate(TradeNoRedisDAO.TRADE_ORDER_NO_PREFIX));
        order.setStatus(TradeOrderStatusEnum.UNPAID.getStatus());
        order.setRefundStatus(TradeOrderRefundStatusEnum.NONE.getStatus());
        order.setProductCount(getSumValue(calculateRespBO.getItems(), TradePriceCalculateRespBO.OrderItem::getCount, Integer::sum));
        order.setUserIp(getClientIP()).setTerminal(getTerminal());
        // 使用 + 赠送优惠券
        order.setGiveCouponTemplateCounts(calculateRespBO.getGiveCouponTemplateCounts());
        // 支付 + 退款信息
        order.setAdjustPrice(0).setPayStatus(false);
        order.setRefundStatus(TradeOrderRefundStatusEnum.NONE.getStatus()).setRefundPrice(0);
        // 物流信息
        // ⚠️ 用**服务端判定的**配送方式（`calculateRespBO.deliveryType` —— 上面的 convert 已经写进 order），
        // 不是请求里传的那个：客户端没传时是判定出来的，传了的话两者相同。
        // 007：纯虚拟商品单（软件等）**两个分支都不进** —— 于是 receiver* 保持为空，不需要收货地址。
        if (Objects.equals(order.getDeliveryType(), DeliveryTypeEnum.EXPRESS.getType())) {
            MemberAddressRespDTO address = addressApi.getAddress(createReqVO.getAddressId(), userId).getCheckedData();
            Assert.notNull(address, "地址({}) 不能为空", createReqVO.getAddressId()); // 价格计算时，已经计算
            order.setReceiverName(address.getName()).setReceiverMobile(address.getMobile())
                    .setReceiverAreaId(address.getAreaId()).setReceiverDetailAddress(address.getDetailAddress());
        } else if (Objects.equals(order.getDeliveryType(), DeliveryTypeEnum.PICK_UP.getType())) {
            order.setReceiverName(createReqVO.getReceiverName()).setReceiverMobile(createReqVO.getReceiverMobile());
            order.setPickUpVerifyCode(RandomUtil.randomNumbers(8)); // 随机一个核销码，长度为 8 位
        }
        return order;
    }

    private List<TradeOrderItemDO> buildTradeOrderItems(TradeOrderDO tradeOrderDO,
                                                        TradePriceCalculateRespBO calculateRespBO) {
        return TradeOrderConvert.INSTANCE.convertList(tradeOrderDO, calculateRespBO);
    }

    /**
     * 个人会员订阅订单：只要有一个订单项命中个人计划，就打快照标记。
     * 企业计划由 {@link #validateEnterpriseOrder} 写 {@code maxlabelOrgId}，不在这里标记。
     */
    private void markSubscriptionOrder(TradeOrderDO order, List<TradeOrderItemDO> orderItems) {
        if (orderItems == null || orderItems.stream().noneMatch(item -> isPersonalSubscriptionPlan(item.getSkuId()))) {
            return;
        }
        order.setMaxlabelSubscription(true);
    }

    /**
     * 企业订单：买家必须是启用企业的 OWNER/ADMIN，并把企业快照进订单。
     * 发票**可以不开发票**；若开票，抬头类型必须是企业（FR-296 / Q73）。
     * 纯个人订单在这里直接返回，行为不变。
     */
    private void validateEnterpriseOrder(Long userId, AppTradeOrderCreateReqVO createReqVO,
                                         List<TradeOrderItemDO> orderItems, TradeOrderDO order) {
        if (orderItems == null || orderItems.stream().noneMatch(item -> isEnterprisePlan(item.getSkuId()))) {
            return;
        }
        MemberOrgRespDTO org = requireEnterpriseAdmin(userId);
        if (createReqVO.getInvoice() != null
                && !Integer.valueOf(1).equals(createReqVO.getInvoice().getTitleKind())) {
            throw exception(ENTERPRISE_ORDER_INVOICE_TITLE_REQUIRED);
        }
        // Q75：购买数量表示「购买后的总席位数」，不能少于当前有效席位数。
        // 必须在下单时就拒绝 —— 放到支付回调里拒绝等于「先扣款、再失败」。
        Integer currentSeats = memberOrgApi.getSeatTotal(org.getOrgId()).getCheckedData();
        if (currentSeats != null && currentSeats > 0) {
            for (TradeOrderItemDO item : orderItems) {
                if (!isEnterprisePlan(item.getSkuId())) {
                    continue;
                }
                if (item.getCount() == null || item.getCount() < currentSeats) {
                    throw exception(MEMBER_ORG_RENEWAL_SEATS_TOO_FEW);
                }
            }
        }
        order.setMaxlabelOrgId(org.getOrgId());
    }

    private void validateEnterpriseSettlement(Long userId,
                                              List<TradePriceCalculateRespBO.OrderItem> items) {
        if (items == null || items.stream().noneMatch(item -> isEnterprisePlan(item.getSkuId()))) {
            return;
        }
        MemberOrgRespDTO org = memberOrgApi.getByMemberId(userId).getCheckedData();
        if (org == null || !Integer.valueOf(0).equals(org.getStatus())
                || !(Integer.valueOf(1).equals(org.getRole()) || Integer.valueOf(2).equals(org.getRole()))) {
            throw exception(ENTERPRISE_PRODUCT_NOT_AVAILABLE);
        }
    }

    private boolean isEnterprisePlan(Long skuId) {
        ProductSubscriptionPlanRespDTO plan = productSubscriptionPlanApi.getBySkuId(skuId).getCheckedData();
        return plan != null && Boolean.TRUE.equals(plan.getEnabled())
                && MaxLabelSubscriptionScopeEnum.ENTERPRISE.getScope().equals(plan.getScope());
    }

    private boolean isDonglePlan(Long skuId) {
        ProductSubscriptionPlanRespDTO plan = productSubscriptionPlanApi.getBySkuId(skuId).getCheckedData();
        return plan != null && Boolean.TRUE.equals(plan.getEnabled())
                && MaxLabelSubscriptionScopeEnum.DONGLE.getScope().equals(plan.getScope());
    }

    private void validateDongleSettlement(Long userId, AppTradeOrderSettlementReqVO reqVO,
                                          List<TradePriceCalculateRespBO.OrderItem> items) {
        if (items == null || items.stream().noneMatch(item -> isDonglePlan(item.getSkuId()))) {
            return;
        }
        long dongleCount = items.stream().filter(item -> isDonglePlan(item.getSkuId())).count();
        if (items.size() != 1 || dongleCount != 1) {
            throw exception(DONGLE_ORDER_SINGLE_ONLY);
        }
        Integer count = items.get(0).getCount();
        if (count == null || count != 1) {
            throw exception(DONGLE_ORDER_SINGLE_ONLY);
        }
        if (reqVO.getMaxlabelDongleId() == null) {
            throw exception(DONGLE_ORDER_LOCK_REQUIRED);
        }
        memberDongleApi.getForMember(reqVO.getMaxlabelDongleId(), userId).getCheckedData();
    }

    private void validateDongleOrder(Long userId, AppTradeOrderCreateReqVO reqVO,
                                     List<TradeOrderItemDO> orderItems, TradeOrderDO order) {
        if (orderItems == null || orderItems.stream().noneMatch(item -> isDonglePlan(item.getSkuId()))) {
            return;
        }
        long dongleCount = orderItems.stream().filter(item -> isDonglePlan(item.getSkuId())).count();
        if (orderItems.size() != 1 || dongleCount != 1) {
            throw exception(DONGLE_ORDER_SINGLE_ONLY);
        }
        Integer count = orderItems.get(0).getCount();
        if (count == null || count != 1) {
            throw exception(DONGLE_ORDER_SINGLE_ONLY);
        }
        if (reqVO.getMaxlabelDongleId() == null) {
            throw exception(DONGLE_ORDER_LOCK_REQUIRED);
        }
        memberDongleApi.getForMember(reqVO.getMaxlabelDongleId(), userId).getCheckedData();
        order.setMaxlabelDongleId(reqVO.getMaxlabelDongleId());
    }

    private boolean isPersonalSubscriptionPlan(Long skuId) {
        ProductSubscriptionPlanRespDTO plan = productSubscriptionPlanApi.getBySkuId(skuId).getCheckedData();
        return plan != null && Boolean.TRUE.equals(plan.getEnabled())
                && MaxLabelSubscriptionScopeEnum.PERSONAL.getScope().equals(plan.getScope());
    }

    private MemberOrgRespDTO requireEnterpriseAdmin(Long userId) {
        MemberOrgRespDTO org = memberOrgApi.getByMemberId(userId).getCheckedData();
        if (org == null || !Integer.valueOf(0).equals(org.getStatus())
                || !(Integer.valueOf(1).equals(org.getRole()) || Integer.valueOf(2).equals(org.getRole()))) {
            throw exception(ENTERPRISE_ORDER_BUYER_NOT_ADMIN);
        }
        return org;
    }

    /**
     * 订单创建后，执行后置逻辑
     * <p>
     * 例如说：优惠劵的扣减、积分的扣减、支付单的创建等等
     *
     * @param order       订单
     * @param orderItems  订单项
     * @param createReqVO 创建订单请求
     */
    private void afterCreateTradeOrder(TradeOrderDO order, List<TradeOrderItemDO> orderItems,
                                       AppTradeOrderCreateReqVO createReqVO) {
        // 1. 执行订单创建后置处理器
        tradeOrderHandlers.forEach(handler -> handler.afterOrderCreate(order, orderItems));

        // 2. 删除购物车商品
        Set<Long> cartIds = convertSet(createReqVO.getItems(), AppTradeOrderSettlementReqVO.Item::getCartId);
        if (CollUtil.isNotEmpty(cartIds)) {
            cartService.deleteCart(order.getUserId(), cartIds);
        }

        // 3. 支付单
        // ⚠️ 008：对公转账**不建在线支付单** —— 客户是线下打款的，没有"去支付"这回事（FR-199）。
        //    改为记一行"这单走对公转账"，它同时也是「待收款」的判据。
        //    ⚠️ 这一步**必须在订单落库之后**（就是这里）—— 它要用 order.getId()。
        if (PayChannelEnum.OFFLINE.getCode().equals(createReqVO.getPayChannelCode())) {
            tradeOrderOfflinePaymentService.createOfflinePayment(order.getId());
        } else if (order.getPayPrice() > 0) { // 特殊情况：积分兑换时，可能支付金额为零
            createPayOrder(order, orderItems);
        }

        // 4. 插入订单日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), null, order.getStatus());

        // 5. 开票申请（006）：与订单**同一事务**（Q32 —— 要么都成、要么都不成，不允许"订单在、票没了"）。
        //    不传 invoice = 不开票，内部直接返回、什么都不做；实付 0 元时内部**忽略**（订单照下）
        tradeOrderInvoiceService.createInvoice(order, createReqVO.getInvoice());

        // TODO @LeeYan9: 是可以思考下, 订单的营销优惠记录, 应该记录在哪里, 微信讨论起来!
    }

    private void createPayOrder(TradeOrderDO order, List<TradeOrderItemDO> orderItems) {
        // 创建支付单，用于后续的支付
        PayOrderCreateReqDTO payOrderCreateReqDTO = TradeOrderConvert.INSTANCE.convert(
                order, orderItems, tradeOrderProperties);
        Long payOrderId = payOrderApi.createOrder(payOrderCreateReqDTO).getCheckedData();

        // 更新到交易单上
        tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId()).setPayOrderId(payOrderId));
        order.setPayOrderId(payOrderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.MEMBER_PAY)
    public void updateOrderPaid(Long id, Long payOrderId) {
        // 1.1 校验订单是否存在
        TradeOrderDO order = validateOrderExists(id);
        // 1.2 校验订单已支付
        if (!TradeOrderStatusEnum.isUnpaid(order.getStatus()) || order.getPayStatus()) {
            // 特殊：支付单号相同，直接返回，说明重复回调
            if (ObjectUtil.equals(order.getPayOrderId(), payOrderId)) {
                log.warn("[updateOrderPaid][order({}) 已支付，且支付单号相同({})，直接返回]", order, payOrderId);
                return;
            }
            log.error("[updateOrderPaid][order({}) 支付单不匹配({})，请进行处理！order 数据是：{}]",
                    id, payOrderId, JsonUtils.toJsonString(order));
            throw exception(ORDER_UPDATE_PAID_FAIL_PAY_ORDER_ID_ERROR);
        }

        // 2. 校验支付订单的合法性
        PayOrderRespDTO payOrder = validatePayOrderPaid(order, payOrderId);

        // 3. 更新 TradeOrderDO 状态为已支付，等待发货
        int updateCount = tradeOrderMapper.updateByIdAndStatus(id, order.getStatus(),
                new TradeOrderDO().setStatus(TradeOrderStatusEnum.UNDELIVERED.getStatus()).setPayStatus(true)
                        .setPayTime(LocalDateTime.now()).setPayChannelCode(payOrder.getChannelCode()));
        if (updateCount == 0) {
            throw exception(ORDER_UPDATE_PAID_STATUS_NOT_UNPAID);
        }

        // 4. 执行 TradeOrderHandler 的后置处理
        List<TradeOrderItemDO> orderItems = tradeOrderItemMapper.selectListByOrderId(id);
        tradeOrderHandlers.forEach(handler -> handler.afterPayOrder(order, orderItems));

        // 4.1 企业授权 / 个人会员订阅是纯虚拟授权：没有发货动作，支付成功即完成。
        //     混买实物时 deliveryType 不会是 VIRTUAL，仍走原发货流程。
        if ((order.getMaxlabelOrgId() != null || Boolean.TRUE.equals(order.getMaxlabelSubscription())
                || order.getMaxlabelDongleId() != null)
                && Objects.equals(order.getDeliveryType(), DeliveryTypeEnum.VIRTUAL.getType())) {
            tradeOrderMapper.updateById(new TradeOrderDO().setId(id)
                    .setStatus(TradeOrderStatusEnum.COMPLETED.getStatus())
                    .setFinishTime(LocalDateTime.now()));
            TradeOrderLogUtils.setOrderInfo(id, TradeOrderStatusEnum.UNDELIVERED.getStatus(),
                    TradeOrderStatusEnum.COMPLETED.getStatus());
        }

        // 5. 记录订单日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), TradeOrderStatusEnum.UNDELIVERED.getStatus());
        TradeOrderLogUtils.setUserInfo(order.getUserId(), UserTypeEnum.MEMBER.getValue());
    }

    @Override
    public void syncOrderPayStatusQuietly(Long id, Long payOrderId) {
        PayOrderRespDTO payOrder = payOrderApi.getOrder(payOrderId).getCheckedData();
        if (payOrder == null) {
            return;
        }
        if (!PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
            return;
        }
        try {
            getSelf().updateOrderPaid(id, payOrderId);
        } catch (Throwable e) {
            log.warn("[syncOrderPayStatusQuietly][id({}) payOrderId({}) 同步支付状态失败]", id, payOrderId, e);
        }
    }

    /**
     * 校验支付订单的合法性
     *
     * @param order      交易订单
     * @param payOrderId 支付订单编号
     * @return 支付订单
     */
    private PayOrderRespDTO validatePayOrderPaid(TradeOrderDO order, Long payOrderId) {
        // 1. 校验支付单是否存在
        PayOrderRespDTO payOrder = payOrderApi.getOrder(payOrderId).getCheckedData();
        if (payOrder == null) {
            log.error("[validatePayOrderPaid][order({}) payOrder({}) 不存在，请进行处理！]", order.getId(), payOrderId);
            throw exception(ORDER_NOT_FOUND);
        }

        // 2.1 校验支付单已支付
        if (!PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
            log.error("[validatePayOrderPaid][order({}) payOrder({}) 未支付，请进行处理！payOrder 数据是：{}]",
                    order.getId(), payOrderId, JsonUtils.toJsonString(payOrder));
            throw exception(ORDER_UPDATE_PAID_FAIL_PAY_ORDER_STATUS_NOT_SUCCESS);
        }
        // 2.2 校验支付金额一致
        if (ObjectUtil.notEqual(payOrder.getPrice(), order.getPayPrice())) {
            log.error("[validatePayOrderPaid][order({}) payOrder({}) 支付金额不匹配，请进行处理！order 数据是：{}，payOrder 数据是：{}]",
                    order.getId(), payOrderId, JsonUtils.toJsonString(order), JsonUtils.toJsonString(payOrder));
            throw exception(ORDER_UPDATE_PAID_FAIL_PAY_PRICE_NOT_MATCH);
        }
        // 2.2 校验支付订单匹配（二次）
        if (ObjectUtil.notEqual(payOrder.getMerchantOrderId(), order.getId().toString())) {
            log.error("[validatePayOrderPaid][order({}) 支付单不匹配({})，请进行处理！payOrder 数据是：{}]",
                    order.getId(), payOrderId, JsonUtils.toJsonString(payOrder));
            throw exception(ORDER_UPDATE_PAID_FAIL_PAY_ORDER_ID_ERROR);
        }
        return payOrder;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_DELIVERY)
    public void deliveryOrder(TradeOrderDeliveryReqVO deliveryReqVO) {
        // 1.1 校验并获得交易订单（可发货）
        TradeOrderDO order = validateOrderDeliverable(deliveryReqVO.getId());
        // 1.2 校验配送方式：**只有自提不能走"发货"**（自提有专门的核销入口，不走这里）
        //     · 快递（1）：正常发货
        //     · 虚拟商品（3）：走下面的「无需发货」分支（logisticsId = 0）标记为已交付 ——
        //       软件这类商品由客服线下交付，运营点一下"发货 → 无需发货"把它推进到已发货
        if (ObjectUtil.equal(order.getDeliveryType(), DeliveryTypeEnum.PICK_UP.getType())) {
            throw exception(ORDER_DELIVERY_FAIL_DELIVERY_TYPE_NOT_EXPRESS);
        }

        // 2. 更新订单为已发货
        TradeOrderDO updateOrderObj = new TradeOrderDO();
        // 2.1 快递发货
        DeliveryExpressDO express = null;
        if (ObjectUtil.notEqual(deliveryReqVO.getLogisticsId(), TradeOrderDO.LOGISTICS_ID_NULL)) {
            // 010 追加：快递发货必须填发货地址（后台表单已默认填好，可改）
            if (deliveryReqVO.getDeliveryFromAreaId() == null
                    || StrUtil.isEmpty(deliveryReqVO.getDeliveryFromAddress())) {
                throw exception(ORDER_DELIVERY_FROM_ADDRESS_REQUIRED);
            }
            express = deliveryExpressService.validateDeliveryExpress(deliveryReqVO.getLogisticsId());
            updateOrderObj.setLogisticsId(deliveryReqVO.getLogisticsId()).setLogisticsNo(deliveryReqVO.getLogisticsNo())
                    .setDeliveryFromAreaId(deliveryReqVO.getDeliveryFromAreaId())
                    .setDeliveryFromAddress(deliveryReqVO.getDeliveryFromAddress());
        } else {
            // 2.2 无需发货
            updateOrderObj.setLogisticsId(0L).setLogisticsNo("");
        }
        // 执行更新
        updateOrderObj.setStatus(TradeOrderStatusEnum.DELIVERED.getStatus()).setDeliveryTime(LocalDateTime.now());
        int updateCount = tradeOrderMapper.updateByIdAndStatus(order.getId(), order.getStatus(), updateOrderObj);
        if (updateCount == 0) {
            throw exception(ORDER_DELIVERY_FAIL_STATUS_NOT_UNDELIVERED);
        }

        // 3. 记录订单日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), TradeOrderStatusEnum.DELIVERED.getStatus(),
                MapUtil.<String, Object>builder().put("expressName", express != null ? express.getName() : "")
                        .put("logisticsNo", express != null ? deliveryReqVO.getLogisticsNo() : "").build());

        // 4.1 发送站内信
        tradeMessageService.sendMessageWhenDeliveryOrder(new TradeOrderMessageWhenDeliveryOrderReqBO()
                .setOrderId(order.getId()).setUserId(order.getUserId()).setMessage(null));
        // 4.2 发送订阅消息
        getSelf().sendDeliveryOrderMessage(order, deliveryReqVO);

        // 5. 处理订单发货后逻辑
        order.setLogisticsId(updateOrderObj.getLogisticsId()).setLogisticsNo(updateOrderObj.getLogisticsNo())
                .setStatus(updateOrderObj.getStatus()).setDeliveryTime(updateOrderObj.getDeliveryTime())
                .setDeliveryFromAreaId(updateOrderObj.getDeliveryFromAreaId())
                .setDeliveryFromAddress(updateOrderObj.getDeliveryFromAddress());
        tradeOrderHandlers.forEach(handler -> handler.afterDeliveryOrder(order));
    }

    @Async
    public void sendDeliveryOrderMessage(TradeOrderDO order, TradeOrderDeliveryReqVO deliveryReqVO) {
        // 构建并发送模版消息
        Long orderId = order.getId();
        socialClientApi.sendWxaSubscribeMessage(new SocialWxaSubscribeMessageSendReqDTO()
                .setUserId(order.getUserId()).setUserType(UserTypeEnum.MEMBER.getValue())
                .setTemplateTitle(WXA_ORDER_DELIVERY)
                .setPage("pages/order/detail?id=" + orderId) // 订单详情页
                .addMessage("character_string3", String.valueOf(orderId)) // 订单编号
                .addMessage("phrase6", TradeOrderStatusEnum.DELIVERED.getName()) // 订单状态
                .addMessage("date4", LocalDateTimeUtil.formatNormal(LocalDateTime.now()))// 发货时间
                .addMessage("character_string5", StrUtil.blankToDefault(deliveryReqVO.getLogisticsNo(), "-")) // 快递单号
                .addMessage("thing9", order.getReceiverDetailAddress())).checkError(); // 收货地址
    }

    /**
     * 校验交易订单满足被发货的条件
     * <p>
     * 1. 交易订单未发货
     *
     * @param id 交易订单编号
     * @return 交易订单
     */
    private TradeOrderDO validateOrderDeliverable(Long id) {
        TradeOrderDO order = validateOrderExists(id);
        // 1. 校验订单是否未发货
        if (ObjectUtil.notEqual(TradeOrderRefundStatusEnum.NONE.getStatus(), order.getRefundStatus())) {
            throw exception(ORDER_DELIVERY_FAIL_REFUND_STATUS_NOT_NONE);
        }

        // 2. 执行 TradeOrderHandler 前置处理
        tradeOrderHandlers.forEach(handler -> handler.beforeDeliveryOrder(order));
        return order;
    }

    @NotNull
    private TradeOrderDO validateOrderExists(Long id) {
        // 校验订单是否存在
        TradeOrderDO order = tradeOrderMapper.selectById(id);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.MEMBER_RECEIVE)
    public void receiveOrderByMember(Long userId, Long id) {
        // 校验并获得交易订单（可收货）
        TradeOrderDO order = validateOrderReceivable(userId, id);

        // 收货订单
        receiveOrder0(order);
    }

    @Override
    public int receiveOrderBySystem() {
        // 1. 查询过期的待支付订单
        LocalDateTime expireTime = minusTime(tradeOrderProperties.getReceiveExpireTime());
        List<TradeOrderDO> orders = tradeOrderMapper.selectListByStatusAndDeliveryTimeLt(
                TradeOrderStatusEnum.DELIVERED.getStatus(), expireTime);
        if (CollUtil.isEmpty(orders)) {
            return 0;
        }

        // 2. 遍历执行，逐个取消
        int count = 0;
        for (TradeOrderDO order : orders) {
            try {
                getSelf().receiveOrderBySystem(order);
                count++;
            } catch (Throwable e) {
                log.error("[receiveOrderBySystem][order({}) 自动收货订单异常]", order.getId(), e);
            }
        }
        return count;
    }

    /**
     * 自动收货单个订单
     *
     * @param order 订单
     */
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.SYSTEM_RECEIVE)
    public void receiveOrderBySystem(TradeOrderDO order) {
        receiveOrder0(order);
    }

    /**
     * 收货订单的核心实现
     *
     * @param order 订单
     */
    private void receiveOrder0(TradeOrderDO order) {
        // 1. 更新 TradeOrderDO 状态为已完成
        LocalDateTime receiveTime = LocalDateTime.now();
        int updateCount = tradeOrderMapper.updateByIdAndStatus(order.getId(), order.getStatus(),
                new TradeOrderDO().setStatus(TradeOrderStatusEnum.COMPLETED.getStatus()).setReceiveTime(receiveTime));
        if (updateCount == 0) {
            throw exception(ORDER_RECEIVE_FAIL_STATUS_NOT_DELIVERED);
        }

        // 2. 插入订单日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), TradeOrderStatusEnum.COMPLETED.getStatus());

        // 3. 执行 TradeOrderHandler 后置处理
        order.setStatus(TradeOrderStatusEnum.COMPLETED.getStatus()).setReceiveTime(receiveTime);
        tradeOrderHandlers.forEach(handler -> handler.afterReceiveOrder(order));
    }

    /**
     * 校验交易订单满足可售货的条件
     * <p>
     * 1. 交易订单待收货
     *
     * @param userId 用户编号
     * @param id     交易订单编号
     * @return 交易订单
     */
    private TradeOrderDO validateOrderReceivable(Long userId, Long id) {
        // 校验订单是否存在
        TradeOrderDO order = tradeOrderMapper.selectByIdAndUserId(id, userId);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        // 校验订单是否是待收货状态
        if (!TradeOrderStatusEnum.isDelivered(order.getStatus())) {
            throw exception(ORDER_RECEIVE_FAIL_STATUS_NOT_DELIVERED);
        }
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.MEMBER_CANCEL)
    public void cancelOrderByMember(Long userId, Long id) {
        // 1.1 校验存在
        TradeOrderDO order = tradeOrderMapper.selectOrderByIdAndUserId(id, userId);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        // 1.2 代客订单：客户不允许自行取消（017 / Q131）
        if (order.getAgentUserId() != null) {
            throw exception(AGENT_ORDER_CANCEL_NOT_SUPPORTED);
        }
        // 1.3 校验状态
        if (ObjectUtil.notEqual(order.getStatus(), TradeOrderStatusEnum.UNPAID.getStatus())) {
            throw exception(ORDER_CANCEL_FAIL_STATUS_NOT_UNPAID);
        }
        // 1.3 校验是否支持延迟（不允许取消）
        // ⚠️ 必须判 payOrderId 非空（008）：**对公转账单没有在线支付单**（FR-199），
        //    它是草稿态的 `payOrderId = null`，无条件去查支付单等于拿 null 当 id 用。
        if (TradeOrderStatusEnum.isUnpaid(order.getStatus()) && order.getPayOrderId() != null) {
            PayOrderRespDTO payOrder = payOrderApi.getOrder(order.getPayOrderId()).getCheckedData();
            if (payOrder != null && PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
                log.warn("[cancelOrderByMember][order({}) 支付单已支付（支付回调延迟），不支持取消]", order.getId());
                throw exception(ORDER_CANCEL_FAIL_STATUS_NOT_UNPAID);
            }
        }

        // 2. 取消订单
        cancelOrder0(order, TradeOrderCancelTypeEnum.MEMBER_CANCEL);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOfflinePaid(TradeOrderOfflineConfirmReqVO reqVO, Long confirmUserId) {
        // 1.1 校验订单存在
        TradeOrderDO order = validateOrderExists(reqVO.getId());
        // 1.2 校验**是对公单** —— 普通订单没有"线下收款"这回事，别让它被误确认成已支付
        //     ⚠️ 只看"子表有没有这一行"，**不看有没有确认过** —— 已确认过的对公单
        //        该报「已收款」（下面的状态校验），报「不是对公单」会把人带偏
        if (tradeOrderOfflinePaymentService.getOfflinePaymentByOrderId(order.getId()) == null) {
            throw exception(ORDER_CONFIRM_OFFLINE_PAID_FAIL_NOT_OFFLINE_ORDER);
        }
        // 1.3 校验状态：**只有「待收款」能确认**（FR-207）
        //     已取消 → 明确说取消（FR-214）；已收款（含重复提交）→ 幂等的边界（FR-206）
        if (TradeOrderStatusEnum.isCanceled(order.getStatus())) {
            throw exception(ORDER_CONFIRM_OFFLINE_PAID_FAIL_CANCELED);
        }
        if (!TradeOrderStatusEnum.isUnpaid(order.getStatus()) || order.getPayStatus()) {
            throw exception(ORDER_CONFIRM_OFFLINE_PAID_FAIL_ALREADY_PAID);
        }

        // 2. **先落子表的确认痕迹** —— 它是幂等闸门（条件更新：只有"还没确认"的行会被改到，FR-206/R44）。
        //    抢不到这一行说明别人正在/已经确认，直接报"已收款"，**绝不往下造支付单**。
        boolean confirmed = tradeOrderOfflinePaymentService.confirmReceipt(
                TradeOrderOfflineConfirmReqBO.builder()
                        .orderId(order.getId()).bankSerialNo(reqVO.getBankSerialNo())
                        .payerName(reqVO.getPayerName()).paidTime(reqVO.getPaidTime())
                        .remark(reqVO.getRemark()).confirmUserId(confirmUserId)
                        .build());
        if (!confirmed) {
            throw exception(ORDER_CONFIRM_OFFLINE_PAID_FAIL_ALREADY_PAID);
        }

        // 3. 造一张 **`offline` 渠道的已支付支付单**（FR-208 / R43）
        //    ⚠️ 金额取订单实付、merchantOrderId 取订单 id —— `updateOrderPaid` 会逐项校验，
        //       对不上会抛 `..._PAY_PRICE_NOT_MATCH`。
        //       直接复用下单时那套转换（`TradeOrderConvert.convert`），保证与在线支付**同形**。
        List<TradeOrderItemDO> orderItems = tradeOrderItemMapper.selectListByOrderId(order.getId());
        PayOrderCreateReqDTO payOrderCreateReqDTO = TradeOrderConvert.INSTANCE.convert(
                order, orderItems, tradeOrderProperties);
        Long payOrderId = payOrderApi.createPaidOfflineOrder(payOrderCreateReqDTO).getCheckedData();

        // 4. 走**既有的**唯一入口把订单推进「待发货」—— **不自己改状态**（R43：退款挂在支付单上）
        getSelf().updateOrderPaid(order.getId(), payOrderId);

        // 5. 把支付单号写回订单 —— 线上支付是在 `createPayOrder` 里写的；
        //    而 `updateOrderPaid` **不写**这个字段。不补这一步，这笔"已支付"的订单
        //    会留下 `pay_order_id = null`（退款不读它，但详情/对账会看到一个空缺）。
        tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId()).setPayOrderId(payOrderId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_CANCEL)
    public void cancelOrderByAdmin(TradeOrderCancelReqVO reqVO) {
        // 1.1 校验订单存在
        TradeOrderDO order = tradeOrderMapper.selectById(reqVO.getId());
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        // 1.2 只能取消**未支付**订单（FR-213 的口径）——
        //     已支付的（含已确认收款）MUST 走**退款**：取消不改金额，退款才对得上账
        if (!TradeOrderStatusEnum.isUnpaid(order.getStatus())) {
            throw exception(ORDER_CANCEL_FAIL_STATUS_NOT_UNPAID);
        }
        // 1.3 与会员取消同一条"回调延迟"保护：支付单已成功就别取消（对公单没有支付单，跳过）
        if (order.getPayOrderId() != null) {
            PayOrderRespDTO payOrder = payOrderApi.getOrder(order.getPayOrderId()).getCheckedData();
            if (payOrder != null && PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
                log.warn("[cancelOrderByAdmin][order({}) 支付单已支付（支付回调延迟），不支持取消]", order.getId());
                throw exception(ORDER_CANCEL_FAIL_STATUS_NOT_UNPAID);
            }
        }

        // 2. 留痕：把取消原因写进订单备注（后台可见）—— 后来的人能看懂"这单为什么没了"
        if (StrUtil.isNotEmpty(reqVO.getReason())) {
            tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId()).setRemark(reqVO.getReason()));
        }
        // 3. 取消订单（复用既有链路：释放库存、作废开票申请…）
        cancelOrder0(order, TradeOrderCancelTypeEnum.ADMIN_CANCEL);
    }

    @Override
    public int cancelOrderBySystem() {
        // 1. 查询过期的待支付订单
        LocalDateTime expireTime = minusTime(tradeOrderProperties.getPayExpireTime());
        // ⚠️ 008：**对公转账单不参与超时自动取消**（FR-212）——
        //    公司走对公打款要好几天，照 2 小时砍掉，钱还没打出去单子就没了。
        //    ⚠️ 排除条件**必须与下面 `cancelOrderBySystem(order)` 里的保护一致**：
        //       只改一处会让对公单在第二步里被 `payOrderId = null` 带进 pay RPC（R45）。
        List<TradeOrderDO> expiredOrders = tradeOrderMapper.selectListByStatusAndCreateTimeLt(
                TradeOrderStatusEnum.UNPAID.getStatus(), expireTime);
        Set<Long> offlineOrderIds = tradeOrderOfflinePaymentService.getWaitingReceiptOrderIds(
                convertList(expiredOrders, TradeOrderDO::getId));
        List<TradeOrderDO> orders = expiredOrders.stream()
                .filter(order -> !offlineOrderIds.contains(order.getId()))
                .toList();
        if (CollUtil.isEmpty(orders)) {
            return 0;
        }

        // 2. 遍历执行，逐个取消
        int count = 0;
        for (TradeOrderDO order : orders) {
            try {
                getSelf().cancelOrderBySystem(order);
                count++;
            } catch (Throwable e) {
                log.error("[cancelOrderBySystem][order({}) 过期订单异常]", order.getId(), e);
            }
        }
        return count;
    }

    /**
     * 自动取消单个订单
     *
     * @param order 订单
     */
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.SYSTEM_CANCEL)
    public void cancelOrderBySystem(TradeOrderDO order) {
        // ⚠️ 008：对公转账单**根本不进自动取消**（FR-212）。这里是**第二道**保护 ——
        //    主查询漏了、或者有人直接调这个方法时，仍然不会把它当成"超时未支付"砍掉。
        if (tradeOrderOfflinePaymentService.isWaitingReceipt(order.getId())) {
            log.warn("[cancelOrderBySystem][order({}) 是对公转账待收款单，不参与超时自动取消]", order.getId());
            return;
        }
        // 校验是否支持延迟（不允许取消）
        // ⚠️ 必须判 payOrderId 非空（008）：对公单没有在线支付单，
        //    无条件去查支付单等于拿 null 当 id 用（R45 说的那句兜底就在这）
        if (TradeOrderStatusEnum.isUnpaid(order.getStatus()) && order.getPayOrderId() != null) {
            PayOrderRespDTO payOrder = payOrderApi.getOrder(order.getPayOrderId()).getCheckedData();
            if (payOrder != null && PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
                log.warn("[cancelOrderBySystem][order({}) 支付单已支付（支付回调延迟），不支持取消]", order.getId());
                return;
            }
        }

        cancelOrder0(order, TradeOrderCancelTypeEnum.PAY_TIMEOUT);
    }

    /**
     * 取消订单的核心实现
     *
     * @param order      订单
     * @param cancelType 取消类型
     */
    private void cancelOrder0(TradeOrderDO order, TradeOrderCancelTypeEnum cancelType) {
        // 1. 更新 TradeOrderDO 状态为已取消
        int updateCount = tradeOrderMapper.updateByIdAndStatus(order.getId(), order.getStatus(),
                new TradeOrderDO().setStatus(TradeOrderStatusEnum.CANCELED.getStatus())
                        .setCancelType(cancelType.getType()).setCancelTime(LocalDateTime.now()));
        if (updateCount == 0) {
            throw exception(ORDER_CANCEL_FAIL_STATUS_NOT_UNPAID);
        }

        // 2. 执行 TradeOrderHandler 的后置处理
        List<TradeOrderItemDO> orderItems = tradeOrderItemMapper.selectListByOrderId(order.getId());
        tradeOrderHandlers.forEach(handler -> handler.afterCancelOrder(order, orderItems));

        // 3. 增加订单日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), TradeOrderStatusEnum.CANCELED.getStatus());
    }

    /**
     * 如果金额全部被退款，则取消订单
     * 如果还有未被退款的金额，则无需取消订单
     *
     * @param order       订单
     * @param refundPrice 退款金额
     */
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_CANCEL_AFTER_SALE)
    public void cancelOrderByAfterSale(TradeOrderDO order, Integer refundPrice) {
        // 1. 更新订单
        if (refundPrice < order.getPayPrice()) {
            return;
        }
        tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId())
                .setStatus(TradeOrderStatusEnum.CANCELED.getStatus())
                .setCancelType(TradeOrderCancelTypeEnum.AFTER_SALE_CLOSE.getType()).setCancelTime(LocalDateTime.now()));

        // 2. 执行 TradeOrderHandler 的后置处理
        List<TradeOrderItemDO> orderItems = tradeOrderItemMapper.selectListByOrderId(order.getId());
        tradeOrderHandlers.forEach(handler -> handler.afterCancelOrder(order, orderItems));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.MEMBER_DELETE)
    public void deleteOrder(Long userId, Long id) {
        // 1.1 校验存在
        TradeOrderDO order = tradeOrderMapper.selectOrderByIdAndUserId(id, userId);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        // 1.2 校验状态：只允许删除终态订单（已取消 / 已完成）
        if (ObjectUtil.notEqual(order.getStatus(), TradeOrderStatusEnum.CANCELED.getStatus())
                && ObjectUtil.notEqual(order.getStatus(), TradeOrderStatusEnum.COMPLETED.getStatus())) {
            throw exception(ORDER_DELETE_FAIL_STATUS);
        }
        // 2. 假删除：只设置 user_deleted，让 C 端不可见；全局 deleted 保持 0，运营后台仍可见
        tradeOrderMapper.updateById(new TradeOrderDO().setId(id).setUserDeleted(true));

        // 3. 记录日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), order.getStatus());
    }

    @Override
    public void updateOrderRemark(TradeOrderRemarkReqVO reqVO) {
        // 校验并获得交易订单
        validateOrderExists(reqVO.getId());

        // 更新
        TradeOrderDO order = TradeOrderConvert.INSTANCE.convert(reqVO);
        tradeOrderMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_UPDATE_PRICE)
    public void updateOrderPrice(TradeOrderUpdatePriceReqVO reqVO) {
        // 1.1 校验交易订单
        TradeOrderDO order = validateOrderExists(reqVO.getId());
        if (order.getPayStatus()) {
            throw exception(ORDER_UPDATE_PRICE_FAIL_PAID);
        }
        // 1.2 调价金额没有变化时，直接返回（避免重复提交、重复记日志）
        //     ⚠️ reqVO.adjustPrice 是**累计调价总额**，不是本次增减额：
        //     同一订单可以多次改价，后端按「新累计值 - 当前累计值」的差额更新。
        if (ObjectUtil.equal(reqVO.getAdjustPrice(), order.getAdjustPrice())) {
            return;
        }
        // 1.3 计算本次调价差额，并校验调整后的支付价格不能为 0
        int adjustPrice = reqVO.getAdjustPrice() - order.getAdjustPrice();
        int newPayPrice = order.getPayPrice() + adjustPrice;
        if (newPayPrice <= 0) {
            throw exception(ORDER_UPDATE_PRICE_FAIL_PRICE_ERROR);
        }

        // 2. 更新订单（adjustPrice 存累计值，payPrice 按差额增减）
        tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId())
                .setAdjustPrice(reqVO.getAdjustPrice()).setPayPrice(newPayPrice));

        // 3. 更新 TradeOrderItem，需要做 adjustPrice（本次差额）的分摊
        List<TradeOrderItemDO> orderOrderItems = tradeOrderItemMapper.selectListByOrderId(order.getId());
        List<Integer> dividePrices = TradePriceCalculatorHelper.dividePrice2(orderOrderItems, adjustPrice);
        List<TradeOrderItemDO> updateItems = new ArrayList<>();
        for (int i = 0; i < orderOrderItems.size(); i++) {
            TradeOrderItemDO item = orderOrderItems.get(i);
            updateItems.add(new TradeOrderItemDO().setId(item.getId())
                    .setAdjustPrice(item.getAdjustPrice() + dividePrices.get(i))
                    .setPayPrice(item.getPayPrice() + dividePrices.get(i)));
        }
        tradeOrderItemMapper.updateBatch(updateItems);

        // 4. 更新支付订单
        // 2026-11-04 所有者拍板：**对公订单允许改价**。
        // ⚠️ 对公转账单在**确认收款前没有在线支付单**（008 / Q41）：金额只落在订单上，
        //    确认收款时会按订单实付造支付单（`confirmOfflinePaid`）。这里必须跳过 ——
        //    传 null 会报「支付订单不存在」并让整笔调价回滚。
        if (tradeOrderOfflinePaymentService.getOfflinePaymentByOrderId(order.getId()) == null) {
            payOrderApi.updatePayOrderPrice(order.getPayOrderId(), newPayPrice).checkError();
        }

        // 5. 记录订单日志（调整价格记**本次差额**，便于逐次追溯）
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), order.getStatus(),
                MapUtil.<String, Object>builder().put("oldPayPrice", MoneyUtils.fenToYuanStr(order.getPayPrice()))
                        .put("adjustPrice", MoneyUtils.fenToYuanStr(adjustPrice))
                        .put("newPayPrice", MoneyUtils.fenToYuanStr(newPayPrice)).build());
    }

    @Override
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_UPDATE_ADDRESS)
    public void updateOrderAddress(TradeOrderUpdateAddressReqVO reqVO) {
        // 校验交易订单
        TradeOrderDO order = validateOrderExists(reqVO.getId());
        // 只有待发货状态，才可以修改订单收货地址；
        if (!TradeOrderStatusEnum.isUndelivered(order.getStatus())) {
            throw exception(ORDER_UPDATE_ADDRESS_FAIL_STATUS_NOT_DELIVERED);
        }

        // 更新
        tradeOrderMapper.updateById(TradeOrderConvert.INSTANCE.convert(reqVO));

        // 记录订单日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), order.getStatus());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_UPDATE_ERP)
    public void updateOrderErpStatus(TradeOrderErpReqVO reqVO) {
        // 1. 校验交易订单
        validateOrderExists(reqVO.getId());

        // 2. 更新：撤销时显式清空 erp_no（updateById 会忽略 null 字段，见 mapper 注释）
        boolean erpCreated = Boolean.TRUE.equals(reqVO.getErpCreated());
        String erpNo = erpCreated ? StrUtil.trim(reqVO.getErpNo()) : null;
        tradeOrderMapper.updateErpStatus(reqVO.getId(), erpCreated, erpNo);

        // 3. 记录订单日志
        TradeOrderLogUtils.setOrderInfo(reqVO.getId(), null, null,
                MapUtil.<String, Object>builder()
                        .put("erpAction", erpCreated
                                ? "已开单，ERP单号 " + erpNo
                                : "已撤销开单")
                        .build());
    }

    @Override
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.MEMBER_UPDATE_ADDRESS)
    public void updateOrderAddress(Long userId, AppTradeOrderUpdateAddressReqVO reqVO) {
        // 1. 校验订单存在且属于当前会员
        TradeOrderDO order = tradeOrderMapper.selectByIdAndUserId(reqVO.getId(), userId);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        // 2. 只有待发货状态，才可以修改订单收货地址
        if (!TradeOrderStatusEnum.isUndelivered(order.getStatus())) {
            throw exception(ORDER_UPDATE_ADDRESS_FAIL_STATUS_NOT_DELIVERED);
        }
        // 3. 只更新收货快照；金额、状态、地址簿不变
        tradeOrderMapper.updateById(new TradeOrderDO().setId(reqVO.getId())
                .setReceiverName(reqVO.getReceiverName())
                .setReceiverMobile(reqVO.getReceiverMobile())
                .setReceiverAreaId(reqVO.getReceiverAreaId())
                .setReceiverDetailAddress(reqVO.getReceiverDetailAddress()));
        // 4. 记录订单日志
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), order.getStatus());
    }

    @Override
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_PICK_UP_RECEIVE)
    public void pickUpOrderByAdmin(Long userId, Long id) {
        getSelf().pickUpOrder(userId, tradeOrderMapper.selectById(id));
    }

    @Override
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.ADMIN_PICK_UP_RECEIVE)
    public void pickUpOrderByAdmin(Long userId, String pickUpVerifyCode) {
        getSelf().pickUpOrder(userId, tradeOrderMapper.selectOneByPickUpVerifyCode(pickUpVerifyCode));
    }

    @Override
    public TradeOrderDO getByPickUpVerifyCode(String pickUpVerifyCode) {
        return tradeOrderMapper.selectOneByPickUpVerifyCode(pickUpVerifyCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public void pickUpOrder(Long userId, TradeOrderDO order) {
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        if (ObjUtil.notEqual(DeliveryTypeEnum.PICK_UP.getType(), order.getDeliveryType())) {
            throw exception(ORDER_RECEIVE_FAIL_DELIVERY_TYPE_NOT_PICK_UP);
        }
        if (!TradeOrderStatusEnum.isUndelivered(order.getStatus())) {
            throw exception(ORDER_PICK_UP_FAIL_STATUS_NOT_UNDELIVERED);
        }
        // 情况一：如果是拼团订单，则校验拼团是否成功
        if (TradeOrderTypeEnum.isCombination(order.getType())) {
            CombinationRecordRespDTO combinationRecord = combinationRecordApi.getCombinationRecordByOrderId(
                    order.getUserId(), order.getId()).getCheckedData();
            if (!CombinationRecordStatusEnum.isSuccess(combinationRecord.getStatus())) {
                throw exception(ORDER_PICK_UP_FAIL_COMBINATION_NOT_SUCCESS);
            }
        }
        DeliveryPickUpStoreDO deliveryPickUpStore = pickUpStoreService.getDeliveryPickUpStore(order.getPickUpStoreId());
        if (deliveryPickUpStore == null
                || !CollUtil.contains(deliveryPickUpStore.getVerifyUserIds(), userId)) {
            throw exception(ORDER_PICK_UP_FAIL_NOT_VERIFY_USER);
        }

        receiveOrder0(order);
    }

    // =================== Order Item ===================

    @Override
    public void updateOrderItemWhenAfterSaleCreate(Long id, Long afterSaleId) {
        // 更新订单项
        updateOrderItemAfterSaleStatus(id, TradeOrderItemAfterSaleStatusEnum.NONE.getStatus(),
                TradeOrderItemAfterSaleStatusEnum.APPLY.getStatus(), afterSaleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrderItemWhenAfterSaleSuccess(Long id, Integer refundPrice) {
        // 1.1 更新订单项
        updateOrderItemAfterSaleStatus(id, TradeOrderItemAfterSaleStatusEnum.APPLY.getStatus(),
                TradeOrderItemAfterSaleStatusEnum.SUCCESS.getStatus(), null);
        // 1.2 执行 TradeOrderHandler 的后置处理
        TradeOrderItemDO orderItem = tradeOrderItemMapper.selectById(id);
        TradeOrderDO order = tradeOrderMapper.selectById(orderItem.getOrderId());
        tradeOrderHandlers.forEach(handler -> handler.afterAfterSaleSuccess(order, orderItem, refundPrice));

        // 2.1 更新订单的退款金额、积分
        Integer orderRefundPrice = order.getRefundPrice() + refundPrice;
        Integer orderRefundPoint = order.getRefundPoint() + orderItem.getUsePoint();
        Integer refundStatus = isAllOrderItemAfterSaleSuccess(order.getId()) ?
                TradeOrderRefundStatusEnum.ALL.getStatus() // 如果都售后成功，则需要取消订单
                : TradeOrderRefundStatusEnum.PART.getStatus();
        tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId())
                .setRefundStatus(refundStatus)
                .setRefundPrice(orderRefundPrice).setRefundPoint(orderRefundPoint));
        // 2.2 如果全部退款，则进行取消订单
        getSelf().cancelOrderByAfterSale(order, orderRefundPrice);
    }

    @Override
    public void updateOrderItemWhenAfterSaleCancel(Long id) {
        // 更新订单项
        updateOrderItemAfterSaleStatus(id, TradeOrderItemAfterSaleStatusEnum.APPLY.getStatus(),
                TradeOrderItemAfterSaleStatusEnum.NONE.getStatus(), null);
    }

    private void updateOrderItemAfterSaleStatus(Long id, Integer oldAfterSaleStatus, Integer newAfterSaleStatus,
                                                Long afterSaleId) {
        // 更新订单项
        int updateCount = tradeOrderItemMapper.updateAfterSaleStatus(id, oldAfterSaleStatus, newAfterSaleStatus, afterSaleId);
        if (updateCount <= 0) {
            throw exception(ORDER_ITEM_UPDATE_AFTER_SALE_STATUS_FAIL);
        }

    }

    /**
     * 判断指定订单的所有订单项，是不是都售后成功
     *
     * @param id 订单编号
     * @return 是否都售后成功
     */
    private boolean isAllOrderItemAfterSaleSuccess(Long id) {
        List<TradeOrderItemDO> orderItems = tradeOrderItemMapper.selectListByOrderId(id);
        return orderItems.stream().allMatch(orderItem -> Objects.equals(orderItem.getAfterSaleStatus(),
                TradeOrderItemAfterSaleStatusEnum.SUCCESS.getStatus()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.MEMBER_COMMENT)
    public Long createOrderItemCommentByMember(Long userId, AppTradeOrderItemCommentCreateReqVO createReqVO) {
        // 1.1 先通过订单项 ID，查询订单项是否存在
        TradeOrderItemDO orderItem = tradeOrderItemMapper.selectByIdAndUserId(createReqVO.getOrderItemId(), userId);
        if (orderItem == null) {
            throw exception(ORDER_ITEM_NOT_FOUND);
        }
        // 1.2 校验订单相关状态
        TradeOrderDO order = tradeOrderMapper.selectOrderByIdAndUserId(orderItem.getOrderId(), userId);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        if (ObjectUtil.notEqual(order.getStatus(), TradeOrderStatusEnum.COMPLETED.getStatus())) {
            throw exception(ORDER_COMMENT_FAIL_STATUS_NOT_COMPLETED);
        }
        if (ObjectUtil.notEqual(order.getCommentStatus(), Boolean.FALSE)) {
            throw exception(ORDER_COMMENT_STATUS_NOT_FALSE);
        }

        // 2. 创建评价
        Long commentId = createOrderItemComment0(orderItem, createReqVO);

        // 3. 如果订单项都评论了，则更新订单评价状态
        List<TradeOrderItemDO> orderItems = tradeOrderItemMapper.selectListByOrderId(order.getId());
        if (!anyMatch(orderItems, item -> Objects.equals(item.getCommentStatus(), Boolean.FALSE))) {
            tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId()).setCommentStatus(Boolean.TRUE)
                    .setFinishTime(LocalDateTime.now()));
            // 增加订单日志。注意：只有在所有订单项都评价后，才会增加
            TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), order.getStatus());
        }
        return commentId;
    }

    @Override
    public int createOrderItemCommentBySystem() {
        // 1. 查询过期的待支付订单
        LocalDateTime expireTime = minusTime(tradeOrderProperties.getCommentExpireTime());
        List<TradeOrderDO> orders = tradeOrderMapper.selectListByStatusAndReceiveTimeLt(
                TradeOrderStatusEnum.COMPLETED.getStatus(), expireTime, false);
        if (CollUtil.isEmpty(orders)) {
            return 0;
        }

        // 2. 遍历执行，逐个取消
        int count = 0;
        for (TradeOrderDO order : orders) {
            try {
                getSelf().createOrderItemCommentBySystemBySystem(order);
                count++;
            } catch (Throwable e) {
                log.error("[createOrderItemCommentBySystem][order({}) 过期订单异常]", order.getId(), e);
            }
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrderCombinationInfo(Long orderId, Long activityId, Long combinationRecordId, Long headId) {
        tradeOrderMapper.updateById(
                new TradeOrderDO().setId(orderId).setCombinationActivityId(activityId)
                        .setCombinationRecordId(combinationRecordId).setCombinationHeadId(headId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelPaidOrder(Long userId, Long orderId, Integer cancelType) {
        // 1.1 这里校验下 cancelType 只允许拼团关闭；
        if (ObjUtil.notEqual(TradeOrderCancelTypeEnum.COMBINATION_CLOSE.getType(), cancelType)) {
            return;
        }
        // 1.2 检验订单存在
        TradeOrderDO order = tradeOrderMapper.selectOrderByIdAndUserId(orderId, userId);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }
        // 1.3 校验订单是否支付
        if (!order.getPayStatus()) {
            throw exception(ORDER_CANCEL_PAID_FAIL, "已支付");
        }
        // 1.4 校验订单是否未退款
        if (ObjUtil.notEqual(TradeOrderRefundStatusEnum.NONE.getStatus(), order.getRefundStatus())) {
            throw exception(ORDER_CANCEL_PAID_FAIL, "未退款");
        }

        // 2.1 取消订单
        cancelOrder0(order, TradeOrderCancelTypeEnum.COMBINATION_CLOSE);
        // 2.2 创建退款单
        payRefundApi.createRefund(new PayRefundCreateReqDTO()
                .setAppKey(tradeOrderProperties.getPayAppKey())  // 支付应用
                .setUserIp(NetUtil.getLocalhostStr()) // 使用本机 IP，因为是服务器发起退款的
                .setUserId(order.getUserId()).setUserType(UserTypeEnum.MEMBER.getValue()) // 用户信息
                .setMerchantOrderId(String.valueOf(order.getId())) // 支付单号
                // 特殊：因为订单支持 AfterSale 单个售后退款，也支持整单退款，所以需要通过 order- 进行下区分
                //      具体可见 AfterSaleController 的 updateAfterSaleRefunded 方法
                .setMerchantRefundId("order-" + order.getId())
                .setReason(TradeOrderCancelTypeEnum.COMBINATION_CLOSE.getName()).setPrice(order.getPayPrice())).checkError(); // 价格信息
    }

    @Override
    public void updatePaidOrderRefunded(Long id, Long payRefundId) {
        PayRefundRespDTO payRefund = payRefundApi.getRefund(payRefundId).getCheckedData();
        if (payRefund == null) {
            throw exception(ORDER_UPDATE_PAID_ORDER_REFUNDED_FAIL_REFUND_NOT_FOUND);
        }
        // 特殊：因为在 cancelPaidOrder 已经进行订单的取消，所以这里必须退款成功！！！
        if (!PayRefundStatusEnum.isSuccess(payRefund.getStatus())) {
            throw exception(ORDER_UPDATE_PAID_ORDER_REFUNDED_FAIL_REFUND_STATUS_NOT_SUCCESS);
        }
    }

    @Override
    public void updateOrderGiveCouponIds(Long userId, Long orderId, List<Long> giveCouponIds) {
        // 1. 检验订单存在
        TradeOrderDO order = tradeOrderMapper.selectOrderByIdAndUserId(orderId, userId);
        if (order == null) {
            throw exception(ORDER_NOT_FOUND);
        }

        // 2. 更新订单赠送的优惠券编号列表
        tradeOrderMapper.updateById(new TradeOrderDO().setId(orderId).setGiveCouponIds(giveCouponIds));
    }

    /**
     * 创建单个订单的评论
     *
     * @param order 订单
     */
    @Transactional(rollbackFor = Exception.class)
    @TradeOrderLog(operateType = TradeOrderOperateTypeEnum.SYSTEM_COMMENT)
    public void createOrderItemCommentBySystemBySystem(TradeOrderDO order) {
        // 1. 查询未评论的订单项
        List<TradeOrderItemDO> orderItems = tradeOrderItemMapper.selectListByOrderIdAndCommentStatus(
                order.getId(), Boolean.FALSE);
        if (CollUtil.isEmpty(orderItems)) {
            return;
        }

        // 2. 逐个评论
        for (TradeOrderItemDO orderItem : orderItems) {
            // 2.1 创建评价
            AppTradeOrderItemCommentCreateReqVO commentCreateReqVO = new AppTradeOrderItemCommentCreateReqVO()
                    .setOrderItemId(orderItem.getId()).setAnonymous(false).setContent("")
                    .setBenefitScores(5).setDescriptionScores(5);
            createOrderItemComment0(orderItem, commentCreateReqVO);

            // 2.2 更新订单项评价状态
            tradeOrderItemMapper.updateById(new TradeOrderItemDO().setId(orderItem.getId()).setCommentStatus(Boolean.TRUE));
        }

        // 3. 所有订单项都评论了，则更新订单评价状态
        tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId()).setCommentStatus(Boolean.TRUE)
                .setFinishTime(LocalDateTime.now()));
        // 增加订单日志。注意：只有在所有订单项都评价后，才会增加
        TradeOrderLogUtils.setOrderInfo(order.getId(), order.getStatus(), order.getStatus());
    }

    /**
     * 创建订单项的评论的核心实现
     *
     * @param orderItem   订单项
     * @param createReqVO 评论内容
     * @return 评论编号
     */
    private Long createOrderItemComment0(TradeOrderItemDO orderItem, AppTradeOrderItemCommentCreateReqVO createReqVO) {
        // 1. 创建评价
        ProductCommentCreateReqDTO productCommentCreateReqDTO = TradeOrderConvert.INSTANCE.convert04(createReqVO, orderItem);
        Long commentId = productCommentApi.createComment(productCommentCreateReqDTO).getCheckedData();

        // 2. 更新订单项评价状态
        tradeOrderItemMapper.updateById(new TradeOrderItemDO().setId(orderItem.getId()).setCommentStatus(Boolean.TRUE));
        return commentId;
    }

    // =================== 营销相关的操作 ===================

    /**
     * 获得自身的代理对象，解决 AOP 生效问题
     *
     * @return 自己
     */
    private TradeOrderUpdateServiceImpl getSelf() {
        return SpringUtil.getBean(getClass());
    }

}
