package cn.iocoder.yudao.module.member.enums.org;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * MaxLabel 企业认证申请状态
 */
@Getter
@AllArgsConstructor
public enum MaxLabelOrgCertStatusEnum {

    PENDING(0, "待审核"),
    APPROVED(1, "已通过"),
    REJECTED(2, "已驳回");

    private final Integer status;
    private final String name;

}
