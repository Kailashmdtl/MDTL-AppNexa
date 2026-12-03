package com.mdtl.appforge.reporting.service;

import com.mdtl.appforge.reporting.client.QueryResult;
import com.mdtl.appforge.reporting.constants.AggregateFunction;
import com.mdtl.appforge.reporting.constants.ColumnFormat;
import com.mdtl.appforge.reporting.constants.FilterOperator;
import com.mdtl.appforge.reporting.dto.request.*;
import com.mdtl.appforge.reporting.dto.response.ReportGroup;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class ReportEngineTest {

    private final ReportEngine engine = new ReportEngine();

    private static List<Map<String, Object>> rows() {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(row("North", "Alice", 100.5, "2024-01-05T10:00:00"));
        rows.add(row("South", "Bob", 50, "2024-02-01"));
        rows.add(row("North", "Carol", "200", "2024-03-10"));
        rows.add(row("South", "Dan", null, "2024-04-10"));
        rows.add(row("East", "Eve", 10, null));
        return rows;
    }

    private static Map<String, Object> row(String region, String name, Object amount, Object date) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("region", region);
        m.put("name", name);
        m.put("amount", amount);
        m.put("date", date);
        return m;
    }

    @Test
    void aggregatesSkipNullsAndParseNumericStrings() {
        List<Map<String, Object>> rows = rows();
        assertThat(engine.aggregate(rows, "amount", AggregateFunction.SUM)).isEqualTo(360.5);
        assertThat(engine.aggregate(rows, "amount", AggregateFunction.AVG)).isEqualTo(90.125);
        assertThat(engine.aggregate(rows, "amount", AggregateFunction.MIN)).isEqualTo(10.0);
        assertThat(engine.aggregate(rows, "amount", AggregateFunction.MAX)).isEqualTo(200.0);
        assertThat(engine.aggregate(rows, "amount", AggregateFunction.COUNT)).isEqualTo(4.0);
        assertThat(engine.aggregate(rows, null, AggregateFunction.COUNT)).isEqualTo(5.0);
        assertThat(engine.aggregate(rows, "name", AggregateFunction.MAX)).isEqualTo("Eve");
        assertThat(engine.aggregate(List.of(), "amount", AggregateFunction.SUM)).isEqualTo(0.0);
        assertThat(engine.aggregate(List.of(), "amount", AggregateFunction.AVG)).isNull();
    }

    @Test
    void groupsWithSubtotalsAndGrandTotal() {
        ReportDefinition def = new ReportDefinition(
                List.of(new ColumnConfig("region", "Region", ColumnFormat.TEXT, true, 1),
                        new ColumnConfig("amount", "Amount", ColumnFormat.CURRENCY, true, 2),
                        new ColumnConfig("date", "Date", ColumnFormat.DATE, false, 3)),
                List.of(),
                List.of(new SortConfig("region", "asc")),
                new GroupingConfig(List.of("region"), List.of(
                        new AggregateConfig("amount", AggregateFunction.SUM, null),
                        new AggregateConfig(null, AggregateFunction.COUNT, "rows"))));

        ReportRunResponse r = engine.run(1L, "Sales", def,
                new QueryResult(List.of("region", "name", "amount", "date"), rows(), 7));

        assertThat(r.rowCount()).isEqualTo(5);
        assertThat(r.columns()).extracting("field").containsExactly("region", "amount");
        assertThat(r.rows()).isEmpty();
        assertThat(r.groups()).extracting(g -> g.key().get("region")).containsExactly("East", "North", "South");
        ReportGroup north = r.groups().get(1);
        assertThat(north.count()).isEqualTo(2);
        assertThat(north.aggregates().get("sum_amount")).isEqualTo(300.5);
        assertThat(north.formattedAggregates().get("sum_amount")).isEqualTo("300.50");
        assertThat(north.rows().get(0).get("amount")).isEqualTo("100.50");
        assertThat(r.totals().get("sum_amount")).isEqualTo(360.5);
        assertThat(r.totals().get("rows")).isEqualTo(5.0);
        assertThat(r.formattedTotals().get("rows")).isEqualTo("5");
        assertThat(r.durationMs()).isEqualTo(7);
    }

    @Test
    void filtersAndSortsWithoutGrouping() {
        ReportDefinition def = new ReportDefinition(List.of(),
                List.of(new FilterConfig("amount", FilterOperator.GE, 50),
                        new FilterConfig("name", FilterOperator.CONTAINS, "o")),
                List.of(new SortConfig("amount", "desc")), null);

        ReportRunResponse r = engine.run(1L, "x", def,
                new QueryResult(List.of("region", "name", "amount", "date"), rows(), 0));

        assertThat(r.rows()).extracting(m -> m.get("name")).containsExactly("Carol", "Bob");
        assertThat(r.columns()).hasSize(4);
        assertThat(r.groups()).isEmpty();
    }

    @Test
    void formatsValues() {
        assertThat(ReportEngine.format(1234567.891, ColumnFormat.NUMBER)).isEqualTo("1,234,567.891");
        assertThat(ReportEngine.format("12.5", ColumnFormat.CURRENCY)).isEqualTo("12.50");
        assertThat(ReportEngine.format("2024-01-05T10:00:00Z", ColumnFormat.DATE)).isEqualTo("2024-01-05");
        assertThat(ReportEngine.format(null, ColumnFormat.TEXT)).isEmpty();
        assertThat(ReportEngine.format("abc", ColumnFormat.NUMBER)).isEqualTo("abc");
    }

    @Test
    void queryResultAcceptsListOfListsAndListOfMaps() {
        QueryResult lists = QueryResult.fromRaw(Map.of(
                "columns", List.of(Map.of("name", "id"), "title"),
                "rows", List.of(List.of(1, "a"), List.of(2, "b")),
                "rowCount", 2, "durationMs", 12));
        assertThat(lists.columns()).containsExactly("id", "title");
        assertThat(lists.rows().get(1)).containsEntry("id", 2).containsEntry("title", "b");
        assertThat(lists.durationMs()).isEqualTo(12);

        QueryResult maps = QueryResult.fromRaw(Map.of("rows", List.of(Map.of("x", 1))));
        assertThat(maps.columns()).containsExactly("x");
        assertThat(QueryResult.fromRaw(null).rows()).isEmpty();
    }
}
