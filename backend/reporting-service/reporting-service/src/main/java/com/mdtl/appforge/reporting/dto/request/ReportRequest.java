package com.mdtl.appforge.reporting.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/** Create / update (full replace) a report. */
public record ReportRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @NotNull Long queryId,
        Map<String, Object> defaultParams,
        List<@Valid ColumnConfig> columns,
        List<@Valid FilterConfig> filters,
        List<@Valid SortConfig> sort,
        @Valid GroupingConfig grouping) {

    public ReportDefinition definition() {
        return new ReportDefinition(columns, filters, sort, grouping);
    }
}
