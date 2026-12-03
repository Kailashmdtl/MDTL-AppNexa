package com.mdtl.appforge.designer.dto.response;

import com.mdtl.appforge.designer.constants.FormDisplay;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record FormResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String name,
        FormDisplay display,
        JsonNode schema,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
