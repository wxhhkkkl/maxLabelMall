package cn.iocoder.yudao.module.member.enums.dongle;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 加密狗异常告警类型（026）
 */
@AllArgsConstructor
@Getter
public enum MaxLabelDongleAlertTypeEnum {

    UNKNOWN_DONGLE("UNKNOWN_DONGLE", "未登记锁", 2),
    DISABLED_DONGLE_USED("DISABLED_DONGLE_USED", "停用/挂失锁使用", 3),
    LICENSE_MISMATCH("LICENSE_MISMATCH", "锁内授权与商城不一致", 2),
    MULTI_ACCOUNT("MULTI_ACCOUNT", "多账号/非绑定会员使用", 2),
    REBIND_FREQUENT("REBIND_FREQUENT", "频繁换绑", 2),
    EXPIRING_SOON("EXPIRING_SOON", "即将到期", 1),
    REFRESH_OVERDUE("REFRESH_OVERDUE", "续费后超期未刷新", 2),
    SYNC_FAILED("SYNC_FAILED", "Virbox 同步失败", 3);

    private final String type;
    private final String name;
    private final Integer defaultSeverity;

    public static MaxLabelDongleAlertTypeEnum valueOfType(String type) {
        for (MaxLabelDongleAlertTypeEnum value : values()) {
            if (Objects.equals(value.type, type)) {
                return value;
            }
        }
        return null;
    }

    public static String nameOf(String type) {
        MaxLabelDongleAlertTypeEnum value = valueOfType(type);
        return value == null ? type : value.getName();
    }

}
