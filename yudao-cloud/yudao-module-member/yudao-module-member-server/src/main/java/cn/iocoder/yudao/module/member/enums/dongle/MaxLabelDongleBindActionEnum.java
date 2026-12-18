package cn.iocoder.yudao.module.member.enums.dongle;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加密狗绑定日志动作（026）
 */
@AllArgsConstructor
@Getter
public enum MaxLabelDongleBindActionEnum {

    BIND(1, "绑定"),
    UNBIND(2, "解绑"),
    REBIND(3, "换绑");

    private final Integer action;
    private final String name;

}
