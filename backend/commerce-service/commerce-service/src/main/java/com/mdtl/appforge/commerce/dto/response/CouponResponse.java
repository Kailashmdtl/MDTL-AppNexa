package com.mdtl.appforge.commerce.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record CouponResponse(Long id, String code, String type, BigDecimal value, BigDecimal minOrder,
                             Instant startsAt, Instant endsAt, Integer usageLimit, int usedCount, boolean active,
                             Instant createdAt, Instant updatedAt) {
}
