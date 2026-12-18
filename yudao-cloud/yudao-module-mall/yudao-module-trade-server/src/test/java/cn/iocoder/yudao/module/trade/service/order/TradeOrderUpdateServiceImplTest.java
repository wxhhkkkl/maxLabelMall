package cn.iocoder.yudao.module.trade.service.order;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.enums.TerminalEnum;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.product.api.subscriptionplan.dto.ProductSubscriptionPlanRespDTO;
import cn.iocoder.yudao.module.member.api.address.MemberAddressApi;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderCreateReqDTO;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderRespDTO;
import cn.iocoder.yudao.module.pay.enums.order.PayOrderStatusEnum;
import cn.iocoder.yudao.module.pay.api.refund.PayRefundApi;
import cn.iocoder.yudao.module.pay.enums.PayChannelEnum;
import cn.iocoder.yudao.module.product.api.comment.ProductCommentApi;
import cn.iocoder.yudao.module.promotion.api.combination.CombinationRecordApi;
import cn.iocoder.yudao.module.system.api.social.SocialClientApi;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderCancelReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderDeliveryReqVO;
import cn.iocoder.yudao.module.member.api.address.dto.MemberAddressRespDTO;
import cn.iocoder.yudao.module.trade.controller.app.customization.vo.AppCustomizationSpecReqVO;
import cn.iocoder.yudao.module.trade.controller.app.invoice.vo.AppInvoiceApplyBaseVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderCreateReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderPageReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderSettlementReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderSettlementRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppTradeOrderUpdateAddressReqVO;
import cn.iocoder.yudao.module.member.api.org.dto.MemberOrgRespDTO;
import cn.iocoder.yudao.module.member.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderOfflineConfirmReqVO;
import cn.iocoder.yudao.module.trade.controller.admin.order.vo.TradeOrderUpdatePriceReqVO;
import cn.iocoder.yudao.module.trade.dal.dataobject.offline.TradeOrderOfflinePaymentDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderItemDO;
import cn.iocoder.yudao.module.trade.dal.mysql.offline.TradeOrderOfflinePaymentMapper;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderItemMapper;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderMapper;
import cn.iocoder.yudao.module.trade.dal.redis.no.TradeNoRedisDAO;
import cn.iocoder.yudao.module.trade.enums.order.TradeOrderCancelTypeEnum;
import cn.iocoder.yudao.module.trade.enums.order.TradeOrderRefundStatusEnum;
import cn.iocoder.yudao.module.trade.enums.order.TradeOrderStatusEnum;
import cn.iocoder.yudao.module.trade.framework.order.config.TradeOrderProperties;
import cn.iocoder.yudao.module.trade.service.cart.CartService;
import cn.iocoder.yudao.module.trade.service.config.TradeConfigService;
import cn.iocoder.yudao.module.trade.service.delivery.DeliveryExpressService;
import cn.iocoder.yudao.module.trade.service.delivery.DeliveryPickUpStoreService;
import cn.iocoder.yudao.module.trade.service.invoice.TradeOrderInvoiceService;
import cn.iocoder.yudao.module.trade.service.message.TradeMessageService;
import cn.iocoder.yudao.module.trade.service.offline.TradeOrderOfflinePaymentService;
import cn.iocoder.yudao.module.trade.service.offline.TradeOrderOfflinePaymentServiceImpl;
import cn.iocoder.yudao.module.trade.service.order.handler.TradeProductSkuOrderHandler;
import cn.iocoder.yudao.module.trade.service.price.TradePriceService;
import cn.iocoder.yudao.module.trade.service.price.bo.TradePriceCalculateRespBO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.trade.enums.ErrorCodeConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/**
 * {@link TradeOrderUpdateServiceImpl} 的单元测试 —— **只测 008 对公转账新增的那几件事**（US27）
 *
 * ⚠️ 本类是本模块**第一个**要 mock 一大串外部 API 的服务测试。为什么值得：
 * 「确认收款」是**资金动作**，它要同时定住四件事（订单进待发货 / 痕迹回填 / 幂等 / 各种拒绝），
 * 而这些只有把 orderService 真跑起来才验得到。
 *
 * 三条最要紧的断言：
 * · **确认收款后订单进「待发货」**，且是走 `updateOrderPaid`（唯一入口）—— 不自己改状态（R43）
 * · **重复确认只生效一次**（FR-206），第二次报「该订单已收款」
 * · **对公待收款单不进超时自动取消**（FR-212 / R45），且 `payOrderId = null`
 *   **不会被传进 pay RPC**（只改主筛选、漏了那句兜底，就是这个坑）
 */
@Import({TradeOrderUpdateServiceImpl.class, TradeOrderOfflinePaymentServiceImpl.class})
public class TradeOrderUpdateServiceImplTest extends BaseDbUnitTest {

    @Resource
    private TradeOrderUpdateServiceImpl orderService; // ⚠️ 用实现类：`cancelOrderBySystem(order)` 不在接口上
    @Resource
    private TradeOrderMapper tradeOrderMapper;
    @Resource
    private TradeOrderItemMapper tradeOrderItemMapper;
    @Resource
    private TradeOrderOfflinePaymentMapper offlinePaymentMapper;
    @Resource
    private TradeOrderOfflinePaymentService offlinePaymentService;

    // ========== 别的模块的 API / 别的域的 Service：一律 mock（BaseDbUnitTest 的既定用法）==========
    @MockitoBean
    private PayOrderApi payOrderApi;
    @MockitoBean
    private PayRefundApi payRefundApi;
    @MockitoBean
    private MemberAddressApi addressApi;
    @MockitoBean
    private ProductCommentApi productCommentApi;
    @MockitoBean
    private cn.iocoder.yudao.module.product.api.subscriptionplan.ProductSubscriptionPlanApi productSubscriptionPlanApi;
    @MockitoBean
    private cn.iocoder.yudao.module.member.api.org.MemberOrgApi memberOrgApi;
    @MockitoBean
    private cn.iocoder.yudao.module.member.api.dongle.MemberDongleApi memberDongleApi;
    @MockitoBean
    private SocialClientApi socialClientApi;
    @MockitoBean
    private CombinationRecordApi combinationRecordApi;
    @MockitoBean
    private CartService cartService;
    @MockitoBean
    private TradeOrderInvoiceService tradeOrderInvoiceService;
    /** 014：普通订单不经过定制计价，这里只需满足注入 */
    @MockitoBean
    private cn.iocoder.yudao.module.trade.service.customization.CustomizationPriceService customizationPriceService;
    @MockitoBean
    private TradeConfigService tradeConfigService;
    @MockitoBean
    private TradePriceService tradePriceService;
    @MockitoBean
    private DeliveryExpressService deliveryExpressService;
    @MockitoBean
    private TradeMessageService tradeMessageService;
    @MockitoBean
    private DeliveryPickUpStoreService pickUpStoreService;
    @MockitoBean
    private TradeNoRedisDAO tradeNoRedisDAO;
    @MockitoBean
    private TradeOrderProperties tradeOrderProperties;
    /**
     * ⚠️ `tradeOrderHandlers` 是一个 `List<TradeOrderHandler>`（@Resource 注入）：
     * **一个都不注册会让 Spring 起不来**，所以这里显式给一个 mock（它的回调什么都不做，
     * 正好是单测想要的）。
     */
    @MockitoBean
    private TradeProductSkuOrderHandler tradeOrderHandler;

    @BeforeEach
    public void setUp() {
        // 超时自动取消的期限：线上是 2h（`yudao.trade.order.pay-expire-time`）
        when(tradeOrderProperties.getPayExpireTime()).thenReturn(Duration.ofHours(2));
        // 支付单查询：默认"查不到"（= 没有已支付的在线支付单，不影响取消）
        when(payOrderApi.getOrder(any())).thenReturn(CommonResult.success(null));
        // 收货地址：默认"没有默认地址"（结算页那条路会读它）
        when(addressApi.getDefaultAddress(any())).thenReturn(CommonResult.success(null));
        // 012：默认不是企业计划 / 不是企业会员 —— 既有用例全部走个人路径
        lenient().when(productSubscriptionPlanApi.getBySkuId(any())).thenReturn(CommonResult.success(null));
        lenient().when(memberOrgApi.getByMemberId(any())).thenReturn(CommonResult.success(null));
        // 发货订阅消息：sendDeliveryOrderMessage 会调用它，默认 null 会 NPE
        when(socialClientApi.sendWxaSubscribeMessage(any())).thenReturn(CommonResult.success(true));
    }

    // ==================== 造数据 ====================

    /**
     * 造一笔订单。
     *
     * @param payChannelCode 支付成功的渠道；**对公待收款单这里是 null**（确认收款前都空着）
     * @param payOrderId     在线支付单号；对公单没有，传 null
     */
    private TradeOrderDO createOrder(Integer status, String payChannelCode, Long payOrderId,
                                     LocalDateTime createTime) {
        TradeOrderDO order = TradeOrderDO.builder()
                .no("NO-" + System.nanoTime()).type(0).terminal(0).userId(88L).userIp("127.0.0.1")
                .status(status).productCount(1).payStatus(!TradeOrderStatusEnum.isUnpaid(status))
                .discountPrice(0).deliveryPrice(0).adjustPrice(0).payPrice(10800).deliveryType(1)
                .payChannelCode(payChannelCode).payOrderId(payOrderId)
                .receiverName("张三").receiverMobile("13800008888").receiverAreaId(110101)
                .receiverDetailAddress("xx 路 1 号")
                .refundStatus(TradeOrderRefundStatusEnum.NONE.getStatus())
                .couponId(0L).couponPrice(0).pointPrice(0)
                .build();
        // ⚠️ `createTime` 来自 BaseDO，**不在 Lombok 的 builder 里**；必须在 insert 前手工塞。
        //    （MP 的 insert 自动填充用的是 strictInsertFill，只补 null，所以这里塞的值会被保留）
        order.setCreateTime(createTime);
        tradeOrderMapper.insert(order);

        // ⚠️ **必须造一条订单项**：`TradeOrderConvert#convert(order, orderItems, ...)` 会取
        //    `orderItems.get(0).getSpuName()` 当支付单的 subject —— 没有项会直接下标越界。
        //    （真实订单不可能没有项，所以这不是生产缺陷，是本测试的造数要求。）
        //    这条项也让「确认收款」能真的走完 `updateOrderPaid`
        TradeOrderItemDO orderItem = new TradeOrderItemDO();
        orderItem.setOrderId(order.getId());
        orderItem.setUserId(order.getUserId());
        orderItem.setSpuId(10L);
        orderItem.setSpuName("三防热敏标签纸");
        orderItem.setSkuId(100L);
        orderItem.setCount(1);
        orderItem.setPrice(order.getPayPrice());
        orderItem.setDiscountPrice(0);
        orderItem.setAdjustPrice(0); // 线上该列 NOT NULL；调价场景会读它做分摊
        orderItem.setPayPrice(order.getPayPrice());
        orderItem.setAfterSaleStatus(0);
        tradeOrderItemMapper.insert(orderItem);
        return order;
    }

    /** 一笔**待收款**的对公单：未支付、没有在线支付单、子表有行 */
    private TradeOrderDO createWaitingOfflineOrder() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(), null, null,
                LocalDateTime.now());
        offlinePaymentService.createOfflinePayment(order.getId());
        return order;
    }

    /**
     * 让「确认收款」走通：造支付单返回 9999，再让**随后 `updateOrderPaid` 的复核**查到一张
     * 形态正确的支付单（SUCCESS + 金额 / 商户单号对得上）。
     *
     * ⚠️ 这几项**不能随便写** —— `updateOrderPaid` 会逐项校验，少一项就抛
     * `..._PAY_PRICE_NOT_MATCH` / `..._PAY_ORDER_ID_ERROR`，订单永远进不了「待发货」（R43）。
     */
    private void stubPaidOfflinePayOrder(TradeOrderDO order) {
        when(payOrderApi.createPaidOfflineOrder(any())).thenReturn(CommonResult.success(9999L));
        PayOrderRespDTO payOrder = new PayOrderRespDTO();
        payOrder.setId(9999L);
        payOrder.setStatus(PayOrderStatusEnum.SUCCESS.getStatus());
        payOrder.setChannelCode(PayChannelEnum.OFFLINE.getCode());
        payOrder.setChannelOrderNo("OFFLINE-1");
        payOrder.setMerchantOrderId(String.valueOf(order.getId()));
        payOrder.setPrice(order.getPayPrice());
        payOrder.setSuccessTime(LocalDateTime.now());
        when(payOrderApi.getOrder(9999L)).thenReturn(CommonResult.success(payOrder));
    }

    private TradeOrderOfflineConfirmReqVO confirmReqVO(Long orderId, String bankSerialNo) {
        TradeOrderOfflineConfirmReqVO reqVO = new TradeOrderOfflineConfirmReqVO();
        reqVO.setId(orderId);
        reqVO.setBankSerialNo(bankSerialNo);
        reqVO.setPayerName("南京路桥机械有限公司");
        reqVO.setPaidTime(LocalDateTime.of(2026, 10, 16, 10, 0));
        reqVO.setRemark("分两笔打的，这是第一笔");
        return reqVO;
    }

    // ==================== 确认收款（T479 / SC-071 / SC-072）====================

    @Test
    public void testConfirmOfflinePaid_success() {
        TradeOrderDO order = createWaitingOfflineOrder();
        stubPaidOfflinePayOrder(order);

        orderService.confirmOfflinePaid(confirmReqVO(order.getId(), "2026101600012345"), 249L);

        // 1. 订单进「待发货」—— 与在线支付成功**完全同一个落点**（FR-208）
        TradeOrderDO dbOrder = tradeOrderMapper.selectById(order.getId());
        assertEquals(TradeOrderStatusEnum.UNDELIVERED.getStatus(), dbOrder.getStatus());
        assertTrue(dbOrder.getPayStatus());
        assertNotNull(dbOrder.getPayTime());
        // 渠道由 updateOrderPaid 按支付单写回 —— 这也正是微信物流同步**自动跳过**它的依据（R46）
        assertEquals(PayChannelEnum.OFFLINE.getCode(), dbOrder.getPayChannelCode());
        // 支付单号要回填：线上支付是在 createPayOrder 里写的，而 updateOrderPaid **不写**它
        assertEquals(9999L, dbOrder.getPayOrderId());

        // 2. 子表回填了痕迹（FR-204 / FR-205）
        TradeOrderOfflinePaymentDO offlinePayment = offlinePaymentMapper.selectByOrderId(order.getId());
        assertEquals("2026101600012345", offlinePayment.getBankSerialNo());
        assertEquals("南京路桥机械有限公司", offlinePayment.getPayerName());
        assertEquals(249L, offlinePayment.getConfirmUserId());
        assertNotNull(offlinePayment.getConfirmTime());

        // 3. ⚠️ 造支付单时**金额与商户单号必须与订单对齐**（R43）——
        //    对不上 `updateOrderPaid` 会抛 `..._PAY_PRICE_NOT_MATCH`，订单永远进不了待发货
        ArgumentCaptor<PayOrderCreateReqDTO> captor = ArgumentCaptor.forClass(PayOrderCreateReqDTO.class);
        verify(payOrderApi).createPaidOfflineOrder(captor.capture());
        assertEquals(String.valueOf(order.getId()), captor.getValue().getMerchantOrderId());
        assertEquals(order.getPayPrice(), captor.getValue().getPrice());
    }

    @Test
    public void testConfirmOfflinePaid_secondTime_idempotent() {
        TradeOrderDO order = createWaitingOfflineOrder();
        stubPaidOfflinePayOrder(order);
        orderService.confirmOfflinePaid(confirmReqVO(order.getId(), "第一笔的流水号"), 249L);

        // 第二次（含并发）：订单已是「待发货」→ 直接拒，**不会再造一张支付单**（FR-206 / SC-072）
        assertServiceException(() -> orderService.confirmOfflinePaid(
                confirmReqVO(order.getId(), "第二笔的流水号"), 250L), ORDER_CONFIRM_OFFLINE_PAID_FAIL_ALREADY_PAID);

        verify(payOrderApi, times(1)).createPaidOfflineOrder(any()); // 只造过一次
        TradeOrderOfflinePaymentDO offlinePayment = offlinePaymentMapper.selectByOrderId(order.getId());
        assertEquals("第一笔的流水号", offlinePayment.getBankSerialNo()); // 痕迹没被第二次盖掉
        assertEquals(249L, offlinePayment.getConfirmUserId());
    }

    @Test
    public void testConfirmOfflinePaid_notOfflineOrder_fail() {
        // 普通待支付订单：没有"线下收款"这回事，别被误确认成已支付（FR-207）
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(),
                PayChannelEnum.WX_LITE.getCode(), 7788L, LocalDateTime.now());

        assertServiceException(() -> orderService.confirmOfflinePaid(
                confirmReqVO(order.getId(), "2026101600012345"), 249L),
                ORDER_CONFIRM_OFFLINE_PAID_FAIL_NOT_OFFLINE_ORDER);

        verify(payOrderApi, never()).createPaidOfflineOrder(any());
        assertEquals(TradeOrderStatusEnum.UNPAID.getStatus(),
                tradeOrderMapper.selectById(order.getId()).getStatus());
    }

    @Test
    public void testConfirmOfflinePaid_canceled_fail() {
        // 已取消的对公单**不能**再确认收款（FR-214）
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.CANCELED.getStatus(), null, null,
                LocalDateTime.now());
        offlinePaymentService.createOfflinePayment(order.getId());

        assertServiceException(() -> orderService.confirmOfflinePaid(
                confirmReqVO(order.getId(), "2026101600012345"), 249L),
                ORDER_CONFIRM_OFFLINE_PAID_FAIL_CANCELED);

        verify(payOrderApi, never()).createPaidOfflineOrder(any());
    }

    /**
     * ⚠️ **线上回归**（2026-10-16 发版当天发现并修）：租户**没有 `trade_config` 那行**时
     * `getTradeConfig()` 返回 **null** —— 而结算页会**无条件**读它。
     *
     * 实测：线上 `trade_config` **只有 tenant_id = 1 的一行**，本项目（租户 162）没有行，
     * 于是「结算」对**每个客户**都 500（`NullPointerException`）。
     * 这个用例就是那次事故的看门人：**没有配置 = 对公转账不开放**，而不是崩掉。
     *
     * 📌 教训：`@MockitoBean` 的默认返回值（null）与线上**真实存在**的"查不到配置"是同一件事，
     * 但**只有把它写进用例**才会被看见 —— 单测里 mock 出来的 null 不会自己变红。
     */
    @Test
    public void testSettlementOrder_tradeConfigMissing_shouldNotThrow() {
        // mock：这个租户还没有交易配置
        when(tradeConfigService.getTradeConfig()).thenReturn(null);
        // mock：价格计算返回一个最小可用的结果（本用例只关心"读配置"这一段）
        TradePriceCalculateRespBO calculateRespBO = new TradePriceCalculateRespBO();
        calculateRespBO.setType(0);
        calculateRespBO.setPrice(new TradePriceCalculateRespBO.Price());
        calculateRespBO.setItems(new ArrayList<>());
        when(tradePriceService.calculateOrderPrice(any())).thenReturn(calculateRespBO);
        when(cartService.getCartList(any(), any())).thenReturn(new ArrayList<>());
        // 准备参数
        AppTradeOrderSettlementReqVO reqVO = new AppTradeOrderSettlementReqVO();
        AppTradeOrderSettlementReqVO.Item item = new AppTradeOrderSettlementReqVO.Item();
        item.setSkuId(100L);
        item.setCount(1);
        reqVO.setItems(List.of(item));

        // 调用：**不许抛异常**
        AppTradeOrderSettlementRespVO respVO = orderService.settlementOrder(88L, reqVO);

        // 没有配置 → 对公转账不开放（默认关），但页面照常能用
        assertNotNull(respVO);
        assertEquals(Boolean.FALSE, respVO.getOfflinePayEnabled());
    }

    @Test
    public void testSettlementOrder_enterpriseSkuForNonAdmin_shouldReject() {
        when(tradeConfigService.getTradeConfig()).thenReturn(null);
        TradePriceCalculateRespBO calculateRespBO = new TradePriceCalculateRespBO();
        calculateRespBO.setType(0);
        calculateRespBO.setPrice(new TradePriceCalculateRespBO.Price());
        TradePriceCalculateRespBO.OrderItem orderItem = new TradePriceCalculateRespBO.OrderItem();
        orderItem.setSkuId(301L);
        orderItem.setCount(1);
        calculateRespBO.setItems(List.of(orderItem));
        when(tradePriceService.calculateOrderPrice(any())).thenReturn(calculateRespBO);
        when(cartService.getCartList(any(), any())).thenReturn(new ArrayList<>());

        ProductSubscriptionPlanRespDTO enterprisePlan = new ProductSubscriptionPlanRespDTO();
        enterprisePlan.setId(11L);
        enterprisePlan.setPeriodMonths(12);
        enterprisePlan.setScope(2);
        enterprisePlan.setEnabled(true);
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(null));

        AppTradeOrderSettlementReqVO reqVO = new AppTradeOrderSettlementReqVO();
        AppTradeOrderSettlementReqVO.Item item = new AppTradeOrderSettlementReqVO.Item();
        item.setSkuId(301L);
        item.setCount(1);
        reqVO.setItems(List.of(item));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> orderService.settlementOrder(88L, reqVO));
        assertEquals(ENTERPRISE_PRODUCT_NOT_AVAILABLE.getCode(), exception.getCode());
    }

    @Test
    public void testSettlementOrder_enterpriseItemSetsEnterpriseFlag() {
        when(tradeConfigService.getTradeConfig()).thenReturn(null);
        TradePriceCalculateRespBO calculateRespBO = new TradePriceCalculateRespBO();
        calculateRespBO.setType(0);
        calculateRespBO.setPrice(new TradePriceCalculateRespBO.Price());
        TradePriceCalculateRespBO.OrderItem orderItem = new TradePriceCalculateRespBO.OrderItem();
        orderItem.setSkuId(301L);
        orderItem.setCount(1);
        calculateRespBO.setItems(List.of(orderItem));
        when(tradePriceService.calculateOrderPrice(any())).thenReturn(calculateRespBO);
        when(cartService.getCartList(any(), any())).thenReturn(new ArrayList<>());
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(enterpriseOrg(1)));

        AppTradeOrderSettlementReqVO reqVO = new AppTradeOrderSettlementReqVO();
        AppTradeOrderSettlementReqVO.Item item = new AppTradeOrderSettlementReqVO.Item();
        item.setSkuId(301L);
        item.setCount(1);
        reqVO.setItems(List.of(item));

        AppTradeOrderSettlementRespVO respVO = orderService.settlementOrder(88L, reqVO);
        // 结算页据此隐藏个人抬头 —— 不能只靠 URL 上的 enterprise=1（购物车/直接打开也要正确）
        assertEquals(Boolean.TRUE, respVO.getEnterprise());
    }

    @Test
    public void testSettlementOrder_personalItemHasNoEnterpriseFlag() {
        when(tradeConfigService.getTradeConfig()).thenReturn(null);
        TradePriceCalculateRespBO calculateRespBO = new TradePriceCalculateRespBO();
        calculateRespBO.setType(0);
        calculateRespBO.setPrice(new TradePriceCalculateRespBO.Price());
        TradePriceCalculateRespBO.OrderItem orderItem = new TradePriceCalculateRespBO.OrderItem();
        orderItem.setSkuId(201L);
        orderItem.setCount(1);
        calculateRespBO.setItems(List.of(orderItem));
        when(tradePriceService.calculateOrderPrice(any())).thenReturn(calculateRespBO);
        when(cartService.getCartList(any(), any())).thenReturn(new ArrayList<>());
        when(productSubscriptionPlanApi.getBySkuId(201L)).thenReturn(CommonResult.success(null));

        AppTradeOrderSettlementReqVO reqVO = new AppTradeOrderSettlementReqVO();
        AppTradeOrderSettlementReqVO.Item item = new AppTradeOrderSettlementReqVO.Item();
        item.setSkuId(201L);
        item.setCount(1);
        reqVO.setItems(List.of(item));

        AppTradeOrderSettlementRespVO respVO = orderService.settlementOrder(88L, reqVO);
        assertEquals(Boolean.FALSE, respVO.getEnterprise());
    }

    private ProductSubscriptionPlanRespDTO enterprisePlan() {
        ProductSubscriptionPlanRespDTO plan = new ProductSubscriptionPlanRespDTO();
        plan.setId(11L);
        plan.setSpuId(500L);
        plan.setSkuId(301L);
        plan.setPeriodMonths(12);
        plan.setScope(2);
        plan.setEnabled(true);
        return plan;
    }

    private ProductSubscriptionPlanRespDTO personalPlan() {
        ProductSubscriptionPlanRespDTO plan = new ProductSubscriptionPlanRespDTO();
        plan.setId(12L);
        plan.setSpuId(501L);
        plan.setSkuId(302L);
        plan.setPeriodMonths(12);
        plan.setScope(1);
        plan.setEnabled(true);
        return plan;
    }

    private AppTradeOrderCreateReqVO personalCreateReq() {
        AppTradeOrderSettlementReqVO.Item item = new AppTradeOrderSettlementReqVO.Item();
        item.setSkuId(302L);
        item.setCount(1);
        AppTradeOrderCreateReqVO reqVO = new AppTradeOrderCreateReqVO();
        reqVO.setItems(List.of(item));
        reqVO.setCouponId(0L);
        return reqVO;
    }

    private void mockPersonalPrice() {
        TradePriceCalculateRespBO calculateRespBO = new TradePriceCalculateRespBO();
        calculateRespBO.setType(0);
        calculateRespBO.setDeliveryType(3); // 纯虚拟商品
        TradePriceCalculateRespBO.Price price = new TradePriceCalculateRespBO.Price();
        price.setTotalPrice(2900);
        price.setDiscountPrice(0);
        price.setDeliveryPrice(0);
        price.setCouponPrice(0);
        price.setPointPrice(0);
        price.setVipPrice(0);
        price.setPayPrice(2900);
        calculateRespBO.setPrice(price);
        TradePriceCalculateRespBO.OrderItem item = new TradePriceCalculateRespBO.OrderItem();
        item.setSpuId(501L).setSkuId(302L).setCount(1)
                .setPrice(2900).setDiscountPrice(0).setPayPrice(2900).setSpuName("个人订阅");
        calculateRespBO.setItems(List.of(item));
        when(tradePriceService.calculateOrderPrice(any())).thenReturn(calculateRespBO);
        when(cartService.getCartList(any(), any())).thenReturn(new ArrayList<>());
    }

    private MemberOrgRespDTO enterpriseOrg(int role) {
        MemberOrgRespDTO org = new MemberOrgRespDTO();
        org.setOrgId(88L);
        org.setRole(role);
        org.setStatus(0);
        return org;
    }

    private AppTradeOrderCreateReqVO enterpriseCreateReq(Integer titleKind) {
        return enterpriseCreateReq(titleKind, 2);
    }

    private AppTradeOrderCreateReqVO enterpriseCreateReq(Integer titleKind, Integer count) {
        AppTradeOrderSettlementReqVO.Item item = new AppTradeOrderSettlementReqVO.Item();
        item.setSkuId(301L);
        item.setCount(count);
        AppTradeOrderCreateReqVO reqVO = new AppTradeOrderCreateReqVO();
        reqVO.setItems(List.of(item));
        reqVO.setCouponId(0L);
        if (titleKind != null) {
            AppInvoiceApplyBaseVO invoice = new AppInvoiceApplyBaseVO();
            invoice.setType(1);
            invoice.setTitleKind(titleKind);
            invoice.setTitleName("测试企业");
            invoice.setTaxNo("91320104660690975E");
            reqVO.setInvoice(invoice);
        }
        return reqVO;
    }

    private void mockEnterprisePrice() {
        TradePriceCalculateRespBO calculateRespBO = new TradePriceCalculateRespBO();
        calculateRespBO.setType(0);
        calculateRespBO.setDeliveryType(3); // 纯虚拟商品
        TradePriceCalculateRespBO.Price price = new TradePriceCalculateRespBO.Price();
        price.setTotalPrice(198000);
        price.setDiscountPrice(0);
        price.setDeliveryPrice(0);
        price.setCouponPrice(0);
        price.setPointPrice(0);
        price.setVipPrice(0);
        price.setPayPrice(198000);
        calculateRespBO.setPrice(price);
        TradePriceCalculateRespBO.OrderItem item = new TradePriceCalculateRespBO.OrderItem();
        item.setSpuId(500L).setSkuId(301L).setCount(2)
                .setPrice(99000).setDiscountPrice(0).setPayPrice(198000).setSpuName("企业授权");
        calculateRespBO.setItems(List.of(item));
        when(tradePriceService.calculateOrderPrice(any())).thenReturn(calculateRespBO);
        when(cartService.getCartList(any(), any())).thenReturn(new ArrayList<>());
    }

    @Test
    public void testCreateOrderByAdmin_writesAgentAndSource() {
        // 普通虚拟商品单：非企业、非订阅
        when(productSubscriptionPlanApi.getBySkuId(302L)).thenReturn(CommonResult.success(null));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-AGENT");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1L));
        mockPersonalPrice();

        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            TradeOrderDO order = orderService.createOrderByAdmin(9L, 88L, personalCreateReq());
            // 归属目标客户，代下单人与来源正确
            assertEquals(88L, order.getUserId());
            assertEquals(9L, order.getAgentUserId());
            assertEquals(TerminalEnum.ADMIN_AGENT.getTerminal(), order.getTerminal());
        }
    }

    /**
     * 023：代客下单的发票走 createOrder0 既有的同一事务 —— 必须原样交给 invoiceService。
     */
    @Test
    public void testCreateOrderByAdmin_passesInvoiceToSameTransaction() {
        when(productSubscriptionPlanApi.getBySkuId(302L)).thenReturn(CommonResult.success(null));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-AGENT-INV");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1L));
        mockPersonalPrice();

        AppInvoiceApplyBaseVO invoice = new AppInvoiceApplyBaseVO();
        invoice.setType(1);
        invoice.setTitleKind(1);
        invoice.setTitleName("测试企业");
        invoice.setTaxNo("91320104660690975E");
        AppTradeOrderCreateReqVO reqVO = personalCreateReq();
        reqVO.setInvoice(invoice);

        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            orderService.createOrderByAdmin(9L, 88L, reqVO);
        }

        verify(tradeOrderInvoiceService).createInvoice(any(TradeOrderDO.class), eq(invoice));
    }

    /**
     * 023 / SC-225：发票校验失败时订单必须一起回滚（同一事务）。
     */
    @Test
    public void testCreateOrderByAdmin_invoiceFailure_rollsBackOrder() {
        when(productSubscriptionPlanApi.getBySkuId(302L)).thenReturn(CommonResult.success(null));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-AGENT-INV-FAIL");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1L));
        mockPersonalPrice();
        doThrow(new ServiceException(INVOICE_ORDER_AMOUNT_ZERO))
                .when(tradeOrderInvoiceService).createInvoice(any(), any());

        AppInvoiceApplyBaseVO invoice = new AppInvoiceApplyBaseVO();
        invoice.setType(1);
        invoice.setTitleKind(1);
        invoice.setTitleName("测试企业");
        invoice.setTaxNo("91320104660690975E");
        AppTradeOrderCreateReqVO reqVO = personalCreateReq();
        reqVO.setInvoice(invoice);

        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            assertThrows(ServiceException.class, () -> orderService.createOrderByAdmin(9L, 88L, reqVO));
        }

        assertEquals(0L, tradeOrderMapper.selectCountByUserIdAndStatus(88L, null, null));
    }

    @Test
    public void testCancelOrderByMember_agentOrderRejected() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(), null, null,
                LocalDateTime.now());
        TradeOrderDO update = new TradeOrderDO();
        update.setId(order.getId());
        update.setAgentUserId(9L);
        tradeOrderMapper.updateById(update);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> orderService.cancelOrderByMember(88L, order.getId()));
        assertEquals(AGENT_ORDER_CANCEL_NOT_SUPPORTED.getCode(), exception.getCode());
    }

    @Test
    public void testCreateOrder_enterpriseAdminWithCompanyInvoice_snapshotsOrg() {
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(enterpriseOrg(1)));
        when(memberOrgApi.getSeatTotal(88L)).thenReturn(CommonResult.success(0));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-ENT");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1L));
        mockEnterprisePrice();

        // user_ip / terminal 来自 ServletUtils / WebFrameworkUtils，单测里没有请求上下文
        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            TradeOrderDO order = orderService.createOrder(88L, enterpriseCreateReq(1));
            assertEquals(88L, order.getMaxlabelOrgId());
        }
    }

    @Test
    public void testCreateOrder_enterpriseAdminWithoutInvoice_succeeds() {
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(enterpriseOrg(1)));
        when(memberOrgApi.getSeatTotal(88L)).thenReturn(CommonResult.success(0));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-ENT");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1L));
        mockEnterprisePrice();

        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            TradeOrderDO order = orderService.createOrder(88L, enterpriseCreateReq(null));
            assertEquals(88L, order.getMaxlabelOrgId());
        }
    }

    // ==================== Q75：购买数量 = 购买后总席位数 ====================

    @Test
    public void testCreateOrder_enterpriseSeatsBelowCurrent_rejected() {
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(enterpriseOrg(1)));
        when(memberOrgApi.getSeatTotal(88L)).thenReturn(CommonResult.success(5));
        mockEnterprisePrice();

        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            // 当前 5 席，只买 2 席 → 下单即拒绝，不能等到支付回调（否则买家已被扣款）
            ServiceException exception = assertThrows(ServiceException.class,
                    () -> orderService.createOrder(88L, enterpriseCreateReq(null, 2)));
            assertEquals(ErrorCodeConstants.MEMBER_ORG_RENEWAL_SEATS_TOO_FEW.getCode(), exception.getCode());
        }
    }

    @Test
    public void testCreateOrder_enterpriseSeatsEqualCurrent_succeeds() {
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(enterpriseOrg(1)));
        when(memberOrgApi.getSeatTotal(88L)).thenReturn(CommonResult.success(2));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-ENT");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1L));
        mockEnterprisePrice();

        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            TradeOrderDO order = orderService.createOrder(88L, enterpriseCreateReq(null, 2));
            assertEquals(88L, order.getMaxlabelOrgId());
        }
    }

    @Test
    public void testUpdateOrderPaid_enterpriseVirtualOrder_completesDirectly() {
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(enterpriseOrg(1)));
        when(memberOrgApi.getSeatTotal(88L)).thenReturn(CommonResult.success(0));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-ENT");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1001L));
        mockEnterprisePrice();

        TradeOrderDO order;
        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);
            order = orderService.createOrder(88L, enterpriseCreateReq(1));
        }

        PayOrderRespDTO payOrder = new PayOrderRespDTO();
        payOrder.setId(1001L);
        payOrder.setStatus(PayOrderStatusEnum.SUCCESS.getStatus());
        payOrder.setChannelCode("mock");
        payOrder.setChannelOrderNo("MOCK-1");
        payOrder.setMerchantOrderId(String.valueOf(order.getId()));
        payOrder.setPrice(order.getPayPrice());
        payOrder.setSuccessTime(LocalDateTime.now());
        when(payOrderApi.getOrder(1001L)).thenReturn(CommonResult.success(payOrder));

        orderService.updateOrderPaid(order.getId(), 1001L);

        TradeOrderDO dbOrder = tradeOrderMapper.selectById(order.getId());
        assertEquals(TradeOrderStatusEnum.COMPLETED.getStatus(), dbOrder.getStatus());
        assertNotNull(dbOrder.getFinishTime());
    }

    @Test
    public void testUpdateOrderPaid_personalSubscriptionVirtualOrder_completesDirectly() {
        when(productSubscriptionPlanApi.getBySkuId(302L)).thenReturn(CommonResult.success(personalPlan()));
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-SUB");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1002L));
        mockPersonalPrice();

        TradeOrderDO order;
        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);
            order = orderService.createOrder(88L, personalCreateReq());
        }
        assertEquals(Boolean.TRUE, order.getMaxlabelSubscription());

        PayOrderRespDTO payOrder = new PayOrderRespDTO();
        payOrder.setId(1002L);
        payOrder.setStatus(PayOrderStatusEnum.SUCCESS.getStatus());
        payOrder.setChannelCode("mock");
        payOrder.setChannelOrderNo("MOCK-SUB-1");
        payOrder.setMerchantOrderId(String.valueOf(order.getId()));
        payOrder.setPrice(order.getPayPrice());
        payOrder.setSuccessTime(LocalDateTime.now());
        when(payOrderApi.getOrder(1002L)).thenReturn(CommonResult.success(payOrder));

        orderService.updateOrderPaid(order.getId(), 1002L);

        TradeOrderDO dbOrder = tradeOrderMapper.selectById(order.getId());
        assertEquals(TradeOrderStatusEnum.COMPLETED.getStatus(), dbOrder.getStatus());
        assertNotNull(dbOrder.getFinishTime());
    }

    @Test
    public void testCreateOrder_nonAdminBuyerRejected() {
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(null));
        mockEnterprisePrice();

        ServiceException exception = assertThrows(ServiceException.class,
                () -> orderService.createOrder(88L, enterpriseCreateReq(1)));
        assertEquals(ENTERPRISE_ORDER_BUYER_NOT_ADMIN.getCode(), exception.getCode());
    }

    @Test
    public void testCreateOrder_personalInvoiceRejected() {
        when(productSubscriptionPlanApi.getBySkuId(301L)).thenReturn(CommonResult.success(enterprisePlan()));
        when(memberOrgApi.getByMemberId(88L)).thenReturn(CommonResult.success(enterpriseOrg(1)));
        mockEnterprisePrice();

        ServiceException exception = assertThrows(ServiceException.class,
                () -> orderService.createOrder(88L, enterpriseCreateReq(2)));
        assertEquals(ENTERPRISE_ORDER_INVOICE_TITLE_REQUIRED.getCode(), exception.getCode());
    }

    // ==================== 超时自动取消：对公单必须被跳过（T481 / FR-212 / SC-075）====================

    @Test
    public void testCancelOrderBySystem_skipOfflineOrder_butCancelNormalOne() {
        LocalDateTime expired = LocalDateTime.now().minusHours(3); // 早过 2h 期限
        TradeOrderDO offlineOrder = createWaitingOfflineOrder();
        TradeOrderDO expiredPatch = new TradeOrderDO();
        expiredPatch.setId(offlineOrder.getId());
        expiredPatch.setCreateTime(expired);
        tradeOrderMapper.updateById(expiredPatch);
        TradeOrderDO normalOrder = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(),
                PayChannelEnum.WX_LITE.getCode(), 7788L, expired);

        int count = orderService.cancelOrderBySystem();

        // 只取消了普通单（SC-075 的两半：**对公单留、普通单照旧被取消**）
        assertEquals(1, count);
        assertEquals(TradeOrderStatusEnum.UNPAID.getStatus(),
                tradeOrderMapper.selectById(offlineOrder.getId()).getStatus());
        assertEquals(TradeOrderStatusEnum.CANCELED.getStatus(),
                tradeOrderMapper.selectById(normalOrder.getId()).getStatus());
        assertEquals(TradeOrderCancelTypeEnum.PAY_TIMEOUT.getType(),
                tradeOrderMapper.selectById(normalOrder.getId()).getCancelType());
        // ⚠️ 对公单的 payOrderId 是 null，**绝不能**被传进 pay RPC（R45 的那句兜底）
        verify(payOrderApi, never()).getOrder(isNull());
    }

    @Test
    public void testCancelOrderBySystem_offlineOrderNotCanceled_evenIfCalledDirectly() {
        // 第二道保护：**直接**调单个订单的自动取消（比如有人手工触发），对公单照样不被砍
        TradeOrderDO offlineOrder = createWaitingOfflineOrder();

        orderService.cancelOrderBySystem(offlineOrder);

        assertEquals(TradeOrderStatusEnum.UNPAID.getStatus(),
                tradeOrderMapper.selectById(offlineOrder.getId()).getStatus());
        verify(payOrderApi, never()).getOrder(isNull());
    }

    // ==================== 后台取消订单（T486 / FR-213）====================

    @Test
    public void testCancelOrderByAdmin_success() {
        TradeOrderDO order = createWaitingOfflineOrder();
        TradeOrderCancelReqVO reqVO = new TradeOrderCancelReqVO();
        reqVO.setId(order.getId());
        reqVO.setReason("客户已放弃打款");

        orderService.cancelOrderByAdmin(reqVO);

        TradeOrderDO dbOrder = tradeOrderMapper.selectById(order.getId());
        assertEquals(TradeOrderStatusEnum.CANCELED.getStatus(), dbOrder.getStatus());
        // 取消类型独立一个取值：**"谁清的"要看得出来**，不能混进「超时未支付」
        assertEquals(TradeOrderCancelTypeEnum.ADMIN_CANCEL.getType(), dbOrder.getCancelType());
        // 留痕：原因写进后台可见的备注
        assertEquals("客户已放弃打款", dbOrder.getRemark());
    }

    @Test
    public void testCancelOrderByAdmin_paidOrder_fail() {
        // 已支付的（含已确认收款的）MUST 走**退款**，不能用取消 —— 取消不改金额，账对不上（FR-213）
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNDELIVERED.getStatus(),
                PayChannelEnum.OFFLINE.getCode(), 9999L, LocalDateTime.now());
        offlinePaymentService.createOfflinePayment(order.getId());
        TradeOrderCancelReqVO reqVO = new TradeOrderCancelReqVO();
        reqVO.setId(order.getId());

        assertServiceException(() -> orderService.cancelOrderByAdmin(reqVO), ORDER_CANCEL_FAIL_STATUS_NOT_UNPAID);
        assertEquals(TradeOrderStatusEnum.UNDELIVERED.getStatus(),
                tradeOrderMapper.selectById(order.getId()).getStatus());
    }

    @Test
    public void testCancelOrderByAdmin_confirmedOfflineOrder_canStillBeCanceledBeforeReceipt() {
        // 「关掉对公转账」后**已经产生的待收款单不受影响**：仍能取消（FR-210 的下半句）——
        // 这条不依赖任何开关，写出来是为了钉住"确认收款与取消互不牵连"
        TradeOrderDO order = createWaitingOfflineOrder();
        TradeOrderCancelReqVO reqVO = new TradeOrderCancelReqVO();
        reqVO.setId(order.getId());

        orderService.cancelOrderByAdmin(reqVO);

        assertEquals(TradeOrderStatusEnum.CANCELED.getStatus(),
                tradeOrderMapper.selectById(order.getId()).getStatus());
        // 取消之后**不能再确认收款**（FR-214）
        assertServiceException(() -> orderService.confirmOfflinePaid(
                confirmReqVO(order.getId(), "2026101600012345"), 249L),
                ORDER_CONFIRM_OFFLINE_PAID_FAIL_CANCELED);
    }

    // ==================== 010 追加：发货地址 ====================

    private TradeOrderDeliveryReqVO deliveryReqVO(TradeOrderDO order) {
        return new TradeOrderDeliveryReqVO().setId(order.getId())
                .setLogisticsId(1L).setLogisticsNo("SF1234567890");
    }

    @Test
    public void testDeliveryOrder_expressWithoutFromAddress_rejected() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNDELIVERED.getStatus(),
                null, null, LocalDateTime.now());

        assertServiceException(() -> orderService.deliveryOrder(deliveryReqVO(order)),
                ORDER_DELIVERY_FROM_ADDRESS_REQUIRED);

        // 订单仍是待发货
        assertEquals(TradeOrderStatusEnum.UNDELIVERED.getStatus(),
                tradeOrderMapper.selectById(order.getId()).getStatus());
    }

    // ==================== 014 印刷定制：建单标记与订单项 ====================

    private AppTradeOrderCreateReqVO customizationCreateReq() {
        AppCustomizationSpecReqVO spec = new AppCustomizationSpecReqVO();
        spec.setMaterialId(3L);
        spec.setWidth(50);
        spec.setHeight(100);
        spec.setQuantity(1000);
        spec.setMode(2);
        spec.setForm(2);
        spec.setRowCount(1);
        spec.setColumnCount(1);

        AppTradeOrderCreateReqVO reqVO = new AppTradeOrderCreateReqVO();
        reqVO.setItems(new ArrayList<>()); // 定制单由服务端生成订单项，不需要购物车入参
        reqVO.setAddressId(7L);
        reqVO.setDeliveryType(1);
        reqVO.setCustomization(spec);
        return reqVO;
    }

    private void mockCustomizationPrice() {
        // 报价 455.20 元 / 1000 张：单价 46、差额 480 分记入商品优惠（R90）
        TradePriceCalculateRespBO calculateRespBO = new TradePriceCalculateRespBO();
        calculateRespBO.setType(0);
        calculateRespBO.setDeliveryType(1);
        TradePriceCalculateRespBO.Price price = new TradePriceCalculateRespBO.Price();
        price.setTotalPrice(46000);
        price.setDiscountPrice(480);
        price.setDeliveryPrice(0);
        price.setCouponPrice(0);
        price.setPointPrice(0);
        price.setVipPrice(0);
        price.setPayPrice(45520);
        calculateRespBO.setPrice(price);
        TradePriceCalculateRespBO.OrderItem item = new TradePriceCalculateRespBO.OrderItem();
        item.setSpuId(990001L).setSkuId(990002L).setCount(1000).setSelected(true)
                .setPrice(46).setDiscountPrice(480).setPayPrice(45520).setSpuName("印刷定制 · 可移除铜版");
        calculateRespBO.setItems(List.of(item));
        when(customizationPriceService.calculateOrderPrice(any(), any())).thenReturn(calculateRespBO);
    }

    /**
     * 定制单建单：打上 `customization` 标记，订单项恰好 1 条且不带 cartId（FR-379），金额来自定制报价。
     */
    @Test
    public void testCreateOrder_customization_marksOrderAndSingleItemWithoutCartId() {
        when(tradeNoRedisDAO.generate(any())).thenReturn("NO-CUS");
        when(payOrderApi.createOrder(any())).thenReturn(CommonResult.success(1L));
        MemberAddressRespDTO address = new MemberAddressRespDTO();
        address.setId(7L);
        address.setName("张三");
        address.setMobile("13800008888");
        address.setAreaId(110101);
        address.setDetailAddress("xx 路 1 号");
        when(addressApi.getAddress(7L, 88L)).thenReturn(CommonResult.success(address));
        mockCustomizationPrice();

        try (MockedStatic<ServletUtils> servletUtils = mockStatic(ServletUtils.class);
             MockedStatic<WebFrameworkUtils> webFrameworkUtils = mockStatic(WebFrameworkUtils.class)) {
            servletUtils.when(ServletUtils::getClientIP).thenReturn("127.0.0.1");
            webFrameworkUtils.when(WebFrameworkUtils::getTerminal).thenReturn(0);

            TradeOrderDO order = orderService.createOrder(88L, customizationCreateReq());

            assertEquals(Boolean.TRUE, order.getCustomization());
            assertEquals(45520, order.getPayPrice());
            List<TradeOrderItemDO> items = tradeOrderItemMapper.selectListByOrderId(order.getId());
            assertEquals(1, items.size());
            assertNull(items.get(0).getCartId());
            assertEquals(1000, items.get(0).getCount());
            assertEquals(46, items.get(0).getPrice());
            assertEquals(480, items.get(0).getDiscountPrice());
            assertEquals(45520, items.get(0).getPayPrice());
        }
    }

    // ==================== 买家删除订单（假删除） ====================

    /**
     * 买家删除：只置 `user_deleted`。
     *
     * ⚠️ 最要紧的是 `getDeleted()` 仍为 false —— 如果误用 `deleteById`，
     * 运营后台也会跟着查不到（需求：运营人员可见）。
     */
    @Test
    public void testDeleteOrder_canceled_hiddenFromMemberOnly() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.CANCELED.getStatus(), null, null,
                LocalDateTime.now());

        orderService.deleteOrder(order.getUserId(), order.getId());

        TradeOrderDO actual = tradeOrderMapper.selectById(order.getId());
        assertNotNull(actual, "运营后台仍要能查到");
        assertEquals(Boolean.TRUE, actual.getUserDeleted());
        assertEquals(Boolean.FALSE, actual.getDeleted(), "不能走全局逻辑删除");
        // 买家侧：列表 / 计数 / 详情都不可见
        assertTrue(tradeOrderMapper.selectPage(new AppTradeOrderPageReqVO(), order.getUserId())
                .getList().isEmpty());
        assertEquals(0L, tradeOrderMapper.selectCountByUserIdAndStatus(
                order.getUserId(), null, null).longValue());
        assertNull(tradeOrderMapper.selectOrderByIdAndUserId(order.getId(), order.getUserId()));
    }

    @Test
    public void testDeleteOrder_completed_allowed() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.COMPLETED.getStatus(), null, null,
                LocalDateTime.now());

        orderService.deleteOrder(order.getUserId(), order.getId());

        assertEquals(Boolean.TRUE, tradeOrderMapper.selectById(order.getId()).getUserDeleted());
    }

    @Test
    public void testDeleteOrder_unpaid_fail() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(), null, null,
                LocalDateTime.now());

        assertServiceException(() -> orderService.deleteOrder(order.getUserId(), order.getId()),
                ORDER_DELETE_FAIL_STATUS);
        assertEquals(Boolean.FALSE, tradeOrderMapper.selectById(order.getId()).getUserDeleted());
    }

    @Test
    public void testDeliveryOrder_expressWithFromAddress_saved() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNDELIVERED.getStatus(),
                null, null, LocalDateTime.now());
        TradeOrderDeliveryReqVO reqVO = deliveryReqVO(order)
                .setDeliveryFromAreaId(110108)
                .setDeliveryFromAddress("西北旺亮甲店永丰中路100号北京人才教育基地红楼107");

        orderService.deliveryOrder(reqVO);

        TradeOrderDO updated = tradeOrderMapper.selectById(order.getId());
        assertEquals(TradeOrderStatusEnum.DELIVERED.getStatus(), updated.getStatus());
        assertEquals(110108, updated.getDeliveryFromAreaId());
        assertEquals("西北旺亮甲店永丰中路100号北京人才教育基地红楼107", updated.getDeliveryFromAddress());
    }

    // ==================== 015 用户修改收货地址 ====================

    private AppTradeOrderUpdateAddressReqVO updateAddressReq(Long id) {
        AppTradeOrderUpdateAddressReqVO reqVO = new AppTradeOrderUpdateAddressReqVO();
        reqVO.setId(id);
        reqVO.setReceiverName("李四");
        reqVO.setReceiverMobile("13900001111");
        reqVO.setReceiverAreaId(310101);
        reqVO.setReceiverDetailAddress("上海市黄浦区新地址 2 号");
        return reqVO;
    }

    @Test
    public void testUpdateOrderAddress_member_success() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNDELIVERED.getStatus(), null, null,
                LocalDateTime.now());

        orderService.updateOrderAddress(order.getUserId(), updateAddressReq(order.getId()));

        TradeOrderDO updated = tradeOrderMapper.selectById(order.getId());
        assertEquals("李四", updated.getReceiverName());
        assertEquals("13900001111", updated.getReceiverMobile());
        assertEquals(310101, updated.getReceiverAreaId());
        assertEquals("上海市黄浦区新地址 2 号", updated.getReceiverDetailAddress());
        // 状态与金额不变
        assertEquals(TradeOrderStatusEnum.UNDELIVERED.getStatus(), updated.getStatus());
        assertEquals(order.getPayPrice(), updated.getPayPrice());
    }

    @Test
    public void testUpdateOrderAddress_notOwner_fail() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNDELIVERED.getStatus(), null, null,
                LocalDateTime.now());

        assertServiceException(() -> orderService.updateOrderAddress(order.getUserId() + 1,
                updateAddressReq(order.getId())), ORDER_NOT_FOUND);
        assertEquals("张三", tradeOrderMapper.selectById(order.getId()).getReceiverName());
    }

    @Test
    public void testUpdateOrderAddress_notUndelivered_fail() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.DELIVERED.getStatus(), null, null,
                LocalDateTime.now());

        assertServiceException(() -> orderService.updateOrderAddress(order.getUserId(),
                updateAddressReq(order.getId())), ORDER_UPDATE_ADDRESS_FAIL_STATUS_NOT_DELIVERED);
        assertEquals("张三", tradeOrderMapper.selectById(order.getId()).getReceiverName());
    }

    // ==================== 对公订单改价（2026-11-04 所有者拍板） ====================

    private TradeOrderUpdatePriceReqVO updatePriceReq(Long id, int adjustPrice) {
        TradeOrderUpdatePriceReqVO reqVO = new TradeOrderUpdatePriceReqVO();
        reqVO.setId(id);
        reqVO.setAdjustPrice(adjustPrice);
        return reqVO;
    }

    /**
     * 对公待收款单**没有在线支付单**（008 / Q41），改价不能去调 pay 模块。
     *
     * 之前这里必然报「支付订单不存在」并整笔回滚 —— 现在只更新订单金额，
     * 确认收款时 `confirmOfflinePaid` 会按订单实付造支付单。
     */
    @Test
    public void testUpdateOrderPrice_offlineWaiting_succeedsWithoutPayOrder() {
        TradeOrderDO order = createWaitingOfflineOrder();
        int oldPayPrice = order.getPayPrice();

        orderService.updateOrderPrice(updatePriceReq(order.getId(), -1000));

        TradeOrderDO updated = tradeOrderMapper.selectById(order.getId());
        assertEquals(oldPayPrice - 1000, updated.getPayPrice());
        assertEquals(-1000, updated.getAdjustPrice());
        // 没有支付单可更新，也不应去调 pay 模块
        verify(payOrderApi, never()).updatePayOrderPrice(any(), any());
    }

    /** 普通在线支付单：行为不变，仍要把新金额同步给支付单。 */
    @Test
    public void testUpdateOrderPrice_onlineOrder_stillSyncsPayOrder() {
        when(payOrderApi.updatePayOrderPrice(any(), any())).thenReturn(CommonResult.success(true));
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(),
                PayChannelEnum.WX_LITE.getCode(), 7788L, LocalDateTime.now());

        orderService.updateOrderPrice(updatePriceReq(order.getId(), -1000));

        assertEquals(order.getPayPrice() - 1000,
                tradeOrderMapper.selectById(order.getId()).getPayPrice());
        verify(payOrderApi).updatePayOrderPrice(7788L, order.getPayPrice() - 1000);
    }

    // ==================== 累计调价语义（2026-11-25）：未支付订单可多次改价 ====================

    /**
     * `reqVO.adjustPrice` 是**累计调价总额**，不是本次增减额：
     * 第二次提交 -5 元表示「总调价 -5 元」，按差额 +5 元更新，不会重复扣款。
     */
    @Test
    public void testUpdateOrderPrice_cumulative_adjustsByDifference() {
        when(payOrderApi.updatePayOrderPrice(any(), any())).thenReturn(CommonResult.success(true));
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(),
                PayChannelEnum.WX_LITE.getCode(), 7788L, LocalDateTime.now());
        int originPayPrice = order.getPayPrice();

        // 第 1 次：累计调价 -10 元
        orderService.updateOrderPrice(updatePriceReq(order.getId(), -1000));
        // 第 2 次：累计调价 -5 元 → 本次差额 +5 元（旧实现会再减 5 元）
        orderService.updateOrderPrice(updatePriceReq(order.getId(), -500));

        TradeOrderDO updated = tradeOrderMapper.selectById(order.getId());
        assertEquals(-500, updated.getAdjustPrice());
        assertEquals(originPayPrice - 500, updated.getPayPrice());
        // 订单项同样按差额累计
        TradeOrderItemDO orderItem = tradeOrderItemMapper.selectListByOrderId(order.getId()).get(0);
        assertEquals(-500, orderItem.getAdjustPrice());
        assertEquals(originPayPrice - 500, orderItem.getPayPrice());
        // 支付单同步两次的新金额
        verify(payOrderApi).updatePayOrderPrice(7788L, originPayPrice - 1000);
        verify(payOrderApi).updatePayOrderPrice(7788L, originPayPrice - 500);

        // 第 3 次：累计调回 0 元，应付金额回到原价
        orderService.updateOrderPrice(updatePriceReq(order.getId(), 0));
        updated = tradeOrderMapper.selectById(order.getId());
        assertEquals(0, updated.getAdjustPrice());
        assertEquals(originPayPrice, updated.getPayPrice());
    }

    /** 提交的累计调价与当前一致：不更新、不调支付单（避免重复提交产生重复扣款） */
    @Test
    public void testUpdateOrderPrice_sameCumulative_noop() {
        TradeOrderDO order = createOrder(TradeOrderStatusEnum.UNPAID.getStatus(),
                PayChannelEnum.WX_LITE.getCode(), 7788L, LocalDateTime.now());

        orderService.updateOrderPrice(updatePriceReq(order.getId(), 0));

        TradeOrderDO updated = tradeOrderMapper.selectById(order.getId());
        assertEquals(0, updated.getAdjustPrice());
        assertEquals(order.getPayPrice(), updated.getPayPrice());
        verify(payOrderApi, never()).updatePayOrderPrice(any(), any());
    }

}
