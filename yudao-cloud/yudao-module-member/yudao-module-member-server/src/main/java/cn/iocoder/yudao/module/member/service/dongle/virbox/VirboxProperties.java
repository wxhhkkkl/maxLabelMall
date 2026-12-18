package cn.iocoder.yudao.module.member.service.dongle.virbox;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Virbox 云签硬件锁 OpenAPI 配置（026）
 */
@Component
@ConfigurationProperties(prefix = "yudao.maxlabel.virbox")
@Data
public class VirboxProperties {

    /** 是否调用真实 OpenAPI；false 时使用 Mock（本地/测试） */
    private boolean enabled = true;

    /** OpenAPI 基地址 */
    private String baseUrl = "https://openapi.senseyun.com";

    /** SenseAppID（.env Virbox_AppID） */
    private String appId;

    /** SenseSign 密钥（.env Virbox_Secret） */
    private String secret;

    /** 产品许可 ID（maxlabel = 20261208） */
    private Long licenseId = 20261208L;

    /** 最大并发数（0 不限制） */
    private Integer concurrent = 1;

    /** 并发类型：process / winUserSession */
    private String concurrentType = "winUserSession";

    /** 功能模块列表 */
    private List<Integer> modules = new ArrayList<>(List.of(1));

    /** 登记/授权时是否自动开启在线自动升级 */
    private boolean autoUpgradeOnRegister = true;

    /** 商城时间转换时区 */
    private String zone = "Asia/Shanghai";

    private int connectTimeoutMs = 3000;
    private int readTimeoutMs = 5000;

}
