package com.mdtl.appforge.datasource.mapper;

import com.mdtl.appforge.datasource.constants.ApiPaths;
import com.mdtl.appforge.datasource.dto.request.DatasourceRequest;
import com.mdtl.appforge.datasource.dto.response.DatasourceResponse;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import org.springframework.stereotype.Component;

/** Maps datasources. The secret is handled by the service (encryption) and never copied into a response. */
@Component
public class DatasourceMapper {

    /** Copies every non-secret field from the request. */
    public void apply(DatasourceEntity e, DatasourceRequest r) {
        e.setName(r.name().trim());
        e.setType(r.type());
        e.setHost(trim(r.host()));
        e.setPort(r.port());
        e.setDatabaseName(trim(r.databaseName()));
        e.setUsername(trim(r.username()));
        e.setExtraParams(trim(r.extraParams()));
        e.setBaseUrl(trim(r.baseUrl()));
        e.setHeadersJson(JsonColumns.write(r.headers()));
        e.setSecretHeader(trim(r.secretHeader()));
        e.setReadOnly(Boolean.TRUE.equals(r.readOnly()));
    }

    public DatasourceResponse toResponse(DatasourceEntity e) {
        boolean hasSecret = e.getSecretEncrypted() != null;
        return new DatasourceResponse(e.getId(), e.getTenantId(), e.getName(), e.getType(), e.getHost(), e.getPort(),
                e.getDatabaseName(), e.getUsername(), e.getExtraParams(), e.getBaseUrl(),
                JsonColumns.headers(e.getHeadersJson()), e.getSecretHeader(),
                hasSecret ? ApiPaths.MASKED_SECRET : null, hasSecret, e.isReadOnly(),
                e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
