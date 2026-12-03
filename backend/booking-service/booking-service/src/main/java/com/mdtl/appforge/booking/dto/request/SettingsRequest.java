package com.mdtl.appforge.booking.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Replace the settings; a null field keeps its current value. */
public record SettingsRequest(
        @Size(max = 64) String timezone,
        @Min(0) @Max(525600) Integer minNoticeMinutes,
        @Min(0) @Max(730) Integer maxAdvanceDays,
        Boolean autoConfirm,
        @Min(0) @Max(8760) Integer cancellationHours,
        @Min(0) @Max(168) Integer reminderHoursBefore) {
}
