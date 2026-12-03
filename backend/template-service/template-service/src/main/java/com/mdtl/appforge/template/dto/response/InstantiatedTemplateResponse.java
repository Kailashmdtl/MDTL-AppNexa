package com.mdtl.appforge.template.dto.response;

import com.mdtl.appforge.template.constants.TemplateCategory;
import tools.jackson.databind.JsonNode;

import java.util.List;

/** Template content with placeholders replaced; placeholders without a value are listed in unresolved. */
public record InstantiatedTemplateResponse(
        Long templateId,
        String name,
        TemplateCategory category,
        JsonNode content,
        List<String> unresolved) {
}
