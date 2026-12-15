package cn.iocoder.yudao.module.trade.service.price;

import java.math.BigDecimal;

/**
 * 企业版席位价格阶梯优惠（025 / Q177）
 *
 * <p>规则（N = 购买后的总席位数，单位原价 U 取 SKU 当前售价）：
 * <ul>
 *   <li>N &lt; 5：U × N</li>
 *   <li>5 ≤ N &lt; 10：68000 + (N − 5) × U</li>
 *   <li>N ≥ 10：128000 + (N − 10) × U</li>
 * </ul>
 *
 * <p>金额单位为分。5 席 ¥680、10 席 ¥1280 为固定套餐价；单位原价不写死，
 * 运营改 SKU 售价后公式自动跟随。这是唯一实现处：价格计算器与预览接口都调用它。
 */
public final class EnterpriseSeatPricing {

    public static final int SEAT_PACKAGE_5 = 5;
    public static final int SEAT_PACKAGE_10 = 10;
    /** 5 席套餐价：¥680 */
    public static final int PRICE_PACKAGE_5 = 68000;
    /** 10 席套餐价：¥1280 */
    public static final int PRICE_PACKAGE_10 = 128000;

    /** 指定席位数下的应付金额（分）；套餐价高于原价时不涨价（取原价） */
    public static int totalPrice(int seats, int unitPrice) {
        if (seats <= 0 || unitPrice <= 0) {
            return 0;
        }
        int originalPrice = unitPrice * seats;
        int tierPrice;
        if (seats < SEAT_PACKAGE_5) {
            tierPrice = originalPrice;
        } else if (seats < SEAT_PACKAGE_10) {
            tierPrice = PRICE_PACKAGE_5 + (seats - SEAT_PACKAGE_5) * unitPrice;
        } else {
            tierPrice = PRICE_PACKAGE_10 + (seats - SEAT_PACKAGE_10) * unitPrice;
        }
        return Math.min(originalPrice, tierPrice);
    }

    /** 席位优惠金额（分）= 原价合计 − 应付；不会为负 */
    public static int discountPrice(int seats, int unitPrice) {
        if (seats <= 0 || unitPrice <= 0) {
            return 0;
        }
        return Math.max(0, unitPrice * seats - totalPrice(seats, unitPrice));
    }

    /** 给页面展示的规则说明（价格来自服务端，前端不拼业务价格） */
    public static String ruleTip(int unitPrice) {
        if (unitPrice <= 0) {
            return "";
        }
        return String.format("5 席 ¥%s/年、10 席 ¥%s/年；其他席位数按 ¥%s/席/年",
                yuan(PRICE_PACKAGE_5), yuan(PRICE_PACKAGE_10), yuan(unitPrice));
    }

    private static String yuan(int fen) {
        return BigDecimal.valueOf(fen, 2).stripTrailingZeros().toPlainString();
    }

    private EnterpriseSeatPricing() {
    }

}
