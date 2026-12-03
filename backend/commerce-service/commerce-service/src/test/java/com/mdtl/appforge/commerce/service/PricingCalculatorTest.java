package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.constants.CommerceEnums.CouponType;
import com.mdtl.appforge.commerce.service.PricingCalculator.Discount;
import com.mdtl.appforge.commerce.service.PricingCalculator.Line;
import com.mdtl.appforge.commerce.service.PricingCalculator.Rules;
import com.mdtl.appforge.commerce.service.PricingCalculator.Totals;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PricingCalculatorTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static final Rules NO_TAX_NO_SHIP = new Rules(d("0"), d("0"), null);

    @Test
    void subtotalSumsLinesWithTwoDecimals() {
        Totals t = PricingCalculator.calculate(List.of(new Line(d("19.99"), 3), new Line(d("0.10"), 1)), null,
                NO_TAX_NO_SHIP);
        assertThat(t.subtotal()).isEqualTo(d("60.07"));
        assertThat(t.discount()).isEqualTo(d("0.00"));
        assertThat(t.total()).isEqualTo(d("60.07"));
    }

    @Test
    void percentDiscountRoundsHalfUp() {
        // 33.33 * 15% = 4.9995 -> 5.00
        Totals t = PricingCalculator.calculate(List.of(new Line(d("33.33"), 1)),
                new Discount(CouponType.PERCENT, d("15")), NO_TAX_NO_SHIP);
        assertThat(t.discount()).isEqualTo(d("5.00"));
        assertThat(t.total()).isEqualTo(d("28.33"));
    }

    @Test
    void fixedDiscountNeverExceedsSubtotal() {
        Totals t = PricingCalculator.calculate(List.of(new Line(d("40.00"), 1)),
                new Discount(CouponType.FIXED, d("100")), new Rules(d("18"), d("50"), null));
        assertThat(t.discount()).isEqualTo(d("40.00"));
        assertThat(t.tax()).isEqualTo(d("0.00"));
        assertThat(t.shipping()).isEqualTo(d("50.00"));
        assertThat(t.total()).isEqualTo(d("50.00"));
    }

    @Test
    void taxIsOnDiscountedAmountAndRoundsHalfUp() {
        // (100.05 - 10.00) * 18% = 16.209 -> 16.21
        Totals t = PricingCalculator.calculate(List.of(new Line(d("100.05"), 1)),
                new Discount(CouponType.FIXED, d("10")), new Rules(d("18"), d("0"), null));
        assertThat(t.tax()).isEqualTo(d("16.21"));
        assertThat(t.total()).isEqualTo(d("106.26"));
    }

    @Test
    void shippingIsFreeAtThresholdAfterDiscount() {
        Rules rules = new Rules(d("0"), d("49"), d("500"));
        assertThat(PricingCalculator.calculate(List.of(new Line(d("500"), 1)), null, rules).shipping())
                .isEqualTo(d("0.00"));
        assertThat(PricingCalculator.calculate(List.of(new Line(d("499.99"), 1)), null, rules).shipping())
                .isEqualTo(d("49.00"));
        // 520 - 10% = 468 is below 500 -> shipping charged
        Totals t = PricingCalculator.calculate(List.of(new Line(d("520"), 1)),
                new Discount(CouponType.PERCENT, d("10")), rules);
        assertThat(t.shipping()).isEqualTo(d("49.00"));
        assertThat(t.total()).isEqualTo(d("517.00"));
    }

    @Test
    void emptyCartCostsNothing() {
        Totals t = PricingCalculator.calculate(List.of(), new Discount(CouponType.FIXED, d("5")),
                new Rules(d("18"), d("49"), null));
        assertThat(t.total()).isEqualTo(d("0.00"));
        assertThat(t.shipping()).isEqualTo(d("0.00"));
    }

    @Test
    void lineTotalMultipliesRoundedUnitPrice() {
        assertThat(PricingCalculator.lineTotal(d("1.005"), 3)).isEqualTo(d("3.03"));
        assertThat(PricingCalculator.money(null)).isEqualTo(d("0.00"));
    }
}
