package com.mdtl.appforge.designer.client;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Calls application-service over REST, forwarding the caller's bearer token and tenant header. */
@Component
public class ApplicationServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ApplicationServiceClient.class);
    private static final String TENANT_HEADER = "X-Tenant-Id";

    private final RestClient restClient;

    public ApplicationServiceClient(RestClient.Builder builder,
                                    @Value("${appforge.services.application.url:http://localhost:8083}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /** @return true if the application exists; throws IllegalStateException if application-service is unreachable. */
    public boolean applicationExists(String tenantId, Long applicationId) {
        try {
            restClient.get().uri("/api/v1/applications/{id}", applicationId)
                    .headers(h -> {
                        h.set(TENANT_HEADER, tenantId);
                        forwardAuth(h);
                    })
                    .retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        } catch (RestClientException e) {
            log.warn("application-service unreachable: {}", e.getMessage());
            throw new IllegalStateException("application-service is unavailable", e);
        }
    }

    private void forwardAuth(HttpHeaders headers) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String auth = req.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null) {
                headers.set(HttpHeaders.AUTHORIZATION, auth);
            }
        }
    }
}
