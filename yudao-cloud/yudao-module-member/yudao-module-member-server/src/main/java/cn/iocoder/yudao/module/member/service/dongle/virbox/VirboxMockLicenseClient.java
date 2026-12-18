package cn.iocoder.yudao.module.member.service.dongle.virbox;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Virbox Mock 客户端（yudao.maxlabel.virbox.enabled=false 时生效）
 */
@Component
@ConditionalOnProperty(prefix = "yudao.maxlabel.virbox", name = "enabled", havingValue = "false")
public class VirboxMockLicenseClient implements VirboxLicenseClient {

    private final AtomicInteger publishCount = new AtomicInteger();

    @Override
    public VirboxSyncResult publish(String shellNumber, LocalDateTime startTime, LocalDateTime endTime, String remark) {
        int count = publishCount.incrementAndGet();
        return VirboxSyncResult.ok("mock:" + shellNumber + ":" + count);
    }

    @Override
    public VirboxSyncResult revoke(String shellNumber, String reason) {
        return VirboxSyncResult.ok("mock-revoke:" + shellNumber);
    }

    @Override
    public VirboxSyncResult restore(String shellNumber, LocalDateTime startTime, LocalDateTime endTime, String remark) {
        return publish(shellNumber, startTime, endTime, remark);
    }

    @Override
    public void ensureAutoUpgrade(String shellNumber) {
        // mock: no-op
    }

    @Override
    public VirboxLicenseInfo queryLicense(String shellNumber) {
        return null;
    }

    public int getPublishCount() {
        return publishCount.get();
    }

}
