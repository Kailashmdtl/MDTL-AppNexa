package com.mdtl.appforge.datasource.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Create / update a query. SQL datasources need {@code sql}; REST datasources need {@code rest}. */
public record QueryRequest(
        @NotNull Long datasourceId,
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 4000) String sql,
        @Valid RestConfig rest,
        List<@Valid QueryParameter> parameters,
        Boolean runOnPageLoad,
        @Min(1) @Max(300) Integer timeoutSeconds) {
}
