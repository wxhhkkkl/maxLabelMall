package cn.iocoder.yudao.module.member.controller.app.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "用户 App - 我的加密狗 Response VO")
@Data
public class AppDongleRespVO {

    private Long id;
    private String lockNo;
    private Integer status;
    private String statusName;
    private LocalDateTime startTime;
    private LocalDateTime expireTime;
    private LocalDate expireDate;
    private Long remainingDays;
    private Boolean expiringSoon;
    private Boolean expired;
    private Boolean authorized;
    private Boolean refreshPending;
    private LocalDateTime lastRefreshTime;
    private Integer syncStatus;
    private Boolean renewable;
    private String notice;

}
