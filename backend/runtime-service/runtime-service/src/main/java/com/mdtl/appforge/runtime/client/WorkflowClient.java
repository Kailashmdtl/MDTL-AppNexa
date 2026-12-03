package com.mdtl.appforge.runtime.client;

import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.response.RuleEvaluationResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

/** workflow-service: POST /api/v1/rules/evaluate {applicationId, trigger, key, data}. */
@Component
public class WorkflowClient {

    private final RestClient restClient;

    public WorkflowClient(RestClient.Builder builder,
                          @Value("${appforge.services.workflow.url:http://localhost:8086}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public RuleEvaluationResult evaluate(String tenantId, Long applicationId, RuleTrigger trigger, String key,
                                         Map<String, Object> data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("applicationId", applicationId);
        body.put("trigger", trigger.name());
        body.put("key", key);
        body.put("data", data);
        return ClientSupport.call("workflow-service", "Rules of application", applicationId, () ->
                restClient.post().uri("/api/v1/rules/evaluate")
                        .headers(h -> ClientSupport.forwardHeaders(h, tenantId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve().body(RuleEvaluationResult.class));
    }
}
