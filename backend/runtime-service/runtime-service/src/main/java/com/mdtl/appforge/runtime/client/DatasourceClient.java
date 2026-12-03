package com.mdtl.appforge.runtime.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.Map;

/** datasource-service: POST /api/v1/queries/{id}/execute {params} -> {columns, rows, rowCount, durationMs}. */
@Component
public class DatasourceClient {

    private final RestClient restClient;

    public DatasourceClient(RestClient.Builder builder,
                            @Value("${appforge.services.datasource.url:http://localhost:8085}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public JsonNode execute(String tenantId, Long queryId, Map<String, Object> params) {
        return ClientSupport.call("datasource-service", "Query", queryId, () ->
                restClient.post().uri("/api/v1/queries/{id}/execute", queryId)
                        .headers(h -> ClientSupport.forwardHeaders(h, tenantId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("params", params == null ? Map.of() : params))
                        .retrieve().body(JsonNode.class));
    }
}
