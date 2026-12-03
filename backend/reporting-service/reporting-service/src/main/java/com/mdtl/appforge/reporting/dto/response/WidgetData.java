package com.mdtl.appforge.reporting.dto.response;

import com.mdtl.appforge.reporting.constants.WidgetType;

import java.util.List;
import java.util.Map;

/**
 * Data for one widget. KPI: value. BAR/LINE/PIE: labels + series. TABLE: columns + rows.
 * error is set (and data empty) when this widget failed; other widgets are unaffected.
 */
public record WidgetData(
        String widgetId,
        WidgetType type,
        String title,
        Double value,
        List<String> labels,
        List<ChartSeries> series,
        List<ReportColumn> columns,
        List<Map<String, String>> rows,
        String error) {

    public static WidgetData failed(String id, WidgetType type, String title, String error) {
        return new WidgetData(id, type, title, null, List.of(), List.of(), List.of(), List.of(), error);
    }
}
