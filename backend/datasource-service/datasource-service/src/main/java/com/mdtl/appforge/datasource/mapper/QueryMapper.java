package com.mdtl.appforge.datasource.mapper;

import com.mdtl.appforge.datasource.dto.request.QueryRequest;
import com.mdtl.appforge.datasource.dto.request.RestConfig;
import com.mdtl.appforge.datasource.dto.response.QueryResponse;
import com.mdtl.appforge.datasource.entity.QueryEntity;
import org.springframework.stereotype.Component;

@Component
public class QueryMapper {

    public static final int DEFAULT_TIMEOUT_SECONDS = 30;

    public void apply(QueryEntity e, QueryRequest r) {
        e.setDatasourceId(r.datasourceId());
        e.setApplicationId(r.applicationId());
        e.setName(r.name().trim());
        e.setSqlText(r.sql() == null || r.sql().isBlank() ? null : r.sql());
        RestConfig rest = r.rest();
        e.setRestMethod(rest == null ? null : (rest.method() == null ? "GET" : rest.method()));
        e.setRestPath(rest == null ? null : rest.path());
        e.setRestHeadersJson(rest == null ? null : JsonColumns.write(rest.headers()));
        e.setRestBody(rest == null ? null : rest.body());
        e.setParametersJson(JsonColumns.write(r.parameters()));
        e.setRunOnPageLoad(Boolean.TRUE.equals(r.runOnPageLoad()));
        e.setTimeoutSeconds(r.timeoutSeconds() == null ? DEFAULT_TIMEOUT_SECONDS : r.timeoutSeconds());
    }

    public RestConfig restConfig(QueryEntity e) {
        return e.getRestMethod() == null ? null : new RestConfig(e.getRestMethod(), e.getRestPath(),
                JsonColumns.headers(e.getRestHeadersJson()), e.getRestBody());
    }

    public QueryResponse toResponse(QueryEntity e) {
        return new QueryResponse(e.getId(), e.getTenantId(), e.getDatasourceId(), e.getApplicationId(), e.getName(),
                e.getSqlText(), restConfig(e), JsonColumns.parameters(e.getParametersJson()), e.isRunOnPageLoad(),
                e.getTimeoutSeconds(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }
}
