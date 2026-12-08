package cn.iocoder.yudao.module.trade.service.order;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderRespDTO;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderSubmitReqDTO;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderSubmitRespDTO;
import cn.iocoder.yudao.module.pay.enums.PayChannelEnum;
import cn.iocoder.yudao.module.pay.enums.order.PayOrderStatusEnum;
import cn.iocoder.yudao.module.system.api.social.SocialUserApi;
import cn.iocoder.yudao.module.system.api.social.dto.SocialUserRespDTO;
import cn.iocoder.yudao.module.system.enums.social.SocialTypeEnum;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkSubmitRespVO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderDO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderItemDO;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderItemMapper;
import cn.iocoder.yudao.module.trade.dal.mysql.order.TradeOrderMapper;
import cn.iocoder.yudao.module.trade.enums.order.TradeOrderStatusEnum;
import cn.iocoder.yudao.module.trade.framework.order.config.TradeOrderProperties;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.trade.enums.ErrorCodeConstants.*;

/**
 * 代客订单「微信支付链接」Service 实现（051）
 *
 * 链路：
 *   管理端代客下单（微信支付·发链接）→ 订单落库时生成随机令牌
 *   → 客户在微信里打开 `/agent-pay?token=xxx`
 *   → 页面跳公众号网页授权 → 回跳带 code/state
 *   → 本 Service 用 code/state 换 openid → 提交 `wx_pub` JSAPI 支付。
 *
 * 关键口径：
 * · **不需要客户登录**，拿到链接的任何人可支付（所有者 2026-12-03 拍板）；
 *   因此令牌必须随机、不可枚举，详情页不返回客户隐私信息。
 * · 只支持微信内 JSAPI，**不接受客户端指定渠道**，避免复用成任意渠道提交入口。
 * · 令牌只在代客下单页生成；本类不提供后台补生成入口（沿用 017 Q130）。
 */
@Service
@Validated
@Slf4j
public class AgentPayLinkServiceImpl implements AgentPayLinkService {

    @Resource
    private TradeOrderMapper tradeOrderMapper;
    @Resource
    private TradeOrderItemMapper tradeOrderItemMapper;
    @Resource
    private TradeOrderQueryService tradeOrderQueryService;
    @Resource
    private TradeOrderUpdateService tradeOrderUpdateService;
    @Resource
    private PayOrderApi payOrderApi;
    @Resource
    private SocialUserApi socialUserApi;
    @Resource
    private TradeOrderProperties tradeOrderProperties;

    @Override
    public String createPayLink(TradeOrderDO order) {
        String token = IdUtil.fastSimpleUUID();
        tradeOrderMapper.updateById(new TradeOrderDO().setId(order.getId()).setAgentPayToken(token));
        order.setAgentPayToken(token);
        return StrUtil.removeSuffix(tradeOrderProperties.getAgentPayLinkBaseUrl(), "/")
                + "/agent-pay?token=" + token;
    }

    @Override
    public AppAgentPayLinkRespVO getPayLinkOrder(String token, Boolean sync) {
        TradeOrderDO order = validateOrder(token);
        // 支付单已成功但订单还没更新：兜底同步一次（回调延迟 / 页面轮询先到）
        if (Boolean.TRUE.equals(sync) && order.getPayOrderId() != null
                && !Boolean.TRUE.equals(order.getPayStatus())
                && TradeOrderStatusEnum.isUnpaid(order.getStatus())) {
            PayOrderRespDTO payOrder = payOrderApi.getOrder(order.getPayOrderId()).getCheckedData();
            if (payOrder != null && PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
                tradeOrderUpdateService.syncOrderPayStatusQuietly(order.getId(), order.getPayOrderId());
                order = tradeOrderQueryService.getOrder(order.getId());
            }
        }
        return buildResp(order);
    }

    @Override
    public AppAgentPayLinkSubmitRespVO submitPayLink(String token, String code, String state) {
        TradeOrderDO order = validatePayableOrder(token);
        // 1. 公众号网页授权换 openid —— 支付人无需登录，只要在微信里打开链接
        String openid = resolveOpenid(token, code, state);
        // 2. 只提交 wx_pub（JSAPI），渠道由服务端固定
        PayOrderSubmitReqDTO submitReqDTO = new PayOrderSubmitReqDTO();
        submitReqDTO.setId(order.getPayOrderId());
        submitReqDTO.setChannelCode(PayChannelEnum.WX_PUB.getCode());
        submitReqDTO.setChannelExtras(Map.of("openid", openid));
        PayOrderSubmitRespDTO respDTO = payOrderApi.submitOrder(submitReqDTO, ServletUtils.getClientIP())
                .getCheckedData();
        return new AppAgentPayLinkSubmitRespVO().setStatus(respDTO.getStatus())
                .setDisplayMode(respDTO.getDisplayMode())
                .setDisplayContent(respDTO.getDisplayContent());
    }

    private String resolveOpenid(String token, String code, String state) {
        try {
            SocialUserRespDTO socialUser = socialUserApi.getSocialUserByCode(
                    UserTypeEnum.MEMBER.getValue(), SocialTypeEnum.WECHAT_MP.getType(), code, state)
                    .getCheckedData();
            if (socialUser != null && StrUtil.isNotBlank(socialUser.getOpenid())) {
                return socialUser.getOpenid();
            }
        } catch (ServiceException ex) {
            log.warn("[resolveOpenid][token({}) 微信授权失败]", token, ex);
        }
        throw exception(AGENT_ORDER_PAY_LINK_AUTH_FAIL);
    }

    private TradeOrderDO validateOrder(String token) {
        TradeOrderDO order = StrUtil.isBlank(token) ? null : tradeOrderMapper.selectByAgentPayToken(token);
        if (order == null || order.getAgentUserId() == null) {
            throw exception(AGENT_ORDER_PAY_LINK_INVALID);
        }
        return order;
    }

    private TradeOrderDO validatePayableOrder(String token) {
        TradeOrderDO order = validateOrder(token);
        if (!TradeOrderStatusEnum.isUnpaid(order.getStatus()) || Boolean.TRUE.equals(order.getPayStatus())
                || order.getPayOrderId() == null || isExpired(order)) {
            throw exception(AGENT_ORDER_PAY_LINK_STATUS_INVALID);
        }
        return order;
    }

    private boolean isExpired(TradeOrderDO order) {
        return order.getCreateTime() != null
                && order.getCreateTime().plus(tradeOrderProperties.getPayExpireTime()).isBefore(LocalDateTime.now());
    }

    private AppAgentPayLinkRespVO buildResp(TradeOrderDO order) {
        AppAgentPayLinkRespVO resp = new AppAgentPayLinkRespVO();
        resp.setOrderNo(order.getNo());
        resp.setPayPrice(order.getPayPrice());
        resp.setOrderStatus(order.getStatus());
        resp.setPayStatus(Boolean.TRUE.equals(order.getPayStatus()));
        if (order.getCreateTime() != null) {
            resp.setExpireTime(order.getCreateTime().plus(tradeOrderProperties.getPayExpireTime()));
        }
        List<TradeOrderItemDO> items = tradeOrderItemMapper.selectListByOrderId(order.getId());
        resp.setItems(CollUtil.isEmpty(items) ? List.of() : items.stream().map(item -> {
            AppAgentPayLinkRespVO.Item itemVO = new AppAgentPayLinkRespVO.Item();
            itemVO.setSpuName(item.getSpuName());
            itemVO.setPropertiesText(formatProperties(item.getProperties()));
            itemVO.setCount(item.getCount());
            itemVO.setPayPrice(item.getPayPrice());
            return itemVO;
        }).collect(Collectors.toList()));
        return resp;
    }

    private static String formatProperties(List<TradeOrderItemDO.Property> properties) {
        if (CollUtil.isEmpty(properties)) {
            return null;
        }
        return properties.stream()
                .map(property -> property.getPropertyName() + "：" + property.getValueName())
                .collect(Collectors.joining(" / "));
    }

}
