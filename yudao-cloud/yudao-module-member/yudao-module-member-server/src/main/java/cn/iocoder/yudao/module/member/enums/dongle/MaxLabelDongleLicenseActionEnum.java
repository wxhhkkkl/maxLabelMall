package cn.iocoder.yudao.module.member.enums.dongle;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 加密狗授权流水动作（026）
 */
@AllArgsConstructor
@Getter
public enum MaxLabelDongleLicenseActionEnum {

    INITIAL(1, "首次授权"),
    ORDER_RENEW(2, "订单续费"),
    ADMIN_ADJUST(3, "管理端续费/调整"),
    REFUND_ROLLBACK(4, "退款回滚");

    private final Integer action;
    private final String name;

    public static MaxLabelDongleLicenseActionEnum valueOf(Integer action) {
        for (MaxLabelDongleLicenseActionEnum value : values()) {
            if (Objects.equals(value.action, action)) {
                return value;
            }
        }
        return null;
    }

    public static String nameOf(Integer action) {
        MaxLabelDongleLicenseActionEnum value = valueOf(action);
        return value == null ? "" : value.getName();
    }

}
