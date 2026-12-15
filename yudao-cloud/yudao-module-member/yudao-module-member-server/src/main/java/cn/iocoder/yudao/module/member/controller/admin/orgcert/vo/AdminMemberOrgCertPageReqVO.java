package cn.iocoder.yudao.module.member.controller.admin.orgcert.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 企业认证申请分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminMemberOrgCertPageReqVO extends PageParam {

    @Schema(description = "状态：0 待审核 1 已通过 2 已驳回", example = "0")
    private Integer status;

    @Schema(description = "关键字：企业名称 / 信用代码 / 申请人昵称 / 手机号", example = "南京")
    private String keyword;

}
