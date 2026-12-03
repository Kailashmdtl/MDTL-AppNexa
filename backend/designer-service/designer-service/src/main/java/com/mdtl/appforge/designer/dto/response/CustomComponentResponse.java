package com.mdtl.appforge.designer.dto.response;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record CustomComponentResponse(
        Long id,
        String tenantId,
        String name,
        String type,
        JsonNode definition,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {
}
