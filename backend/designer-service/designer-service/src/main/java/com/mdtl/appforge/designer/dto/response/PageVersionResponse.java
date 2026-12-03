package com.mdtl.appforge.designer.dto.response;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

/** In version lists layout, styles and settings are null; GET of one version fills them. */
public record PageVersionResponse(
        Long id,
        Long pageId,
        int versionNumber,
        String comment,
        String createdBy,
        Instant createdAt,
        JsonNode layout,
        String styles,
        JsonNode settings) {
}
