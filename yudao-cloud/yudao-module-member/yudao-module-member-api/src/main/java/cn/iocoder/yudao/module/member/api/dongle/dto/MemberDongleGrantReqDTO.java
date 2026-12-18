package cn.iocoder.yudao.module.member.api.dongle.dto;

import lombok.Data;

@Data
public class MemberDongleGrantReqDTO {

    private Long dongleId;
    private Long memberId;
    private Long orderId;
    private Long orderItemId;
    private String orderNo;
    private Integer periodMonths;
    private String remark;

}
