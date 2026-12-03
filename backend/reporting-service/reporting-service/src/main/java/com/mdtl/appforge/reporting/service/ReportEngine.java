package com.mdtl.appforge.reporting.service;

import com.mdtl.appforge.reporting.client.QueryResult;
import com.mdtl.appforge.reporting.constants.AggregateFunction;
import com.mdtl.appforge.reporting.constants.ColumnFormat;
import com.mdtl.appforge.reporting.dto.request.*;
import com.mdtl.appforge.reporting.dto.response.ReportColumn;
import com.mdtl.appforge.reporting.dto.response.ReportGroup;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.*;

/**
 * Pure, stateless report computation: filter -> sort -> group -> aggregate -> format. All in Java, no SQL.
 */
@Component
public class ReportEngine {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    public ReportRunResponse run(Long reportId, String name, ReportDefinition def, QueryResult data) {
        ReportDefinition d = def == null ? ReportDefinition.empty() : def;
        List<ColumnConfig> columns = resolveColumns(d.columnsOrEmpty(), data.columns());
        List<ReportColumn> visible = columns.stream().filter(ColumnConfig::shown)
                .map(c -> new ReportColumn(c.field(), c.labelOrField(), c.formatOrText())).toList();
        Map<String, ColumnFormat> formats = new HashMap<>();
        columns.forEach(c -> formats.put(c.field(), c.formatOrText()));

        List<Map<String, Object>> rows = sort(filter(data.rows(), d.filtersOrEmpty()), d.sortOrEmpty());

        GroupingConfig grouping = d.grouping();
        List<AggregateConfig> aggs = grouping == null ? List.of() : grouping.aggregatesOrEmpty();
        List<String> groupBy = grouping == null ? List.of() : grouping.groupByOrEmpty();

        Map<String, Object> totals = aggregateAll(rows, aggs);
        List<ReportGroup> groups = new ArrayList<>();
        List<Map<String, String>> flatRows = List.of();
        if (groupBy.isEmpty()) {
            flatRows = rows.stream().map(r -> formatRow(r, visible)).toList();
        } else {
            Map<List<Object>, List<Map<String, Object>>> buckets = new LinkedHashMap<>();
            for (Map<String, Object> r : rows) {
                List<Object> key = groupBy.stream().map(r::get).toList();
                buckets.computeIfAbsent(key, k -> new ArrayList<>()).add(r);
            }
            for (var e : buckets.entrySet()) {
                Map<String, Object> key = new LinkedHashMap<>();
                for (int i = 0; i < groupBy.size(); i++) {
                    key.put(groupBy.get(i), e.getKey().get(i));
                }
                Map<String, Object> groupAggs = aggregateAll(e.getValue(), aggs);
                groups.add(new ReportGroup(key, e.getValue().size(),
                        e.getValue().stream().map(r -> formatRow(r, visible)).toList(),
                        groupAggs, formatAggregates(groupAggs, aggs, formats)));
            }
        }
        return new ReportRunResponse(reportId, name, visible, flatRows, groups, totals,
                formatAggregates(totals, aggs, formats), rows.size(), data.durationMs());
    }

    /** Configured columns sorted by order; when none are configured, every query column as TEXT. */
    public List<ColumnConfig> resolveColumns(List<ColumnConfig> configured, List<String> queryColumns) {
        if (configured == null || configured.isEmpty()) {
            List<ColumnConfig> all = new ArrayList<>();
            for (int i = 0; i < queryColumns.size(); i++) {
                all.add(new ColumnConfig(queryColumns.get(i), null, ColumnFormat.TEXT, true, i));
            }
            return all;
        }
        return configured.stream().sorted(Comparator.comparingInt(ColumnConfig::orderOrMax)).toList();
    }

    // ---------------------------------------------------------------- filter / sort

    public List<Map<String, Object>> filter(List<Map<String, Object>> rows, List<FilterConfig> filters) {
        if (filters == null || filters.isEmpty()) {
            return rows;
        }
        return rows.stream().filter(r -> filters.stream().allMatch(f -> matches(r.get(f.field()), f))).toList();
    }

    private boolean matches(Object v, FilterConfig f) {
        Object target = f.value();
        return switch (f.operator()) {
            case IS_NULL -> v == null;
            case NOT_NULL -> v != null;
            case EQ -> v != null && compare(v, target) == 0;
            case NE -> v == null || compare(v, target) != 0;
            case GT -> v != null && compare(v, target) > 0;
            case GE -> v != null && compare(v, target) >= 0;
            case LT -> v != null && compare(v, target) < 0;
            case LE -> v != null && compare(v, target) <= 0;
            case CONTAINS -> v != null && target != null
                    && lower(v).contains(lower(target));
            case STARTS_WITH -> v != null && target != null
                    && lower(v).startsWith(lower(target));
            case IN -> v != null && target instanceof Collection<?> c && c.stream().anyMatch(t -> compare(v, t) == 0);
        };
    }

    public List<Map<String, Object>> sort(List<Map<String, Object>> rows, List<SortConfig> sorts) {
        if (sorts == null || sorts.isEmpty()) {
            return rows;
        }
        Comparator<Map<String, Object>> cmp = null;
        for (SortConfig s : sorts) {
            Comparator<Map<String, Object>> c = (a, b) -> compareNullsLast(a.get(s.field()), b.get(s.field()));
            if (s.descending()) {
                c = c.reversed();
            }
            cmp = cmp == null ? c : cmp.thenComparing(c);
        }
        List<Map<String, Object>> copy = new ArrayList<>(rows);
        copy.sort(cmp);
        return copy;
    }

    private static int compareNullsLast(Object a, Object b) {
        if (a == null || b == null) {
            return a == null ? (b == null ? 0 : 1) : -1;
        }
        return compare(a, b);
    }

    /** Numeric when both sides are numbers (or numeric strings), else case-insensitive text. */
    static int compare(Object a, Object b) {
        if (a == null || b == null) {
            return a == null ? (b == null ? 0 : -1) : 1;
        }
        BigDecimal x = toNumber(a);
        BigDecimal y = toNumber(b);
        if (x != null && y != null) {
            return x.compareTo(y);
        }
        if (a instanceof Boolean || b instanceof Boolean) {
            return lower(a).compareTo(lower(b));
        }
        return lower(a).compareTo(lower(b));
    }

    private static String lower(Object o) {
        return String.valueOf(o).toLowerCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------- aggregation

    public Map<String, Object> aggregateAll(List<Map<String, Object>> rows, List<AggregateConfig> aggs) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (AggregateConfig a : aggs) {
            out.put(a.key(), aggregate(rows, a.field(), a.function()));
        }
        return out;
    }

    /**
     * SUM/AVG/MIN/MAX over numeric values (non-numeric values are skipped; MIN/MAX fall back to text when no value
     * is numeric). COUNT counts rows, or non-null values when a field is given. Empty input: COUNT 0, SUM 0, others null.
     */
    public Object aggregate(List<Map<String, Object>> rows, String field, AggregateFunction fn) {
        boolean noField = field == null || field.isBlank();
        if (fn == AggregateFunction.COUNT) {
            return noField ? (double) rows.size() : (double) rows.stream().filter(r -> r.get(field) != null).count();
        }
        if (noField) {
            return null;
        }
        List<BigDecimal> nums = new ArrayList<>();
        List<Object> others = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Object v = r.get(field);
            if (v == null) {
                continue;
            }
            BigDecimal n = toNumber(v);
            if (n != null) {
                nums.add(n);
            } else {
                others.add(v);
            }
        }
        switch (fn) {
            case SUM:
                return nums.stream().reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
            case AVG:
                return nums.isEmpty() ? null : nums.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(nums.size()), MathContext.DECIMAL64).doubleValue();
            case MIN:
                if (!nums.isEmpty()) {
                    return Collections.min(nums).doubleValue();
                }
                return others.stream().min(ReportEngine::compare).orElse(null);
            case MAX:
                if (!nums.isEmpty()) {
                    return Collections.max(nums).doubleValue();
                }
                return others.stream().max(ReportEngine::compare).orElse(null);
            default:
                return null;
        }
    }

    public static BigDecimal toNumber(Object v) {
        if (v instanceof BigDecimal b) {
            return b;
        }
        if (v instanceof Number n) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                return null;
            }
            return n instanceof Long || n instanceof Integer || n instanceof Short || n instanceof Byte
                    ? BigDecimal.valueOf(n.longValue()) : new BigDecimal(n.toString());
        }
        if (v instanceof String s && !s.isBlank()) {
            try {
                return new BigDecimal(s.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- formatting

    private Map<String, String> formatRow(Map<String, Object> row, List<ReportColumn> columns) {
        Map<String, String> out = new LinkedHashMap<>();
        for (ReportColumn c : columns) {
            out.put(c.field(), format(row.get(c.field()), c.format()));
        }
        return out;
    }

    private Map<String, String> formatAggregates(Map<String, Object> values, List<AggregateConfig> aggs,
                                                 Map<String, ColumnFormat> formats) {
        Map<String, String> out = new LinkedHashMap<>();
        for (AggregateConfig a : aggs) {
            ColumnFormat f = a.function() == AggregateFunction.COUNT ? ColumnFormat.NUMBER
                    : formats.getOrDefault(a.field(), ColumnFormat.NUMBER);
            boolean minMax = a.function() == AggregateFunction.MIN || a.function() == AggregateFunction.MAX;
            if (f == ColumnFormat.TEXT || (f == ColumnFormat.DATE && !minMax)) {
                f = toNumber(values.get(a.key())) != null ? ColumnFormat.NUMBER : ColumnFormat.TEXT;
            }
            out.put(a.key(), format(values.get(a.key()), f));
        }
        return out;
    }

    /** NUMBER: 1,234.5 (up to 4 decimals); CURRENCY: 1,234.50; DATE: yyyy-MM-dd; TEXT: as is; null: "". */
    public static String format(Object value, ColumnFormat format) {
        if (value == null) {
            return "";
        }
        ColumnFormat f = format == null ? ColumnFormat.TEXT : format;
        switch (f) {
            case NUMBER, CURRENCY -> {
                BigDecimal n = toNumber(value);
                if (n == null) {
                    return String.valueOf(value);
                }
                DecimalFormat df = new DecimalFormat(f == ColumnFormat.CURRENCY ? "#,##0.00" : "#,##0.####",
                        DecimalFormatSymbols.getInstance(Locale.ROOT));
                return df.format(n);
            }
            case DATE -> {
                return formatDate(value);
            }
            default -> {
                return value instanceof Double d && d == Math.rint(d) && !Double.isInfinite(d)
                        ? String.valueOf(d.longValue()) : String.valueOf(value);
            }
        }
    }

    private static String formatDate(Object value) {
        try {
            if (value instanceof TemporalAccessor t) {
                if (t instanceof Instant i) {
                    return DATE.format(i.atOffset(ZoneOffset.UTC));
                }
                return DATE.format(t);
            }
            if (value instanceof Date d) {
                return DATE.format(d.toInstant().atOffset(ZoneOffset.UTC));
            }
            if (value instanceof Number n) {
                return DATE.format(Instant.ofEpochMilli(n.longValue()).atOffset(ZoneOffset.UTC));
            }
            String s = String.valueOf(value).trim();
            if (s.length() >= 10 && s.charAt(4) == '-' && s.charAt(7) == '-') {
                return LocalDate.parse(s.substring(0, 10)).format(DATE);
            }
            return s;
        } catch (RuntimeException e) {
            return String.valueOf(value);
        }
    }
}
