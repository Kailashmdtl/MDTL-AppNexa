package com.mdtl.appforge.reporting.dto.response;

import com.mdtl.appforge.reporting.dto.request.ColumnConfig;
import com.mdtl.appforge.reporting.dto.request.FilterConfig;
import com.mdtl.appforge.reporting.dto.request.GroupingConfig;
import com.mdtl.appforge.reporting.dto.request.SortConfig;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ReportResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String name,
        String description,
        Long queryId,
        Map<String, Object> defaultParams,
        List<ColumnConfig> columns,
        List<FilterConfig> filters,
        List<SortConfig> sort,
        GroupingConfig grouping,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
