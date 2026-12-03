package com.mdtl.appforge.reporting.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Service-to-service audit event. details is any JSON value. occurredAt defaults to now. */
public record AuditEventRequest(
        @Size(max = 64) String actor,
        @NotBlank @Size(max = 100) String action,
        @NotBlank @Size(max = 100) String entityType,
        @Size(max = 100) String entityId,
        Object details,
        @Size(max = 64) String source,
        Instant occurredAt) {
}
