package com.mdtl.appforge.designer.dto.response;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record DesignPageResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String name,
        String slug,
        String routePath,
        int sortOrder,
        boolean home,
        JsonNode layout,
        String styles,
        JsonNode settings,
        int currentVersion,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt,
        JsonNode seo,
        String pageType,
        String collectionKey,
        String urlPattern) {
}
