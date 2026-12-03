package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record SettingsRequest(
        @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "ISO 4217 code, e.g. INR") String currency,
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal taxPercent,
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal shippingFee,
        @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal freeShippingOver) {
}
