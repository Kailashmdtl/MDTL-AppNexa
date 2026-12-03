package com.mdtl.appforge.integration.dto.response;

import java.time.Instant;

public record IncomingEventResponse(
        Long id,
        Long hookId,
        Long applicationId,
        String contentType,
        String payload,
        String sourceIp,
        Instant receivedAt) {
}
