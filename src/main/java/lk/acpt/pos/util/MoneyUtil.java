package lk.acpt.pos.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyUtil {

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    public static final BigDecimal HUNDRED = new BigDecimal("100");
    public static final int MONEY_SCALE = 2;
    public static final int STOCK_SCALE = 3;

    private MoneyUtil() {
    }

    public static BigDecimal scale(BigDecimal value) {
        if (value == null) {
            return ZERO;
        }
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal scaleStock(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(STOCK_SCALE, RoundingMode.HALF_UP);
        }
        return value.setScale(STOCK_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal percentage(BigDecimal amount, BigDecimal percent) {
        if (amount == null || percent == null) {
            return ZERO;
        }
        return amount.multiply(percent)
                .divide(HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal safeDividePercent(BigDecimal numerator, BigDecimal denominator) {
        if (numerator == null || denominator == null || denominator.compareTo(BigDecimal.ZERO) == 0) {
            return ZERO;
        }
        return numerator.multiply(HUNDRED)
                .divide(denominator, MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal safeDivide(BigDecimal numerator, long denominator) {
        if (numerator == null || denominator == 0) {
            return ZERO;
        }
        return numerator.divide(BigDecimal.valueOf(denominator), MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
