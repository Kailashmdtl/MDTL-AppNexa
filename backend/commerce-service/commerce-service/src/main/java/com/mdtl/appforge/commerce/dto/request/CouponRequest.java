package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Create or replace a coupon. The code is stored upper case. PERCENT value must be 0-100.
 * usedCount is server-managed and cannot be set.
 */
public record CouponRequest(
        @NotBlank @Size(max = 50) @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "letters, digits, _ and -")
        String code,
        @NotNull @Pattern(regexp = "^(PERCENT|FIXED)$", message = "PERCENT or FIXED") String type,
        @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 17, fraction = 2) BigDecimal value,
        @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal minOrder,
        Instant startsAt,
        Instant endsAt,
        @Min(1) Integer usageLimit,
        Boolean active) {
}
