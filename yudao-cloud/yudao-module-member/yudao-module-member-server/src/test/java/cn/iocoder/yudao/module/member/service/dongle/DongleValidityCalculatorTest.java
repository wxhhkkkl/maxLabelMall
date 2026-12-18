package cn.iocoder.yudao.module.member.service.dongle;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class DongleValidityCalculatorTest {

    @Test
    void normalizeLockNo_trimsWhitespaceAndUppercases() {
        assertEquals("A7F900000001", DongleValidityCalculator.normalizeLockNo(" a7f9 0000 0001 "));
        assertNull(DongleValidityCalculator.normalizeLockNo("A7F9-0000"));
        assertNull(DongleValidityCalculator.normalizeLockNo("   "));
        assertNull(DongleValidityCalculator.normalizeLockNo(null));
    }

    @Test
    void initial_startsTodayAndEndsNextDayMidnightAfterMonths() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 10, 30);
        DongleValidityCalculator.ValidityRange range = DongleValidityCalculator.initial(now, 12);
        assertEquals(LocalDateTime.of(2026, 12, 17, 0, 0), range.startTime());
        assertEquals(LocalDateTime.of(2027, 12, 18, 0, 0), range.endTime());
        assertEquals(LocalDate.of(2027, 12, 17), DongleValidityCalculator.displayEndDate(range.endTime()));
        assertEquals(365L, DongleValidityCalculator.remainingDays(range.endTime(), now));
    }

    @Test
    void extend_activeContinuesFromOriginalEndDate() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 17, 0, 0);
        LocalDateTime end = LocalDateTime.of(2027, 12, 18, 0, 0);
        LocalDateTime now = LocalDateTime.of(2027, 12, 1, 9, 0);
        DongleValidityCalculator.ValidityRange range = DongleValidityCalculator.extend(start, end, now, 12);
        assertEquals(start, range.startTime());
        assertEquals(LocalDateTime.of(2028, 12, 18, 0, 0), range.endTime());
    }

    @Test
    void extend_expiredRestartsFromToday() {
        LocalDateTime start = LocalDateTime.of(2025, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 2, 0, 0);
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 10, 0);
        DongleValidityCalculator.ValidityRange range = DongleValidityCalculator.extend(start, end, now, 1);
        assertEquals(LocalDateTime.of(2026, 12, 17, 0, 0), range.startTime());
        assertEquals(LocalDateTime.of(2027, 1, 18, 0, 0), range.endTime());
    }

    @Test
    void validRangeRequiresEndAfterStart() {
        assertFalse(DongleValidityCalculator.isValidRange(
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0)));
        assertFalse(DongleValidityCalculator.isValidRange(
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0)));
        assertTrue(DongleValidityCalculator.isValidRange(
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0)));
    }

}
