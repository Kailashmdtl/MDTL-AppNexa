package com.mdtl.appforge.datasource.dto.response;

import com.mdtl.appforge.datasource.dto.request.QueryParameter;
import com.mdtl.appforge.datasource.dto.request.RestConfig;

import java.time.Instant;
import java.util.List;

public record QueryResponse(
        Long id,
        String tenantId,
        Long datasourceId,
        Long applicationId,
        String name,
        String sql,
        RestConfig rest,
        List<QueryParameter> parameters,
        boolean runOnPageLoad,
        int timeoutSeconds,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
