package cn.iocoder.yudao.module.member.enums.dongle;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 加密狗锁状态（026）
 */
@AllArgsConstructor
@Getter
public enum MaxLabelDongleStatusEnum {

    NORMAL(0, "正常"),
    DISABLED(1, "停用"),
    LOST(2, "挂失");

    private final Integer status;
    private final String name;

    public static MaxLabelDongleStatusEnum valueOf(Integer status) {
        for (MaxLabelDongleStatusEnum value : values()) {
            if (Objects.equals(value.status, status)) {
                return value;
            }
        }
        return null;
    }

    public static String nameOf(Integer status) {
        MaxLabelDongleStatusEnum value = valueOf(status);
        return value == null ? "" : value.getName();
    }

}
