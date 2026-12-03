package com.mdtl.appforge.integration.dto.response;

import java.time.Instant;

public record EmailTemplateResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String name,
        String subject,
        String body,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
