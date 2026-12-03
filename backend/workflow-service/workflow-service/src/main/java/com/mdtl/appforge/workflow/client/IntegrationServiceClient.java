package com.mdtl.appforge.workflow.client;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

/**
 * Calls integration-service over REST (email, outbound webhooks) and forwards the caller's bearer token and tenant.
 * Paths: POST /api/v1/email/send ({templateId, subject, body, to[], variables}) and POST /api/v1/events.
 */
@Component
public class IntegrationServiceClient {

    public static final String EMAIL_PATH = "/api/v1/email/send";
    public static final String EVENTS_PATH = "/api/v1/events";

    private static final Logger log = LoggerFactory.getLogger(IntegrationServiceClient.class);

    private final RestClient restClient;

    public IntegrationServiceClient(RestClient.Builder builder,
                                    @Value("${appforge.services.integration.url:http://localhost:8089}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public void sendEmail(String tenantId, Map<String, Object> email) {
        post(tenantId, EMAIL_PATH, email);
    }

    /** Publishes {applicationId, event, payload}; integration-service fans it out to subscribed webhooks (202). */
    public void publishEvent(String tenantId, Map<String, Object> event) {
        post(tenantId, EVENTS_PATH, event);
    }

    private void post(String tenantId, String path, Map<String, Object> body) {
        try {
            restClient.post().uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> forward(h, tenantId))
                    .body(body)
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("integration-service call {} failed: {}", path, e.getMessage());
            throw new IllegalStateException("integration-service is unavailable: " + e.getMessage(), e);
        }
    }

    private void forward(HttpHeaders headers, String tenantId) {
        headers.set("X-Tenant-Id", tenantId);
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String auth = req.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null) {
                headers.set(HttpHeaders.AUTHORIZATION, auth);
            }
        }
    }
}
