package com.mdtl.appforge.booking.dto.response;

import com.mdtl.appforge.booking.constants.LocationType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ServiceResponse(Long id, Long applicationId, String name, String slug, String description,
                              int durationMinutes, int bufferMinutes, BigDecimal price, String currency, int capacity,
                              List<Long> staffIds, boolean active, LocationType locationType, String location,
                              Instant createdAt, Instant updatedAt) {
}
