package com.mdtl.appforge.reporting.dto.response;

import java.util.List;
import java.util.Map;

/**
 * Formatted report output. Without grouping, {@code rows} holds all rows and {@code groups} is empty;
 * with grouping, rows live inside each group. {@code totals} are grand-total aggregates.
 */
public record ReportRunResponse(
        Long reportId,
        String name,
        List<ReportColumn> columns,
        List<Map<String, String>> rows,
        List<ReportGroup> groups,
        Map<String, Object> totals,
        Map<String, String> formattedTotals,
        int rowCount,
        long durationMs) {
}
