package com.mdtl.appforge.template.mapper;

import com.mdtl.appforge.template.dto.request.TemplateRequest;
import com.mdtl.appforge.template.dto.response.TemplateResponse;
import com.mdtl.appforge.template.entity.TemplateEntity;
import com.mdtl.appforge.template.service.impl.Placeholders;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Component
public class TemplateMapper {

    public TemplateEntity toEntity(TemplateRequest r) {
        TemplateEntity e = new TemplateEntity();
        update(e, r);
        return e;
    }

    public void update(TemplateEntity e, TemplateRequest r) {
        e.setCategory(r.category());
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setThumbnailUrl(r.thumbnailUrl());
        e.setContent(JsonSupport.write(r.content()));
        e.setTags(joinTags(r.tags()));
    }

    public TemplateResponse toResponse(TemplateEntity e) {
        JsonNode content = JsonSupport.tryReadTree(e.getContent());
        return new TemplateResponse(e.getId(), e.getTenantId(), e.getCategory(), e.getName(), e.getDescription(),
                e.getThumbnailUrl(), content, splitTags(e.getTags()), Placeholders.find(e.getContent()),
                e.isBuiltIn(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }

    static String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        return String.join(",", tags.stream().map(t -> t.trim().toLowerCase(Locale.ROOT)).distinct().toList());
    }

    static List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
