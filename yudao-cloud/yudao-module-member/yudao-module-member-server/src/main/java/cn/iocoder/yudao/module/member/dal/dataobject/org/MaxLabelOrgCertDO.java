package cn.iocoder.yudao.module.member.dal.dataobject.org;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * MaxLabel 企业认证申请 DO
 *
 * <p>一次提交一行；审核只改本行，不覆盖历史。
 */
@TableName("maxlabel_org_certification")
@KeySequence("maxlabel_org_certification_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaxLabelOrgCertDO extends BaseDO {

    @TableId
    private Long id;
    /** 申请人，关联 member_user.id */
    private Long memberId;
    /** 企业名称 */
    private String enterpriseName;
    /** 统一社会信用代码（18 位，保存大写） */
    private String creditCode;
    /** 联系人姓名 */
    private String contactName;
    /** 联系人手机号 */
    private String contactMobile;
    /** 状态：0 待审核 1 已通过 2 已驳回，见 MaxLabelOrgCertStatusEnum */
    private Integer status;
    /** 通过后创建的企业编号，关联 maxlabel_org.id */
    private Long orgId;
    /** 审核人，关联 system_users.id */
    private Long reviewerId;
    /** 审核时间 */
    private LocalDateTime reviewTime;
    /** 驳回原因 */
    private String rejectReason;

}
