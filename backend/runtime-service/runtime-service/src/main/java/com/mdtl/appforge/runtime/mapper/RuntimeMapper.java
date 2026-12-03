package com.mdtl.appforge.runtime.mapper;

import com.mdtl.appforge.runtime.dto.response.DeploymentResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.entity.RecordEntity;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@Component
public class RuntimeMapper {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public RuntimeMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    public JsonNode toTree(Object value) {
        return objectMapper.valueToTree(value);
    }

    public JsonNode readTree(String json) {
        return objectMapper.readTree(json);
    }

    public Map<String, Object> toMap(String json) {
        return objectMapper.readValue(json, MAP);
    }

    public DeploymentResponse toResponse(DeploymentEntity e, boolean withSnapshot) {
        JsonNode snapshot = withSnapshot ? objectMapper.readTree(e.getSnapshot()) : null;
        return new DeploymentResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getAppSlug(),
                e.getVersion(), e.getAppVersion(), e.isActive(), e.getDeployedBy(), e.getDeployedAt(), snapshot,
                e.getName(), e.getEnvironment(), e.getNotes());
    }

    public RecordResponse toResponse(RecordEntity e, List<Object> actionsToRun) {
        return new RecordResponse(e.getId(), e.getApplicationId(), e.getCollectionKey(), toMap(e.getData()),
                e.getRowVersion(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt(),
                actionsToRun == null ? List.of() : actionsToRun);
    }
}
