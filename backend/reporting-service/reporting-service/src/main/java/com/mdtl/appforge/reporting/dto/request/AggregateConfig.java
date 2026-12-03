package com.mdtl.appforge.reporting.dto.request;

import com.mdtl.appforge.reporting.constants.AggregateFunction;
import jakarta.validation.constraints.NotNull;

import java.util.Locale;

/** e.g. {"field":"amount","function":"SUM","alias":"total"}; field may be null for COUNT. */
public record AggregateConfig(String field, @NotNull AggregateFunction function, String alias) {

    /** Key used in group/total maps: alias, or e.g. "sum_amount" / "count". */
    public String key() {
        if (alias != null && !alias.isBlank()) {
            return alias;
        }
        String fn = function.name().toLowerCase(Locale.ROOT);
        return field == null || field.isBlank() ? fn : fn + "_" + field;
    }
}
