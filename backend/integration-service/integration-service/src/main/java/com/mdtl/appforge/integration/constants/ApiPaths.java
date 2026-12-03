package com.mdtl.appforge.integration.constants;

public final class ApiPaths {
    public static final String BASE = "/api/v1";
    public static final String WEBHOOKS = BASE + "/webhooks";
    public static final String EVENTS = BASE + "/events";
    public static final String INCOMING_HOOKS = BASE + "/incoming-hooks";
    public static final String HOOKS = BASE + "/hooks";
    public static final String EMAIL = BASE + "/email";
    public static final String CONNECTORS = BASE + "/connectors";

    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String DEFAULT_TENANT = "default";

    public static final String SIGNATURE_HEADER = "X-AppForge-Signature";
    public static final String EVENT_HEADER = "X-AppForge-Event";
    public static final String DELIVERY_HEADER = "X-AppForge-Delivery";

    public static final String[] PUBLIC_PATHS = {
            "/actuator/health", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
            HOOKS + "/**"
    };

    private ApiPaths() {
    }
}
