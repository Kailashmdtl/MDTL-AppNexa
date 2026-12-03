package com.mdtl.appforge.reporting.dto.request;

import java.util.List;

/** Everything that shapes a report's output; stored as one JSON column. */
public record ReportDefinition(List<ColumnConfig> columns, List<FilterConfig> filters, List<SortConfig> sort,
                               GroupingConfig grouping) {

    public static ReportDefinition empty() {
        return new ReportDefinition(List.of(), List.of(), List.of(), null);
    }

    public List<ColumnConfig> columnsOrEmpty() {
        return columns == null ? List.of() : columns;
    }

    public List<FilterConfig> filtersOrEmpty() {
        return filters == null ? List.of() : filters;
    }

    public List<SortConfig> sortOrEmpty() {
        return sort == null ? List.of() : sort;
    }
}
