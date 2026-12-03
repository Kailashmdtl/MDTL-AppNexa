package com.mdtl.appforge.datasource.dto.response;

import java.util.List;
import java.util.Map;

/** Result of executing a query. For SQL updates, rows is empty and rowCount = affected rows. */
public record QueryResultResponse(List<String> columns, List<Map<String, Object>> rows, int rowCount,
                                  long durationMs, boolean truncated) {
}
