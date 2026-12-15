package cn.iocoder.yudao.module.trade.service.price;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 企业版席位价格公式（025 / Q177）—— 纯函数，不需要 Spring。
 */
public class EnterpriseSeatPricingTest {

    private static final int UNIT = 16000; // ¥160

    @Test
    void priceTable_1to12() {
        int[][] expected = {
                // seats, payPrice(fen), discount(fen)
                {1, 16000, 0},
                {2, 32000, 0},
                {3, 48000, 0},
                {4, 64000, 0},
                {5, 68000, 12000},
                {6, 84000, 12000},
                {7, 100000, 12000},
                {8, 116000, 12000},
                {9, 132000, 12000},
                {10, 128000, 32000},
                {11, 144000, 32000},
                {12, 160000, 32000},
        };
        for (int[] row : expected) {
            int seats = row[0];
            assertEquals(row[1], EnterpriseSeatPricing.totalPrice(seats, UNIT), "total " + seats);
            assertEquals(row[2], EnterpriseSeatPricing.discountPrice(seats, UNIT), "discount " + seats);
        }
    }

    @Test
    void over10_addsUnitPricePerSeat() {
        assertEquals(128000 + 5 * UNIT, EnterpriseSeatPricing.totalPrice(15, UNIT));
        assertEquals(128000 + 10 * UNIT, EnterpriseSeatPricing.totalPrice(20, UNIT));
    }

    @Test
    void unitPriceFromSku_isUsedInFormula() {
        // 若运营把 SKU 原价改成 ¥170：5 席套餐仍 680，优惠 = 850-680 = 170
        assertEquals(68000, EnterpriseSeatPricing.totalPrice(5, 17000));
        assertEquals(85000 - 68000, EnterpriseSeatPricing.discountPrice(5, 17000));
    }

    @Test
    void invalidOrLowerUnitPrice_neverProducesNegativeDiscount() {
        assertEquals(0, EnterpriseSeatPricing.totalPrice(0, UNIT));
        assertEquals(0, EnterpriseSeatPricing.discountPrice(0, UNIT));
        assertEquals(0, EnterpriseSeatPricing.discountPrice(5, 10000));
        assertEquals(50000, EnterpriseSeatPricing.totalPrice(5, 10000));
    }

    @Test
    void ruleTip_containsTierPricesAndUnitPrice() {
        String tip = EnterpriseSeatPricing.ruleTip(UNIT);
        assertEquals("5 席 ¥680/年、10 席 ¥1280/年；其他席位数按 ¥160/席/年", tip);
    }

}
