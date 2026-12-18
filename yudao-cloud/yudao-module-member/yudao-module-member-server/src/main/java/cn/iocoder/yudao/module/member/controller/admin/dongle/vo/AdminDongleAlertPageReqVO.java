package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗告警分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminDongleAlertPageReqVO extends PageParam {

    private String alertType;
    private Integer status;
    private String lockNo;
    private String ownerMemberMobile;
    private Integer severity;
    private LocalDateTime beginTime;
    private LocalDateTime endTime;

}
