package cn.iocoder.yudao.module.trade.framework.order.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

import java.time.Duration;

/**
 * 交易订单的配置项
 *
 * @author LeeYan9
 * @since 2022-09-15
 */
@ConfigurationProperties(prefix = "yudao.trade.order")
@Data
@Validated
public class TradeOrderProperties {

    private static final String PAY_APP_KEY_DEFAULT = "mall";

    /**
     * 支付应用标识
     *
     * 在 pay 模块的 [支付管理 -> 应用信息] 里添加
     */
    @NotEmpty(message = "Pay 应用标识不能为空")
    private String payAppKey = PAY_APP_KEY_DEFAULT;

    /**
     * 支付超时时间
     */
    @NotNull(message = "支付超时时间不能为空")
    private Duration payExpireTime;

    /**
     * 收货超时时间
     */
    @NotNull(message = "收货超时时间不能为空")
    private Duration receiveExpireTime;

    /**
     * 评论超时时间
     */
    @NotNull(message = "评论超时时间不能为空")
    private Duration commentExpireTime;

    /**
     * 是否同步订单状态到微信小程序
     */
    @NotNull(message = "是否同步订单状态到微信小程序不能为空")
    private Boolean statusSyncToWxaEnable;

    /**
     * 代客订单「微信支付链接」的前端站点地址（末尾不要带斜杠）
     *
     * 链接形如 `{agentPayLinkBaseUrl}/agent-pay?token=xxx`，由管理端复制后发给客户。
     * 该域名 MUST 与公众号后台配置的「网页授权域名」一致，否则微信 OAuth 会拒绝跳转。
     */
    private String agentPayLinkBaseUrl = "https://new.yuwangchenfa.com";

}
