package com.mdtl.appforge.reporting.dto.response;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String tenantId,
        String actor,
        String action,
        String entityType,
        String entityId,
        Object details,
        String source,
        Instant occurredAt,
        Instant createdAt) {
}
