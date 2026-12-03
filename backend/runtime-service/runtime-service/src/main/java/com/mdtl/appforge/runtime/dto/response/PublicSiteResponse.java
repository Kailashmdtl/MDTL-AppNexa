package com.mdtl.appforge.runtime.dto.response;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

/**
 * What the public site renderer loads: the active deployment snapshot
 * ({deploymentVersion, capturedAt, application, pages, site, collections}) plus site settings at top level.
 */
public record PublicSiteResponse(
        Long applicationId,
        String slug,
        Long deploymentId,
        int version,
        Instant deployedAt,
        JsonNode site,
        JsonNode snapshot) {
}
