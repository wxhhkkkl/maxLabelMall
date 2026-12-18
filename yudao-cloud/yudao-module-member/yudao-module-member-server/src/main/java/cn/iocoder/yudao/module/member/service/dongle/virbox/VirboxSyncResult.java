package cn.iocoder.yudao.module.member.service.dongle.virbox;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VirboxSyncResult {

    private boolean success;
    private boolean retryable;
    private String remoteRef;
    private String message;
    private LocalDateTime syncTime;

    public static VirboxSyncResult ok(String remoteRef) {
        return VirboxSyncResult.builder().success(true).remoteRef(remoteRef)
                .message("成功").syncTime(LocalDateTime.now()).build();
    }

    public static VirboxSyncResult fail(String message, boolean retryable) {
        return VirboxSyncResult.builder().success(false).retryable(retryable)
                .message(message).syncTime(LocalDateTime.now()).build();
    }

}
