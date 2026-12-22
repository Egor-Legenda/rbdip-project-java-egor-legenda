package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PricingCalculator {

    private static final int BULK_QUANTITY_THRESHOLD = 10;
    private static final BigDecimal BULK_FACTOR = new BigDecimal("0.95");
    private static final String VIP = "vip";
    private static final String WHOLESALE = "wholesale";
    private static final BigDecimal VIP_FACTOR = new BigDecimal("0.90");
    private static final BigDecimal WHOLESALE_FACTOR = new BigDecimal("0.85");
    private static final String FIXED_COUPON = "SAVE10";
    private static final String PERCENT_COUPON = "SAVE20PERCENT";
    private static final BigDecimal SAVE10_AMOUNT = BigDecimal.TEN;
    private static final BigDecimal SAVE20_PERCENT_FACTOR = new BigDecimal("0.80");
    private static final BigDecimal LARGE_ORDER_THRESHOLD = new BigDecimal("1000");
    private static final BigDecimal LARGE_ORDER_FACTOR = new BigDecimal("0.98");
    private static final int MONEY_SCALE = 2;

    public record LineItem(BigDecimal price, int quantity) {
    }

    public BigDecimal calculateOrderTotal(List<LineItem> items, String customerType, String couponCode) {
        BigDecimal subtotal = items.stream()
                .map(PricingCalculator::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discounted = subtotal.multiply(customerFactor(customerType));
        BigDecimal total = applyCoupon(discounted, couponCode).max(BigDecimal.ZERO);
        if (total.compareTo(LARGE_ORDER_THRESHOLD) > 0) {
            total = total.multiply(LARGE_ORDER_FACTOR);
        }
        return total.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal lineTotal(LineItem item) {
        BigDecimal price = item.price().multiply(BigDecimal.valueOf(item.quantity()));
        return item.quantity() > BULK_QUANTITY_THRESHOLD ? price.multiply(BULK_FACTOR) : price;
    }

    private static BigDecimal customerFactor(String customerType) {
        if (VIP.equals(customerType)) {
            return VIP_FACTOR;
        }
        return WHOLESALE.equals(customerType) ? WHOLESALE_FACTOR : BigDecimal.ONE;
    }

    private static BigDecimal applyCoupon(BigDecimal total, String couponCode) {
        if (FIXED_COUPON.equals(couponCode)) {
            return total.subtract(SAVE10_AMOUNT);
        }
        return PERCENT_COUPON.equals(couponCode) ? total.multiply(SAVE20_PERCENT_FACTOR) : total;
    }
}
