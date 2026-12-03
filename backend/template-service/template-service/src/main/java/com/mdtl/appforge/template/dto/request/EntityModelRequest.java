package com.mdtl.appforge.template.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** tableName is optional; it defaults to the snake_case entity name. */
public record EntityModelRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 64) String name,
        @Size(max = 128) String tableName,
        @Size(max = 1000) String description,
        @Size(max = 200) List<@Valid @NotNull FieldDefinition> fields,
        @Size(max = 50) List<@Valid @NotNull RelationDefinition> relations) {
}
