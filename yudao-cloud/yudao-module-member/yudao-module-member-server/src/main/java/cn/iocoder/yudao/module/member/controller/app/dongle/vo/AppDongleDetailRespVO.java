package cn.iocoder.yudao.module.member.controller.app.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "用户 App - 我的加密狗详情 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class AppDongleDetailRespVO extends AppDongleRespVO {

    private String refreshGuidance;
    private List<AppDongleLicenseRespVO> recentLicenses;

    @Data
    public static class AppDongleLicenseRespVO {
        private Integer action;
        private String actionName;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private LocalDateTime createTime;
        private String remark;
    }

}
