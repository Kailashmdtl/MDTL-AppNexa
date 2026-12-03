package com.mdtl.appforge.designer.dto.request;

import com.mdtl.appforge.designer.constants.FormDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record UpdateFormRequest(
        @NotBlank @Size(max = 150) String name,
        FormDisplay display,
        @NotNull JsonNode schema) {
}
