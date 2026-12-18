package cn.iocoder.yudao.module.member.job.dongle;

import cn.iocoder.yudao.framework.tenant.core.job.TenantJob;
import cn.iocoder.yudao.module.member.service.dongle.MaxLabelDongleReportService;
import com.xxl.job.core.handler.annotation.XxlJob;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 加密狗定时扫描（026）：到期提醒/已过期、续费后刷新超时
 */
@Component
public class MaxLabelDongleJob {

    @Resource
    private MaxLabelDongleReportService reportService;

    @XxlJob("maxLabelDongleScanJob")
    @TenantJob
    public String scan() {
        reportService.scanExpiringAndOverdue();
        return "加密狗扫描完成";
    }

    @XxlJob("maxLabelDongleRetrySyncJob")
    @TenantJob
    public String retrySync() {
        reportService.retryFailedSync();
        return "加密狗同步重试完成";
    }

}
