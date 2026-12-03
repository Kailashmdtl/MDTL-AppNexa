package com.mdtl.appforge.runtime.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

/** designer-service: pages (PageResponse) of an application and forms. */
@Component
public class DesignerClient {

    private final RestClient restClient;

    public DesignerClient(RestClient.Builder builder,
                          @Value("${appforge.services.designer.url:http://localhost:8084}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /** @return JSON array of pages ({id, name, slug, routePath, isHome, layout, ...}); empty array if none. */
    public JsonNode listPages(String tenantId, Long applicationId) {
        JsonNode page = ClientSupport.call("designer-service", "Pages of application", applicationId, () ->
                restClient.get().uri(u -> u.path("/api/v1/pages")
                                .queryParam("applicationId", applicationId).queryParam("size", 100).build())
                        .headers(h -> ClientSupport.forwardHeaders(h, tenantId))
                        .retrieve().body(JsonNode.class));
        if (page == null) {
            return JsonNodeFactory.instance.arrayNode();
        }
        JsonNode content = page.isArray() ? page : page.get("content");
        return content == null ? JsonNodeFactory.instance.arrayNode() : content;
    }

    /** Site settings of the application (designer-service creates them with defaults when missing). */
    public JsonNode getSite(String tenantId, Long applicationId) {
        return ClientSupport.call("designer-service", "Site of application", applicationId, () ->
                restClient.get().uri("/api/v1/designer/sites/by-app/{applicationId}", applicationId)
                        .headers(h -> ClientSupport.forwardHeaders(h, tenantId))
                        .retrieve().body(JsonNode.class));
    }

    public JsonNode getForm(String tenantId, Long formId) {
        return ClientSupport.call("designer-service", "Form", formId, () ->
                restClient.get().uri("/api/v1/forms/{id}", formId)
                        .headers(h -> ClientSupport.forwardHeaders(h, tenantId))
                        .retrieve().body(JsonNode.class));
    }
}
