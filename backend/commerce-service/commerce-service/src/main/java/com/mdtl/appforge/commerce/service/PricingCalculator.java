package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.constants.CommerceEnums.CouponType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Server-side money math (BigDecimal, HALF_UP, 2 decimals). Order of operations:
 * <ol>
 * <li>subtotal = sum(unitPrice x quantity)</li>
 * <li>discount = PERCENT: subtotal x value / 100, FIXED: value; never more than the subtotal</li>
 * <li>tax = (subtotal - discount) x taxPercent / 100</li>
 * <li>shipping = 0 for an empty cart or when (subtotal - discount) >= freeShippingOver, else shippingFee</li>
 * <li>total = subtotal - discount + tax + shipping</li>
 * </ol>
 */
public final class PricingCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** Store rules: tax percent, flat shipping fee, free shipping threshold (null = never free). */
    public record Rules(BigDecimal taxPercent, BigDecimal shippingFee, BigDecimal freeShippingOver) {
    }

    /** A discount that already passed the coupon rules; null means no discount. */
    public record Discount(CouponType type, BigDecimal value) {
    }

    public record Line(BigDecimal unitPrice, int quantity) {
    }

    public record Totals(BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal shipping,
                         BigDecimal total) {
    }

    private PricingCalculator() {
    }

    public static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal lineTotal(BigDecimal unitPrice, int quantity) {
        return money(money(unitPrice).multiply(BigDecimal.valueOf(quantity)));
    }

    public static BigDecimal subtotal(List<Line> lines) {
        return money(lines.stream().map(l -> lineTotal(l.unitPrice(), l.quantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public static BigDecimal discount(BigDecimal subtotal, Discount discount) {
        if (discount == null || discount.value() == null || subtotal.signum() <= 0) {
            return money(BigDecimal.ZERO);
        }
        BigDecimal amount = discount.type() == CouponType.PERCENT
                ? subtotal.multiply(discount.value()).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                : money(discount.value());
        return money(amount.min(subtotal).max(BigDecimal.ZERO));
    }

    public static Totals calculate(List<Line> lines, Discount discount, Rules rules) {
        BigDecimal subtotal = subtotal(lines);
        BigDecimal off = discount(subtotal, discount);
        BigDecimal taxable = subtotal.subtract(off);
        BigDecimal taxPercent = rules.taxPercent() == null ? BigDecimal.ZERO : rules.taxPercent();
        BigDecimal tax = taxable.multiply(taxPercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal shipping;
        if (lines.isEmpty()) {
            shipping = BigDecimal.ZERO;
        } else if (rules.freeShippingOver() != null && taxable.compareTo(rules.freeShippingOver()) >= 0) {
            shipping = BigDecimal.ZERO;
        } else {
            shipping = rules.shippingFee() == null ? BigDecimal.ZERO : rules.shippingFee();
        }
        shipping = money(shipping);
        return new Totals(subtotal, off, money(tax), shipping, money(taxable.add(tax).add(shipping)));
    }
}
