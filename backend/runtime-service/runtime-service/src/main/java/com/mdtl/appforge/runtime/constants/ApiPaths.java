package com.mdtl.appforge.runtime.constants;

public final class ApiPaths {
    public static final String RUNTIME_APPS = "/api/v1/runtime/apps";
    public static final String PUBLIC = "/api/v1/public";
    public static final String PUBLIC_SITES = PUBLIC + "/sites";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
