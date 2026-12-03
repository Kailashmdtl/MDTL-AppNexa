package com.mdtl.appforge.template.constants;

public final class ApiPaths {
    public static final String TEMPLATES = "/api/v1/templates";
    public static final String ENTITY_MODELS = "/api/v1/entity-models";
    public static final String GENERATOR = "/api/v1/generator";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    /** Tenant id used for built-in templates that every tenant can see. */
    public static final String GLOBAL_TENANT = "global";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
