package com.mdtl.appforge.application.mapper;

import com.mdtl.appforge.application.constants.AppEnvironment;
import com.mdtl.appforge.application.dto.request.CreateApplicationRequest;
import com.mdtl.appforge.application.dto.request.UpdateApplicationRequest;
import com.mdtl.appforge.application.dto.response.ApplicationResponse;
import com.mdtl.appforge.application.entity.ApplicationEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ApplicationMapper {

    public static final String DEFAULT_CATEGORY = "Custom";
    public static final String DEFAULT_FOLDER = "My applications";

    public ApplicationEntity toEntity(CreateApplicationRequest r) {
        ApplicationEntity e = new ApplicationEntity();
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setIcon(r.icon());
        e.setThemeColor(r.themeColor());
        e.setOwnerId(r.ownerId());
        e.setCategory(StringUtils.hasText(r.category()) ? r.category().trim() : DEFAULT_CATEGORY);
        e.setTargetUsers(r.targetUsers());
        e.setEnvironment(r.environment() != null ? r.environment() : AppEnvironment.DEVELOPMENT);
        e.setFolder(StringUtils.hasText(r.folder()) ? r.folder().trim() : DEFAULT_FOLDER);
        e.setBrand(r.brand());
        e.setRequirements(r.requirements());
        e.setTemplate(r.template());
        return e;
    }

    /** Copies the request onto the entity; the optional detail fields are only changed when not null. */
    public void update(ApplicationEntity e, UpdateApplicationRequest r) {
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setIcon(r.icon());
        e.setThemeColor(r.themeColor());
        if (r.ownerId() != null) {
            e.setOwnerId(r.ownerId());
        }
        if (StringUtils.hasText(r.category())) {
            e.setCategory(r.category().trim());
        }
        if (r.targetUsers() != null) {
            e.setTargetUsers(r.targetUsers());
        }
        if (r.environment() != null) {
            e.setEnvironment(r.environment());
        }
        if (StringUtils.hasText(r.folder())) {
            e.setFolder(r.folder().trim());
        }
        if (r.brand() != null) {
            e.setBrand(r.brand());
        }
        if (r.requirements() != null) {
            e.setRequirements(r.requirements());
        }
        if (r.template() != null) {
            e.setTemplate(r.template());
        }
    }

    public ApplicationResponse toResponse(ApplicationEntity e) {
        return new ApplicationResponse(e.getId(), e.getTenantId(), e.getName(), e.getSlug(), e.getDescription(),
                e.getIcon(), e.getThemeColor(), e.getOwnerId(), e.getStatus(), e.getCurrentVersion(),
                e.getPublishedAt(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt(),
                e.getCategory(), e.getTargetUsers(), e.getEnvironment(), e.getFolder(), e.getBrand(),
                e.getRequirements(), e.getTemplate());
    }
}
