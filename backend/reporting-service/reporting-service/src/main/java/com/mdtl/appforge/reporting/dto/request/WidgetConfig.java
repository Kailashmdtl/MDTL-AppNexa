package com.mdtl.appforge.reporting.dto.request;

import com.mdtl.appforge.reporting.constants.AggregateFunction;
import com.mdtl.appforge.reporting.constants.WidgetType;
import com.mdtl.appforge.reporting.validation.ValidWidget;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/**
 * One dashboard widget placed on the grid (x, y, w, h). Data comes from a report (reportId) or a raw query (queryId).
 * KPI: aggregate of valueField. BAR/LINE/PIE: labelField + valueFields aggregated per label. TABLE: rows.
 */
@ValidWidget
public record WidgetConfig(
        @NotBlank @Size(max = 64) String id,
        @NotNull WidgetType type,
        @Size(max = 150) String title,
        Integer x, Integer y, Integer w, Integer h,
        Long reportId,
        Long queryId,
        Map<String, Object> params,
        String labelField,
        String valueField,
        List<String> valueFields,
        AggregateFunction aggregate,
        Integer limit,
        Map<String, Object> options) {

    public List<String> seriesFields() {
        if (valueFields != null && !valueFields.isEmpty()) {
            return valueFields;
        }
        return valueField == null ? List.of() : List.of(valueField);
    }

    public AggregateFunction aggregateOr(AggregateFunction fallback) {
        return aggregate == null ? fallback : aggregate;
    }
}
