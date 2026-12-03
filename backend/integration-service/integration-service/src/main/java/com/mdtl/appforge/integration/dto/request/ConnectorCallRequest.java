package com.mdtl.appforge.integration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

/** Proxy call: path is appended to the connector base URL; body (any JSON) is sent as application/json. */
public record ConnectorCallRequest(
        @NotBlank @Pattern(regexp = "GET|POST|PUT|PATCH|DELETE", message = "must be GET, POST, PUT, PATCH or DELETE")
        String method,
        @Size(max = 2000) String path,
        Map<String, String> query,
        Object body) {
}
