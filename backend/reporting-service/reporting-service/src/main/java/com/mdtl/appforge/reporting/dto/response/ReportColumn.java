package com.mdtl.appforge.reporting.dto.response;

import com.mdtl.appforge.reporting.constants.ColumnFormat;

/** A visible output column, in display order. */
public record ReportColumn(String field, String label, ColumnFormat format) {
}
