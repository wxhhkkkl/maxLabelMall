package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminDonglePageReqVO extends PageParam {

    private String lockNo;
    private String ownerMemberMobile;
    private Integer status;
    private Boolean bound;
    private Integer syncStatus;
    private LocalDateTime expireStart;
    private LocalDateTime expireEnd;
    private Boolean expiringSoon;
    private Boolean expired;
    private Boolean hasAlert;

}
