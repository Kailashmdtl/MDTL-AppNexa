package com.mdtl.appforge.template.dto.request;

import com.mdtl.appforge.template.constants.FieldType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * One field of an entity model. min/max apply to numbers, minLength/maxLength/pattern to text.
 * For ENUM, enumName is the Java enum type (defaults to the capitalised field name) and enumValues its constants.
 */
public record FieldDefinition(
        @NotBlank @Size(max = 64) String name,
        @NotNull FieldType type,
        @Size(max = 64) String enumName,
        List<String> enumValues,
        boolean required,
        boolean unique,
        BigDecimal min,
        BigDecimal max,
        Integer minLength,
        Integer maxLength,
        @Size(max = 500) String pattern) {

    public static FieldDefinition of(String name, FieldType type) {
        return new FieldDefinition(name, type, null, null, false, false, null, null, null, null, null);
    }

    public FieldDefinition withRequired(boolean value) {
        return new FieldDefinition(name, type, enumName, enumValues, value, unique, min, max, minLength, maxLength,
                pattern);
    }
}
