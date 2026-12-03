package com.mdtl.appforge.reporting.dto.request;

import jakarta.validation.constraints.NotBlank;

/** direction: ASC (default) or DESC. */
public record SortConfig(@NotBlank String field, String direction) {

    public boolean descending() {
        return "desc".equalsIgnoreCase(direction);
    }
}
