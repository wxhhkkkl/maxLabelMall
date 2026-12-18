package cn.iocoder.yudao.module.member.api.dongle.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MemberDongleRespDTO {

    private Long id;
    private String lockNo;
    private Long ownerMemberId;
    private Integer status;
    private String edition;
    private LocalDateTime startTime;
    private LocalDateTime expireTime;

}
