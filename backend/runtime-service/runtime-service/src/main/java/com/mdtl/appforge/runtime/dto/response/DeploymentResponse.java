package com.mdtl.appforge.runtime.dto.response;

import com.mdtl.appforge.runtime.constants.DeploymentEnvironment;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

/** snapshot is only filled for single-deployment reads (null in lists). */
public record DeploymentResponse(Long id, String tenantId, Long applicationId, String appSlug, int version,
                                 Integer appVersion, boolean active, String deployedBy, Instant deployedAt,
                                 JsonNode snapshot, String name, DeploymentEnvironment environment,
                                 String notes) {
}
