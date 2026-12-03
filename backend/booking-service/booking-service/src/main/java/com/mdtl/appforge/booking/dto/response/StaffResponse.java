package com.mdtl.appforge.booking.dto.response;

import com.mdtl.appforge.booking.dto.request.TimeRangeDto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record StaffResponse(Long id, Long applicationId, String name, String email, String timezone,
                            Map<String, List<TimeRangeDto>> weeklyHours, Instant createdAt, Instant updatedAt) {
}
