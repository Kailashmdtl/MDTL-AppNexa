package com.mdtl.appforge.datasource.constants;

public final class ApiPaths {
    public static final String DATASOURCES = "/api/v1/datasources";
    public static final String QUERIES = "/api/v1/queries";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String MASKED_SECRET = "******";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
