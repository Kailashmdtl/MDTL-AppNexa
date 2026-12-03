package com.mdtl.appforge.booking.constants;

public final class ApiPaths {
    /** Admin API (platform JWT + X-Tenant-Id). */
    public static final String ADMIN = "/api/v1/booking/apps/{appId}";
    /** Public API root: permitAll; member-only endpoints check a site member token themselves. */
    public static final String PUBLIC = "/api/v1/public";
    public static final String PUBLIC_APP = PUBLIC + "/apps/{appId}";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
