package com.mdtl.appforge.commerce.client;

import com.mdtl.appforge.commerce.constants.ApiPaths;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.util.Map;

/**
 * Publishes store events to integration-service POST /api/v1/events ({applicationId, event, payload}).
 * Best effort: disabled unless appforge.commerce.events.enabled=true, short timeouts, every failure is logged
 * and swallowed. The caller's platform Authorization header is forwarded (never a header of a public request).
 */
@Component
public class IntegrationServiceClient {

    private static final Logger log = LoggerFactory.getLogger(IntegrationServiceClient.class);

    private final RestClient rest;
    private final boolean enabled;

    public IntegrationServiceClient(RestClient.Builder builder,
                                    @Value("${appforge.services.integration.url:http://localhost:8089}") String url,
                                    @Value("${appforge.commerce.events.enabled:false}") boolean enabled) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.rest = builder.baseUrl(url).requestFactory(factory).build();
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Returns true when the event was accepted; false when disabled or failed. Never throws. */
    public boolean publish(String tenantId, Long applicationId, String event, Map<String, Object> payload) {
        if (!enabled) {
            return false;
        }
        try {
            String auth = platformAuthorization();
            rest.post().uri("/api/v1/events")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> {
                        h.set(ApiPaths.TENANT_HEADER, tenantId);
                        if (auth != null) {
                            h.set(HttpHeaders.AUTHORIZATION, auth);
                        }
                    })
                    .body(Map.of("applicationId", applicationId, "event", event, "payload", payload))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RuntimeException e) {
            log.warn("Could not publish {} for app {} to integration-service: {}", event, applicationId,
                    e.getMessage());
            return false;
        }
    }

    private static String platformAuthorization() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            if (req.getRequestURI() != null && req.getRequestURI().contains(ApiPaths.PUBLIC + "/")) {
                return null;
            }
            return req.getHeader(HttpHeaders.AUTHORIZATION);
        }
        return null;
    }
}
