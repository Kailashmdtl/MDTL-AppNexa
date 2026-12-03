package com.mdtl.appforge.reporting.service.export;

import com.mdtl.appforge.reporting.dto.response.ReportColumn;
import com.mdtl.appforge.reporting.dto.response.ReportGroup;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;

import java.util.*;
import java.util.stream.Collectors;

/**
 * A report flattened into a plain grid for exporters: header, then data rows; with grouping each group gets a
 * header row, its rows and a subtotal row; a grand total row closes the table when aggregates exist.
 * Aggregate values are placed under the column of their field when that column is visible.
 */
public record TableView(String title, List<String> header, List<Row> rows) {

    public enum Kind { DATA, GROUP, SUBTOTAL, TOTAL }

    public record Row(Kind kind, List<String> cells) {
    }

    public static TableView of(ReportRunResponse run) {
        List<ReportColumn> cols = run.columns();
        List<String> header = cols.stream().map(ReportColumn::label).toList();
        List<Row> rows = new ArrayList<>();
        if (run.groups() == null || run.groups().isEmpty()) {
            run.rows().forEach(r -> rows.add(data(r, cols)));
        } else {
            for (ReportGroup g : run.groups()) {
                String label = g.key().entrySet().stream()
                        .map(e -> e.getKey() + ": " + (e.getValue() == null ? "(empty)" : e.getValue()))
                        .collect(Collectors.joining(", ")) + " (" + g.count() + ")";
                rows.add(new Row(Kind.GROUP, padded(label, cols.size())));
                g.rows().forEach(r -> rows.add(data(r, cols)));
                if (!g.formattedAggregates().isEmpty()) {
                    rows.add(new Row(Kind.SUBTOTAL, aggregateCells("Subtotal", g.formattedAggregates(), cols)));
                }
            }
        }
        if (run.formattedTotals() != null && !run.formattedTotals().isEmpty()) {
            rows.add(new Row(Kind.TOTAL, aggregateCells("Total", run.formattedTotals(), cols)));
        }
        return new TableView(run.name(), header, rows);
    }

    private static Row data(Map<String, String> r, List<ReportColumn> cols) {
        return new Row(Kind.DATA, cols.stream().map(c -> Objects.toString(r.get(c.field()), "")).toList());
    }

    private static List<String> padded(String first, int size) {
        List<String> cells = new ArrayList<>(Collections.nCopies(Math.max(size, 1), ""));
        cells.set(0, first);
        return cells;
    }

    private static List<String> aggregateCells(String label, Map<String, String> aggs, List<ReportColumn> cols) {
        List<String> cells = padded(label, cols.size());
        List<String> unplaced = new ArrayList<>();
        for (var e : aggs.entrySet()) {
            int idx = columnIndexFor(e.getKey(), cols);
            if (idx > 0 && cells.get(idx).isEmpty()) {
                cells.set(idx, e.getValue());
            } else {
                unplaced.add(e.getKey() + "=" + e.getValue());
            }
        }
        if (!unplaced.isEmpty()) {
            cells.set(0, label + " " + String.join(", ", unplaced));
        }
        return cells;
    }

    /** Aggregate keys look like "sum_amount"; match the suffix against visible column fields. */
    private static int columnIndexFor(String key, List<ReportColumn> cols) {
        for (int i = 0; i < cols.size(); i++) {
            String f = cols.get(i).field();
            if (key.equals(f) || key.endsWith("_" + f)) {
                return i;
            }
        }
        return -1;
    }
}
