package com.mdtl.appforge.template.dto.request;

import com.mdtl.appforge.template.constants.TemplateCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import java.util.List;

/** Create / update a tenant template. content is any JSON value and may contain {{placeholder}} tokens. */
public record TemplateRequest(
        @NotNull TemplateCategory category,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @Size(max = 500) String thumbnailUrl,
        @NotNull JsonNode content,
        @Size(max = 20) List<@NotBlank @Size(max = 40) String> tags) {
}
