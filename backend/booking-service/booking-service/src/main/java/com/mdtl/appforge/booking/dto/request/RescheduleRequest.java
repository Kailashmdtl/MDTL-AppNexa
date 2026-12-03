package com.mdtl.appforge.booking.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** New start (UTC ISO-8601); the booking keeps its staff member and service. */
public record RescheduleRequest(@NotNull Instant start) {
}
