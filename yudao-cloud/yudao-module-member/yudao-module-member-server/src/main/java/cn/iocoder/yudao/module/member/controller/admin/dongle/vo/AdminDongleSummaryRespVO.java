package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 加密狗汇总 Response VO")
@Data
public class AdminDongleSummaryRespVO {

    private Long total;
    private Long normal;
    private Long disabled;
    private Long lost;
    private Long unbound;
    private Long unauthorized;
    private Long expiringSoon;
    private Long expired;
    private Long syncFailed;
    private Long pendingAlerts;

}
