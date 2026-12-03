package com.mdtl.appforge.booking.dto.response;

public record SettingsResponse(Long applicationId, String timezone, int minNoticeMinutes, int maxAdvanceDays,
                               boolean autoConfirm, int cancellationHours, int reminderHoursBefore) {
}
