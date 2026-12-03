package com.mdtl.appforge.reporting.dto.request;

import com.mdtl.appforge.reporting.constants.FilterOperator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Row filter applied in Java after the query returns, e.g. {"field":"status","operator":"EQ","value":"OPEN"}. */
public record FilterConfig(@NotBlank String field, @NotNull FilterOperator operator, Object value) {
}
