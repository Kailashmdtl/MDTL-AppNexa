package com.mdtl.appforge.commerce.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record SettingsResponse(Long applicationId, String currency, BigDecimal taxPercent, BigDecimal shippingFee,
                               BigDecimal freeShippingOver, Instant updatedAt) {
}
