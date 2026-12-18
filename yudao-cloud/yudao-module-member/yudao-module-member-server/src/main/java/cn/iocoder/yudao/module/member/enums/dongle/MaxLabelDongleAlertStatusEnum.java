package cn.iocoder.yudao.module.member.enums.dongle;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 加密狗告警处理状态（026）
 */
@AllArgsConstructor
@Getter
public enum MaxLabelDongleAlertStatusEnum {

    PENDING(0, "待处理"),
    HANDLED(1, "已处理"),
    IGNORED(2, "已忽略");

    private final Integer status;
    private final String name;

    public static MaxLabelDongleAlertStatusEnum valueOf(Integer status) {
        for (MaxLabelDongleAlertStatusEnum value : values()) {
            if (Objects.equals(value.status, status)) {
                return value;
            }
        }
        return null;
    }

    public static String nameOf(Integer status) {
        MaxLabelDongleAlertStatusEnum value = valueOf(status);
        return value == null ? "" : value.getName();
    }

}
