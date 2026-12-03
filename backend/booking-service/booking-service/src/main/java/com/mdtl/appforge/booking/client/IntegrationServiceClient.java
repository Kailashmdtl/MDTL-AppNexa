package com.mdtl.appforge.booking.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Publishes events to integration-service POST /api/v1/events ({applicationId, event, payload}) with X-Tenant-Id.
 * Best-effort: failures are logged and reported as false, never thrown. The reminder job runs without a user
 * request, so an optional platform token (appforge.services.integration.token / APPFORGE_INTEGRATION_TOKEN) is sent.
 */
@Component
public class IntegrationServiceClient {

    public static final String EVENTS_PATH = "/api/v1/events";

    private static final Logger log = LoggerFactory.getLogger(IntegrationServiceClient.class);

    private final RestClient restClient;
    private final String token;

    public IntegrationServiceClient(RestClient.Builder builder,
                                    @Value("${appforge.services.integration.url:http://localhost:8089}") String baseUrl,
                                    @Value("${appforge.services.integration.token:}") String token) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.token = token;
    }

    public boolean publishEvent(String tenantId, Long applicationId, String event, Map<String, Object> payload) {
        try {
            restClient.post().uri(EVENTS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> {
                        h.set("X-Tenant-Id", tenantId);
                        if (token != null && !token.isBlank()) {
                            h.set(HttpHeaders.AUTHORIZATION, "Bearer " + token);
                        }
                    })
                    .body(Map.of("applicationId", applicationId, "event", event, "payload", payload))
                    .retrieve().toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            log.warn("integration-service event {} failed: {}", event, e.getMessage());
            return false;
        }
    }
}
