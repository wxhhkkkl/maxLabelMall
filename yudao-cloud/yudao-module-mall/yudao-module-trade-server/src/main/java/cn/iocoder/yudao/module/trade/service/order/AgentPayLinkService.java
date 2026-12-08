package cn.iocoder.yudao.module.trade.service.order;

import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkSubmitRespVO;
import cn.iocoder.yudao.module.trade.dal.dataobject.order.TradeOrderDO;

/**
 * 代客订单「微信支付链接」Service（051）
 */
public interface AgentPayLinkService {

    /**
     * 为代客订单生成微信支付链接，并把令牌持久化到订单
     *
     * @param order 代客订单（必须已落库）
     * @return 完整链接（含 token）
     */
    String createPayLink(TradeOrderDO order);

    /**
     * 公开接口：按令牌查询支付页详情
     *
     * @param token 支付链接令牌
     * @param sync  是否主动同步支付结果
     * @return 详情
     */
    AppAgentPayLinkRespVO getPayLinkOrder(String token, Boolean sync);

    /**
     * 公开接口：提交微信 JSAPI 支付
     *
     * @param token 支付链接令牌
     * @param code  公众号网页授权 code
     * @param state 公众号网页授权 state
     * @return JSAPI 下单参数
     */
    AppAgentPayLinkSubmitRespVO submitPayLink(String token, String code, String state);

}
