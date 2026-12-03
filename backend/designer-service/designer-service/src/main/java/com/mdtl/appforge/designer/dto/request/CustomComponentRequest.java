package com.mdtl.appforge.designer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

/** Body of create and update of a custom component. */
public record CustomComponentRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 100) String type,
        @NotNull JsonNode definition) {
}
