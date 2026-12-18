package cn.iocoder.yudao.module.member.enums.dongle;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加密狗 Virbox 同步状态（026）
 */
@AllArgsConstructor
@Getter
public enum MaxLabelDongleSyncStatusEnum {

    PENDING(0, "待同步"),
    SUCCESS(1, "已同步"),
    FAILED(2, "同步失败");

    private final Integer status;
    private final String name;

}
