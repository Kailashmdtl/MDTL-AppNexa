package com.mdtl.appforge.booking.dto.response;

import java.time.Instant;

/** A free slot; start/end serialise as UTC ISO-8601. remaining = free places (1 for appointments). */
public record SlotResponse(Instant start, Instant end, Long staffId, int remaining) {
}
