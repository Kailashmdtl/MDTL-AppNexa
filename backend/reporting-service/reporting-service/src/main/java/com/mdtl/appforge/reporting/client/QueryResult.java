package com.mdtl.appforge.reporting.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Normalised result of a datasource query: column names plus rows as ordered maps (column -> value).
 */
public record QueryResult(List<String> columns, List<Map<String, Object>> rows, long durationMs) {

    /**
     * Builds a result from datasource-service's raw JSON. Tolerates rows given as a list of maps or a list of lists,
     * and columns given as strings or as objects with "name"/"field"/"label".
     */
    @SuppressWarnings("unchecked")
    public static QueryResult fromRaw(Map<String, Object> raw) {
        if (raw == null) {
            return new QueryResult(List.of(), List.of(), 0);
        }
        List<String> columns = new ArrayList<>();
        if (raw.get("columns") instanceof List<?> cols) {
            for (Object c : cols) {
                columns.add(columnName(c, columns.size()));
            }
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        if (raw.get("rows") instanceof List<?> list) {
            for (Object r : list) {
                if (r instanceof Map<?, ?> m) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    m.forEach((k, v) -> row.put(String.valueOf(k), v));
                    for (String k : row.keySet()) {
                        if (!columns.contains(k)) {
                            columns.add(k);
                        }
                    }
                    rows.add(row);
                } else if (r instanceof List<?> values) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < values.size(); i++) {
                        while (columns.size() <= i) {
                            columns.add("col" + (columns.size() + 1));
                        }
                        row.put(columns.get(i), values.get(i));
                    }
                    rows.add(row);
                }
            }
        }
        long duration = raw.get("durationMs") instanceof Number n ? n.longValue() : 0;
        return new QueryResult(List.copyOf(columns), rows, duration);
    }

    private static String columnName(Object c, int index) {
        if (c instanceof Map<?, ?> m) {
            for (String key : List.of("name", "field", "label")) {
                Object v = m.get(key);
                if (v != null) {
                    return String.valueOf(v);
                }
            }
            return "col" + (index + 1);
        }
        return c == null ? "col" + (index + 1) : String.valueOf(c);
    }
}
