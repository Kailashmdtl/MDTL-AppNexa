package com.mdtl.appforge.runtime.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** application-service: GET /api/v1/applications/{id} -> {id, slug, name, status, currentVersion, ...}. */
@Component
public class ApplicationClient {

    private final RestClient restClient;

    public ApplicationClient(RestClient.Builder builder,
                             @Value("${appforge.services.application.url:http://localhost:8083}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public JsonNode getApplication(String tenantId, Long applicationId) {
        return ClientSupport.call("application-service", "Application", applicationId, () ->
                restClient.get().uri("/api/v1/applications/{id}", applicationId)
                        .headers(h -> ClientSupport.forwardHeaders(h, tenantId))
                        .retrieve().body(JsonNode.class));
    }
}
