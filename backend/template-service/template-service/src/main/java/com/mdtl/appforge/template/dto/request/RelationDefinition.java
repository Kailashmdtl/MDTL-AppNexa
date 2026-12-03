package com.mdtl.appforge.template.dto.request;

import com.mdtl.appforge.template.constants.RelationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A relation owned by the entity that declares it. name is the Java property (e.g. "department"),
 * targetEntity the other entity name (e.g. "Department").
 */
public record RelationDefinition(
        @NotBlank @Size(max = 64) String name,
        @NotNull RelationType type,
        @NotBlank @Size(max = 64) String targetEntity,
        boolean required) {
}
