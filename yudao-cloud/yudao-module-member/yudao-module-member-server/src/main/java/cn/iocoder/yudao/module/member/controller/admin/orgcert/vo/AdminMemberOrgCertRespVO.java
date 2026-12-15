package cn.iocoder.yudao.module.member.controller.admin.orgcert.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 企业认证申请 Response VO")
@Data
public class AdminMemberOrgCertRespVO {

    @Schema(description = "申请编号", example = "21")
    private Long id;

    @Schema(description = "申请人会员编号", example = "1001")
    private Long memberId;

    @Schema(description = "申请人昵称", example = "张三")
    private String memberNickname;

    @Schema(description = "申请人手机号（脱敏）", example = "138****8000")
    private String memberMobile;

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

    @Schema(description = "审核人编号", example = "1")
    private Long reviewerId;

    @Schema(description = "审核人昵称", example = "运营小王")
    private String reviewerNickname;

    @Schema(description = "审核时间")
    private LocalDateTime reviewTime;

    @Schema(description = "驳回原因")
    private String rejectReason;

    @Schema(description = "提交时间")
    private LocalDateTime createTime;

}
