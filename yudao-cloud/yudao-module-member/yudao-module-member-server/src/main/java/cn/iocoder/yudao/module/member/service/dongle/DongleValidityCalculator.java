package cn.iocoder.yudao.module.member.service.dongle;

import cn.hutool.core.util.StrUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 加密狗有效期与锁号纯函数（026）
 *
 * 时间口径与会员订阅一致：`expireTime` 为排他时间（最后有效日次日 00:00），
 * 前端展示的到期日为 {@link #displayEndDate(LocalDateTime)}。
 */
public final class DongleValidityCalculator {

    private static final Pattern LOCK_NO_PATTERN = Pattern.compile("^[A-Z0-9]{1,64}$");

    private DongleValidityCalculator() {
    }

    public record ValidityRange(LocalDateTime startTime, LocalDateTime endTime) {
    }

    /** 规范化锁号：去所有空白、转大写；不合法返回 null */
    public static String normalizeLockNo(String raw) {
        if (raw == null) {
            return null;
        }
        String normalized = raw.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (StrUtil.isEmpty(normalized) || !LOCK_NO_PATTERN.matcher(normalized).matches()) {
            return null;
        }
        return normalized;
    }

    public static boolean isExpired(LocalDateTime expireTime, LocalDateTime now) {
        return expireTime == null || !expireTime.isAfter(now);
    }

    public static LocalDate displayEndDate(LocalDateTime expireTime) {
        if (expireTime == null) {
            return null;
        }
        return expireTime.toLocalDate().minusDays(1);
    }

    /** 剩余自然日：未过期 >= 0；已过期 < 0；未授权 null */
    public static Long remainingDays(LocalDateTime expireTime, LocalDateTime now) {
        if (expireTime == null) {
            return null;
        }
        LocalDate lastValid = displayEndDate(expireTime);
        return ChronoUnit.DAYS.between(now.toLocalDate(), lastValid);
    }

    /** 首期授权：从今天起算 N 个自然月 */
    public static ValidityRange initial(LocalDateTime now, int periodMonths) {
        LocalDate startDate = now.toLocalDate();
        LocalDate endDate = startDate.plusMonths(periodMonths);
        return new ValidityRange(startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay());
    }

    /**
     * 续费顺延：未过期从原到期日（最后有效日）接续 N 个自然月；已过期/未授权从今天起算。
     * 返回的 startTime 为完整有效期起点（未过期时沿用原起点）。
     */
    public static ValidityRange extend(LocalDateTime currentStart, LocalDateTime currentEnd,
                                       LocalDateTime now, int periodMonths) {
        LocalDate today = now.toLocalDate();
        boolean active = currentEnd != null && currentEnd.isAfter(now);
        LocalDate startDate = today;
        if (active) {
            LocalDate lastValid = currentEnd.toLocalDate().minusDays(1);
            if (lastValid.isAfter(today)) {
                startDate = lastValid;
            }
        }
        LocalDate endDate = startDate.plusMonths(periodMonths);
        LocalDateTime fullStart = active && currentStart != null ? currentStart : today.atStartOfDay();
        return new ValidityRange(fullStart, endDate.plusDays(1).atStartOfDay());
    }

    /** 管理端直接设置起止时间（必须是排他结束时间） */
    public static boolean isValidRange(LocalDateTime startTime, LocalDateTime endTime) {
        return startTime != null && endTime != null && endTime.isAfter(startTime);
    }

}
