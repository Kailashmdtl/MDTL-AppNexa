package com.mdtl.appforge.tenant.constants;

public final class ApiPaths {
    public static final String TENANTS = "/api/v1/tenants";
    public static final String WORKSPACES = "/api/v1/workspaces";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
