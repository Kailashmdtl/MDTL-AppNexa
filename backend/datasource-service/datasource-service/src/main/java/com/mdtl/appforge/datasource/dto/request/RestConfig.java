package com.mdtl.appforge.datasource.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

/** REST query: path is appended to the datasource base URL; {{name}} values are URL-encoded in the path. */
public record RestConfig(
        @Pattern(regexp = "^(GET|POST|PUT|PATCH|DELETE)$", message = "must be GET, POST, PUT, PATCH or DELETE") String method,
        @Size(max = 2000) String path,
        Map<String, String> headers,
        @Size(max = 4000) String body) {
}
