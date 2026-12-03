package com.mdtl.appforge.integration.dto.request;

import com.mdtl.appforge.integration.constants.AuthType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Register an external API. secret = API key / bearer token / basic password (null on update keeps it).
 * authHeader = header for API_KEY (default X-API-Key); username for BASIC.
 */
public record ConnectorRequest(
        Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 2000) String baseUrl,
        @NotNull AuthType authType,
        @Size(max = 100) String authHeader,
        @Size(max = 200) String username,
        @Size(max = 1000) String secret) {
}
