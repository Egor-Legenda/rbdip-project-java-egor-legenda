package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.PricingCalculator.LineItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @ParameterizedTest
    @CsvSource({
        "10, 10, 100.00",
        "10, 11, 104.50",
        "1000, 1, 1000.00",
        "1000.001, 1, 980.00",
        "1000.01, 1, 980.01",
        "0.005, 1, 0.01",
        "10, 0, 0.00",
        "10, -1, 0.00",
        "-10, 1, 0.00"
    })
    void appliesThresholdsAndRoundsToCents(BigDecimal price, int quantity, BigDecimal expected) {
        BigDecimal total = calculator.calculateOrderTotal(List.of(new LineItem(price, quantity)), "regular", null);

        assertThat(total).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "100, vip, , 90.00",
        "100, wholesale, , 85.00",
        "100, regular, SAVE10, 90.00",
        "100, regular, SAVE20PERCENT, 80.00",
        "100, vip, SAVE10, 80.00",
        "100, wholesale, SAVE20PERCENT, 68.00",
        "0.02, vip, SAVE20PERCENT, 0.01",
        "1250, regular, SAVE20PERCENT, 1000.00",
        "1500, wholesale, SAVE20PERCENT, 999.60",
        "100, unknown, INVALID, 100.00",
        "100, , , 100.00",
        "9.99, regular, SAVE10, 0.00",
        "1010, regular, SAVE10, 1000.00",
        "1011, regular, SAVE10, 980.98"
    })
    void appliesCustomerDiscountBeforeCouponAndThenLargeOrderDiscount(
            BigDecimal price, String customerType, String coupon, BigDecimal expected) {
        BigDecimal total = calculator.calculateOrderTotal(List.of(new LineItem(price, 1)), customerType, coupon);

        assertThat(total).isEqualTo(expected);
    }

    @Test
    void bulkDiscountAppliesOnlyToEligibleLines() {
        List<LineItem> items = List.of(new LineItem(BigDecimal.TEN, 11), new LineItem(BigDecimal.TEN, 2));

        assertThat(calculator.calculateOrderTotal(items, "regular", null)).isEqualTo(new BigDecimal("124.50"));
    }

    @Test
    void appliesFixedCouponOnceAfterBulkAndVipDiscountsBeforeLargeOrderDiscount() {
        List<LineItem> items = List.of(
                new LineItem(new BigDecimal("100.00"), 11),
                new LineItem(new BigDecimal("50.00"), 2));

        // 1045 + 100 = 1145, после VIP и купона остаётся 1020.50, затем скидка 2%.
        BigDecimal total = calculator.calculateOrderTotal(items, "vip", "SAVE10");

        assertThat(total).isEqualTo(new BigDecimal("1000.09"));
    }

    @Test
    void roundsOnlyAfterAddingAllLines() {
        LineItem item = new LineItem(new BigDecimal("0.005"), 1);

        assertThat(calculator.calculateOrderTotal(List.of(item, item), "regular", null))
                .isEqualTo(new BigDecimal("0.01"));
    }

    @Test
    void emptyOrderWithCouponCannotHaveNegativeTotal() {
        assertThat(calculator.calculateOrderTotal(List.of(), "regular", "SAVE10"))
                .isEqualTo(new BigDecimal("0.00"));
    }
}
