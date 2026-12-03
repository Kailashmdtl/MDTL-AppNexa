package com.mdtl.appforge.workflow.constants;

public final class ApiPaths {
    public static final String RULES = "/api/v1/rules";
    public static final String WORKFLOWS = "/api/v1/workflows";
    public static final String INSTANCES = "/api/v1/workflow-instances";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String ADMIN_ROLE = "ADMIN";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
