package com.mdtl.appforge.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record TimeOffRequest(@NotNull Instant from, @NotNull Instant to, @Size(max = 500) String reason) {
}
