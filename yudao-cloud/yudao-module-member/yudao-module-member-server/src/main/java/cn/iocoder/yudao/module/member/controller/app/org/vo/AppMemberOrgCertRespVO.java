package cn.iocoder.yudao.module.member.controller.app.org.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "用户 App - 企业认证 Response VO")
@Data
public class AppMemberOrgCertRespVO {

    @Schema(description = "申请编号", example = "21")
    private Long id;

    @Schema(description = "企业名称", example = "南京路桥机械有限公司")
    private String enterpriseName;

    @Schema(description = "统一社会信用代码", example = "91320104660690975E")
    private String creditCode;

    @Schema(description = "联系人姓名", example = "张三")
    private String contactName;

    @Schema(description = "联系人手机号", example = "13800138000")
    private String contactMobile;

    @Schema(description = "状态：0 待审核 1 已通过 2 已驳回", example = "0")
    private Integer status;

    @Schema(description = "通过后创建的企业编号", example = "88")
    private Long orgId;

    @Schema(description = "审核时间")
    private LocalDateTime reviewTime;

    @Schema(description = "驳回原因")
    private String rejectReason;

    @Schema(description = "提交时间")
    private LocalDateTime createTime;

}
