package com.mdtl.appforge.designer.mapper;

import com.mdtl.appforge.designer.dto.response.CustomComponentResponse;
import com.mdtl.appforge.designer.dto.response.DesignPageResponse;
import com.mdtl.appforge.designer.entity.CustomComponentEntity;
import com.mdtl.appforge.designer.dto.response.FormResponse;
import com.mdtl.appforge.designer.dto.response.PageVersionResponse;
import com.mdtl.appforge.designer.entity.FormEntity;
import com.mdtl.appforge.designer.entity.PageEntity;
import com.mdtl.appforge.designer.entity.PageVersionEntity;
import com.mdtl.appforge.designer.entity.SiteEntity;
import com.mdtl.appforge.designer.dto.response.SiteResponse;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Entity <-> DTO mapping; JSON columns are stored as text and exposed as JSON nodes. */
@Component
public class DesignerMapper {

    private final JsonMapper jsonMapper;

    public DesignerMapper(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public String write(JsonNode node) {
        return node == null || node.isNull() ? null : jsonMapper.writeValueAsString(node);
    }

    public JsonNode read(String json) {
        return json == null || json.isBlank() ? null : jsonMapper.readTree(json);
    }

    public JsonNode toTree(Object value) {
        return value == null ? null : jsonMapper.valueToTree(value);
    }

    public SiteResponse toResponse(SiteEntity e) {
        return new SiteResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getSiteName(),
                read(e.getThemeJson()), read(e.getHeaderJson()), read(e.getFooterJson()), read(e.getMenusJson()),
                e.getFaviconUrl(), e.getLogoUrl(), read(e.getSeoDefaultsJson()), e.getCustomDomain(),
                e.getPublishedAt(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }

    public JsonNode emptyLayout() {
        return jsonMapper.createObjectNode().put("id", "root").put("type", "container")
                .set("children", jsonMapper.createArrayNode());
    }

    public DesignPageResponse toResponse(PageEntity e) {
        return new DesignPageResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(), e.getSlug(),
                e.getRoutePath(), e.getSortOrder(), e.isHome(), read(e.getLayoutJson()), e.getStyles(),
                read(e.getSettingsJson()), e.getCurrentVersion(), e.getCreatedBy(), e.getCreatedAt(),
                e.getUpdatedBy(), e.getUpdatedAt(), read(e.getSeoJson()), e.getPageType(), e.getCollectionKey(),
                e.getUrlPattern());
    }

    public PageVersionResponse toSummary(PageVersionEntity v) {
        return new PageVersionResponse(v.getId(), v.getPageId(), v.getVersionNumber(), v.getComment(),
                v.getCreatedBy(), v.getCreatedAt(), null, null, null);
    }

    public PageVersionResponse toDetail(PageVersionEntity v) {
        return new PageVersionResponse(v.getId(), v.getPageId(), v.getVersionNumber(), v.getComment(),
                v.getCreatedBy(), v.getCreatedAt(), read(v.getLayoutJson()), v.getStyles(),
                read(v.getSettingsJson()));
    }

    public CustomComponentResponse toResponse(CustomComponentEntity e) {
        return new CustomComponentResponse(e.getId(), e.getTenantId(), e.getName(), e.getType(),
                read(e.getDefinition()), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedAt());
    }

    public FormResponse toResponse(FormEntity e) {
        return new FormResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(), e.getDisplay(),
                read(e.getSchemaJson()), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }
}
