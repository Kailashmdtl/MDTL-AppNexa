package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.constants.CommerceEnums.CouponType;
import com.mdtl.appforge.commerce.entity.CouponEntity;

import java.math.BigDecimal;
import java.time.Instant;

/** Coupon validity: active, inside [startsAt, endsAt), usage limit not reached, subtotal >= minOrder. */
public final class CouponRules {

    private CouponRules() {
    }

    /** Null when the coupon can be used for this subtotal now, otherwise a message for the shopper. */
    public static String rejectReason(CouponEntity coupon, BigDecimal subtotal, Instant now) {
        if (coupon == null) {
            return "Coupon not found";
        }
        if (!coupon.isActive()) {
            return "Coupon is not active";
        }
        if (coupon.getStartsAt() != null && now.isBefore(coupon.getStartsAt())) {
            return "Coupon is not valid yet";
        }
        if (coupon.getEndsAt() != null && !now.isBefore(coupon.getEndsAt())) {
            return "Coupon has expired";
        }
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return "Coupon usage limit reached";
        }
        if (coupon.getMinOrder() != null && subtotal.compareTo(coupon.getMinOrder()) < 0) {
            return "Order subtotal must be at least " + coupon.getMinOrder().toPlainString();
        }
        return null;
    }

    public static PricingCalculator.Discount toDiscount(CouponEntity coupon) {
        return new PricingCalculator.Discount(CouponType.valueOf(coupon.getType()), coupon.getValue());
    }
}
