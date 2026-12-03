package com.mdtl.appforge.datasource.dto.request;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

/**
 * Create / update a datasource. {@code secret} = password (JDBC) or API key (REST):
 * null or "******" keeps the stored secret on update, "" clears it.
 */
public record DatasourceRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull DatasourceType type,
        @Size(max = 255) String host,
        @Min(1) @Max(65535) Integer port,
        @Size(max = 255) String databaseName,
        @Size(max = 150) String username,
        @Size(max = 1000) String extraParams,
        @Size(max = 1000) String baseUrl,
        Map<String, String> headers,
        @Size(max = 100) String secretHeader,
        @Size(max = 2000) String secret,
        Boolean readOnly) {
}
