package com.mdtl.appforge.datasource.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Declared query parameter, referenced as {{name}} in SQL or REST config. */
public record QueryParameter(
        @NotBlank @Pattern(regexp = "^[A-Za-z_][A-Za-z0-9_.]*$", message = "must be an identifier") String name,
        String type,
        Object defaultValue,
        boolean required) {
}
