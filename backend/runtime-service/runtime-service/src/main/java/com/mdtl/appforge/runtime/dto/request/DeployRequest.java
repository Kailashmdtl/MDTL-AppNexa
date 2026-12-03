package com.mdtl.appforge.runtime.dto.request;

import com.mdtl.appforge.runtime.constants.DeploymentEnvironment;
import jakarta.validation.constraints.Size;

/** Optional body of POST /deployments; environment defaults to DEVELOPMENT. */
public record DeployRequest(
        @Size(max = 150) String name,
        DeploymentEnvironment environment,
        @Size(max = 2000) String notes) {
}
