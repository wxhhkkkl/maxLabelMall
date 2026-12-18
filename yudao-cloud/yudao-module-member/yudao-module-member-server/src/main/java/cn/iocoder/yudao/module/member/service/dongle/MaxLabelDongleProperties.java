package cn.iocoder.yudao.module.member.service.dongle;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 加密狗业务配置（026）
 */
@Component
@ConfigurationProperties(prefix = "yudao.maxlabel.dongle")
@Data
public class MaxLabelDongleProperties {

    /** 到期前提醒天数 */
    private int expireRemindDays = 30;

    /** 续费/调整后未刷新超时小时 */
    private int refreshOverdueHours = 72;

    /** 锁内到期与商城到期不一致宽限小时 */
    private int mismatchGraceHours = 24;

    /** 频繁换绑统计窗口（天） */
    private int rebindWindowDays = 30;

    /** 频繁换绑阈值（次） */
    private int rebindMaxTimes = 3;

    /** 同步失败自动重试最大次数 */
    private int syncRetryMax = 5;

    /** 刷新指引文案（下发给 C 端） */
    private String reportGuidance = "请将加密狗插入一台可联网的电脑，安装并打开 Virbox 用户工具（https://lm.virbox.com/tools.html），"
            + "插入加密狗后等待自动升级，或拔插加密狗 / 在用户工具中右键选择「刷新本地加密锁」，完成后即可离线使用。";

}
