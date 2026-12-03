package com.mdtl.appforge.booking.dto.response;

import java.time.Instant;

public record TimeOffResponse(Long id, Long staffId, Instant from, Instant to, String reason) {
}
