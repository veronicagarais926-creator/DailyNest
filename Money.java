package dailynest;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Monetary arithmetic helpers. Use decimal arithmetic internally and round to cents. */
public final class Money {
    private Money() {}

    public static BigDecimal decimal(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Amount must be a finite number.");
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal multiply(double unitPrice, int quantity) {
        if (!Double.isFinite(unitPrice) || quantity < 0)
            throw new IllegalArgumentException("Invalid price or quantity.");
        return BigDecimal.valueOf(unitPrice).multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal percent(BigDecimal amount, double percentage) {
        if (!Double.isFinite(percentage) || percentage < 0 || percentage > 100)
            throw new IllegalArgumentException("Percentage must be between 0 and 100.");
        return amount.multiply(BigDecimal.valueOf(percentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public static double round(double value) {
        return decimal(value).doubleValue();
    }
}
