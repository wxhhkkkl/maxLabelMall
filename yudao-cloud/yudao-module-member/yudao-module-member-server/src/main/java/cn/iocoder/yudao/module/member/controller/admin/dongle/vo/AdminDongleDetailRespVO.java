package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Schema(description = "管理后台 - 加密狗详情 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminDongleDetailRespVO extends AdminDongleRespVO {

    private String virboxTemplateId;
    private Long lastReportMemberId;
    private List<AdminDongleLicenseRespVO> licenses;
    private List<AdminDongleBindLogRespVO> bindLogs;
    private List<AdminDongleAlertRespVO> alerts;

}
