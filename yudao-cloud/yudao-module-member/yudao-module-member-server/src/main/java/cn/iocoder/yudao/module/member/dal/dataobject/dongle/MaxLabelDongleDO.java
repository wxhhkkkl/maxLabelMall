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
 * 加密狗锁档案（026）
 */
@TableName(value = "maxlabel_dongle", autoResultMap = true)
@KeySequence("maxlabel_dongle_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaxLabelDongleDO extends BaseDO {

    private Long id;
    /** Virbox 外壳号（规范化大写） */
    private String lockNo;
    /** 绑定会员 member_user.id；NULL=未绑定 */
    private Long ownerMemberId;
    /** 0 正常 1 停用 2 挂失 */
    private Integer status;
    /** 桌面端档位快照（加密狗=全部功能） */
    private String edition;
    /** 当前授权起点 */
    private LocalDateTime startTime;
    /** 当前商城期望到期时间（排他） */
    private LocalDateTime expireTime;
    /** Virbox 许可标识（licGuid 等） */
    private String virboxLicenseId;
    /** Virbox 模板/配置标识（留痕） */
    private String virboxTemplateId;
    /** 0 未同步 1 已同步 2 失败 */
    private Integer syncStatus;
    private LocalDateTime syncTime;
    private String syncError;
    /** 桌面端最近上报 */
    private LocalDateTime lastReportTime;
    private Boolean lastReportValid;
    private LocalDateTime lastReportExpireTime;
    private Long lastReportMemberId;
    private String lastReportAppVersion;
    /** 最近一次确认锁内已与商城一致的时间 */
    private LocalDateTime lastRefreshTime;
    private String remark;

}
