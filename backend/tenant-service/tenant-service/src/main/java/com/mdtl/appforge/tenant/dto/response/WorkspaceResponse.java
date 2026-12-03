package com.mdtl.appforge.tenant.dto.response;

import java.time.Instant;

public record WorkspaceResponse(
        Long id,
        String tenantId,
        String name,
        String slug,
        String description,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
