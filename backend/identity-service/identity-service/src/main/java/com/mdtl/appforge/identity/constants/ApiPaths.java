package com.mdtl.appforge.identity.constants;

public final class ApiPaths {
    public static final String AUTH = "/api/v1/auth";
    public static final String LOGIN = AUTH + "/login";
    public static final String SIGNUP = AUTH + "/signup";
    public static final String USERS = "/api/v1/users";
    public static final String ROLES = "/api/v1/roles";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String[] PUBLIC_PATHS = {
            LOGIN, SIGNUP, "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
