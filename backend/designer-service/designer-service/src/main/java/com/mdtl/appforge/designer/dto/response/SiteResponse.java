package com.mdtl.appforge.designer.dto.response;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record SiteResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String siteName,
        JsonNode theme,
        JsonNode header,
        JsonNode footer,
        JsonNode menus,
        String faviconUrl,
        String logoUrl,
        JsonNode seoDefaults,
        String customDomain,
        Instant publishedAt,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
