package com.mdtl.appforge.integration.dto.response;

import java.time.Instant;

/** token and url are only returned once, by the create call. */
public record IncomingHookResponse(
        Long id,
        Long applicationId,
        String name,
        boolean enabled,
        String token,
        String url,
        String createdBy,
        Instant createdAt) {
}
