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

/**
 * 加密狗绑定/解绑/换绑日志（026）
 */
@TableName(value = "maxlabel_dongle_bind_log", autoResultMap = true)
@KeySequence("maxlabel_dongle_bind_log_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaxLabelDongleBindLogDO extends BaseDO {

    private Long id;
    private Long dongleId;
    private String lockNo;
    /** 1 绑定 2 解绑 3 换绑 */
    private Integer action;
    private Long fromMemberId;
    private Long toMemberId;
    private Long operatorId;
    private String reason;

}
