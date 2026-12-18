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
 * 加密狗授权流水（026，只增不删）
 */
@TableName(value = "maxlabel_dongle_license", autoResultMap = true)
@KeySequence("maxlabel_dongle_license_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaxLabelDongleLicenseDO extends BaseDO {

    private Long id;
    private Long dongleId;
    private String lockNo;
    private Long ownerMemberId;
    /** 1 首次授权 2 订单续费 3 管理端续费/调整 4 退款回滚 */
    private Integer action;
    private Integer periodMonths;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime prevStartTime;
    private LocalDateTime prevEndTime;
    private String edition;
    private Long sourceOrderId;
    private Long sourceOrderItemId;
    private String sourceOrderNo;
    private Boolean refunded;
    /** 0 待同步 1 已同步 2 失败 */
    private Integer syncStatus;
    private LocalDateTime syncTime;
    private String syncError;
    private Long operatorId;
    private String remark;

}
