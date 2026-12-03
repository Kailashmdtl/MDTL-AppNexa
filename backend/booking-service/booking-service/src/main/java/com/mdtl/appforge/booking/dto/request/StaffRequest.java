package com.mdtl.appforge.booking.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/**
 * Create / replace a staff member. timezone = IANA id (default: the app settings timezone).
 * weeklyHours keys MON..SUN, e.g. {"MON":[{"from":"09:00","to":"17:00"}]}.
 */
public record StaffRequest(
        @NotBlank @Size(max = 150) String name,
        @Email @Size(max = 254) String email,
        @Size(max = 64) String timezone,
        Map<String, List<@Valid TimeRangeDto>> weeklyHours) {
}
