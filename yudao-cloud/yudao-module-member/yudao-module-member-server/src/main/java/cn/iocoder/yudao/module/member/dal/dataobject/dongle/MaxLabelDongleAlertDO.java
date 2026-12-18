package cn.iocoder.yudao.module.member.dal.dataobject.dongle;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 加密狗异常告警（026）
 */
@TableName(value = "maxlabel_dongle_alert", autoResultMap = true)
@KeySequence("maxlabel_dongle_alert_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaxLabelDongleAlertDO extends BaseDO {

    private Long id;
    private Long dongleId;
    private String lockNo;
    private Long ownerMemberId;
    private String alertType;
    private Integer severity;
    private String detail;
    private Integer occurCount;
    private LocalDateTime firstTime;
    private LocalDateTime lastTime;
    /** 0 待处理 1 已处理 2 已忽略 */
    private Integer status;
    private Long resolvedBy;
    private LocalDateTime resolvedTime;
    private String resolveRemark;
    private Boolean autoResolved;

}
