package com.mdtl.appforge.reporting.dto.response;

import java.util.List;
import java.util.Map;

/**
 * One group: its key values, formatted rows, raw aggregate values and formatted aggregate values.
 */
public record ReportGroup(Map<String, Object> key, int count, List<Map<String, String>> rows,
                          Map<String, Object> aggregates, Map<String, String> formattedAggregates) {
}
