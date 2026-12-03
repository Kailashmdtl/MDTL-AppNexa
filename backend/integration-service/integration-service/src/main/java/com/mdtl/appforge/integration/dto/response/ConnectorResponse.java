package com.mdtl.appforge.integration.dto.response;

import com.mdtl.appforge.integration.constants.AuthType;

import java.time.Instant;

/** The secret itself is never returned. */
public record ConnectorResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String name,
        String baseUrl,
        AuthType authType,
        String authHeader,
        String username,
        boolean hasSecret,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {
}
