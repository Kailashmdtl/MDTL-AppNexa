package com.mdtl.appforge.datasource.dto.response;

import com.mdtl.appforge.datasource.constants.DatasourceType;

import java.time.Instant;
import java.util.Map;

/** The secret is never returned: {@code secret} is "******" when one is stored, otherwise null. */
public record DatasourceResponse(
        Long id,
        String tenantId,
        String name,
        DatasourceType type,
        String host,
        Integer port,
        String databaseName,
        String username,
        String extraParams,
        String baseUrl,
        Map<String, String> headers,
        String secretHeader,
        String secret,
        boolean hasSecret,
        boolean readOnly,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
