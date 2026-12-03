package com.mdtl.appforge.designer.dto.request;

import com.mdtl.appforge.designer.constants.FormDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record CreateFormRequest(
        @NotNull @Positive Long applicationId,
        @NotBlank @Size(max = 150) String name,
        FormDisplay display,
        @NotNull JsonNode schema) {
}
