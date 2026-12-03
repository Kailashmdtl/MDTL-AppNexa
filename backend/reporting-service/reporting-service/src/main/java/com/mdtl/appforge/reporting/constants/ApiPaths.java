package com.mdtl.appforge.reporting.constants;

public final class ApiPaths {
    public static final String REPORTS = "/api/v1/reports";
    public static final String DASHBOARDS = "/api/v1/dashboards";
    public static final String AUDIT = "/api/v1/audit";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
