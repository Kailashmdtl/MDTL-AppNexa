package com.mdtl.appforge.reporting.dto.request;

import jakarta.validation.Valid;

import java.util.List;

/** Grid layout (default 12 columns) with its widgets; stored as JSON. */
public record DashboardLayout(Integer columns, List<@Valid WidgetConfig> widgets) {

    public List<WidgetConfig> widgetsOrEmpty() {
        return widgets == null ? List.of() : widgets;
    }
}
