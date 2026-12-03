package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.entity.CouponEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CouponRulesTest {

    private final Instant now = Instant.parse("2026-12-02T10:00:00Z");

    private CouponEntity coupon() {
        CouponEntity c = new CouponEntity();
        c.setCode("SAVE10");
        c.setType("PERCENT");
        c.setValue(new BigDecimal("10.00"));
        c.setActive(true);
        return c;
    }

    @Test
    void validCouponPasses() {
        CouponEntity c = coupon();
        c.setStartsAt(now.minus(Duration.ofDays(1)));
        c.setEndsAt(now.plus(Duration.ofDays(1)));
        c.setUsageLimit(5);
        c.setUsedCount(4);
        c.setMinOrder(new BigDecimal("100.00"));
        assertThat(CouponRules.rejectReason(c, new BigDecimal("100.00"), now)).isNull();
    }

    @Test
    void missingOrInactiveIsRejected() {
        assertThat(CouponRules.rejectReason(null, BigDecimal.TEN, now)).isEqualTo("Coupon not found");
        CouponEntity c = coupon();
        c.setActive(false);
        assertThat(CouponRules.rejectReason(c, BigDecimal.TEN, now)).contains("not active");
    }

    @Test
    void dateWindowIsEnforced() {
        CouponEntity future = coupon();
        future.setStartsAt(now.plusSeconds(1));
        assertThat(CouponRules.rejectReason(future, BigDecimal.TEN, now)).contains("not valid yet");

        CouponEntity expired = coupon();
        expired.setEndsAt(now);
        assertThat(CouponRules.rejectReason(expired, BigDecimal.TEN, now)).contains("expired");
    }

    @Test
    void usageLimitIsEnforced() {
        CouponEntity c = coupon();
        c.setUsageLimit(3);
        c.setUsedCount(3);
        assertThat(CouponRules.rejectReason(c, BigDecimal.TEN, now)).contains("usage limit");
    }

    @Test
    void minimumOrderIsEnforced() {
        CouponEntity c = coupon();
        c.setMinOrder(new BigDecimal("50.00"));
        assertThat(CouponRules.rejectReason(c, new BigDecimal("49.99"), now)).contains("at least 50.00");
        assertThat(CouponRules.rejectReason(c, new BigDecimal("50.00"), now)).isNull();
    }
}
