package com.mdtl.appforge.reporting.dto.request;

import jakarta.validation.Valid;

import java.util.List;

/** Group rows by the given fields and compute aggregates per group and for the grand total. */
public record GroupingConfig(List<String> groupBy, List<@Valid AggregateConfig> aggregates) {

    public List<String> groupByOrEmpty() {
        return groupBy == null ? List.of() : groupBy;
    }

    public List<AggregateConfig> aggregatesOrEmpty() {
        return aggregates == null ? List.of() : aggregates;
    }
}
