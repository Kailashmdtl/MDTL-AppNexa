package com.mdtl.appforge.commerce.constants;

public final class ApiPaths {
    public static final String ADMIN_APPS = "/api/v1/commerce/apps";
    public static final String PUBLIC = "/api/v1/public";
    public static final String PUBLIC_APPS = PUBLIC + "/apps";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String CART_TOKEN_HEADER = "X-Cart-Token";
    public static final String DEFAULT_TENANT = "default";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
