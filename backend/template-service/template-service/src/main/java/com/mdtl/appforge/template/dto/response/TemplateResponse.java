package com.mdtl.appforge.template.dto.response;

import com.mdtl.appforge.template.constants.TemplateCategory;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

public record TemplateResponse(
        Long id,
        String tenantId,
        TemplateCategory category,
        String name,
        String description,
        String thumbnailUrl,
        JsonNode content,
        List<String> tags,
        List<String> placeholders,
        boolean builtIn,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
