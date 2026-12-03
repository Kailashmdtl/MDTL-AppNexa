package com.mdtl.appforge.reporting.client;

import com.mdtl.appforge.reporting.constants.ApiPaths;
import com.mdtl.appforge.reporting.exception.ResourceNotFoundException;
import com.mdtl.appforge.reporting.exception.UpstreamServiceException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

/** Executes saved queries on datasource-service and forwards the caller's bearer token and tenant. */
@Component
public class DatasourceServiceClient {

    private static final Logger log = LoggerFactory.getLogger(DatasourceServiceClient.class);
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;

    public DatasourceServiceClient(RestClient.Builder builder,
                                   @Value("${appforge.services.datasource.url:http://localhost:8085}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public QueryResult execute(String tenantId, Long queryId, Map<String, Object> params) {
        try {
            Map<String, Object> raw = restClient.post().uri("/api/v1/queries/{id}/execute", queryId)
                    .headers(h -> forwardAuth(h, tenantId))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("params", params == null ? Map.of() : params))
                    .retrieve().body(MAP);
            return QueryResult.fromRaw(raw);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Query", queryId);
        } catch (RestClientException e) {
            log.warn("datasource-service call failed for query {}: {}", queryId, e.getMessage());
            throw new UpstreamServiceException("datasource-service failed to execute query " + queryId, e);
        }
    }

    private void forwardAuth(HttpHeaders headers, String tenantId) {
        if (tenantId != null) {
            headers.set(ApiPaths.TENANT_HEADER, tenantId);
        }
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String auth = req.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null) {
                headers.set(HttpHeaders.AUTHORIZATION, auth);
            }
        }
    }
}
