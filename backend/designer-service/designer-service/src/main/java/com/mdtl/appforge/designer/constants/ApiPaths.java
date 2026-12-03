package com.mdtl.appforge.designer.constants;

public final class ApiPaths {
    public static final String PAGES = "/api/v1/pages";
    public static final String FORMS = "/api/v1/forms";
    public static final String DESIGNER = "/api/v1/designer";
    public static final String CUSTOM_COMPONENTS = DESIGNER + "/custom-components";
    public static final String SITES = DESIGNER + "/sites";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";
    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    private ApiPaths() {
    }
}
