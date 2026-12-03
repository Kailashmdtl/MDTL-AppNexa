package com.mdtl.appforge.reporting.dto.request;

import com.mdtl.appforge.reporting.constants.ColumnFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** One output column: source field, display label, format, visibility and display order. */
public record ColumnConfig(
        @NotBlank @Size(max = 128) String field,
        @Size(max = 150) String label,
        ColumnFormat format,
        Boolean visible,
        Integer order) {

    public String labelOrField() {
        return label == null || label.isBlank() ? field : label;
    }

    public ColumnFormat formatOrText() {
        return format == null ? ColumnFormat.TEXT : format;
    }

    public boolean shown() {
        return visible == null || visible;
    }

    public int orderOrMax() {
        return order == null ? Integer.MAX_VALUE : order;
    }
}
