package com.mdtl.appforge.designer.service.impl;

import com.mdtl.appforge.designer.constants.SectionTemplates;
import com.mdtl.appforge.designer.constants.ThemePresets;
import com.mdtl.appforge.designer.dto.request.SiteRequest;
import com.mdtl.appforge.designer.dto.response.SiteResponse;
import com.mdtl.appforge.designer.entity.SiteEntity;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.SiteRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.SiteService;
import com.mdtl.appforge.designer.validation.LayoutValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class SiteServiceImpl implements SiteService {

    static final String DEFAULT_NAME = "My site";

    private final SiteRepository repository;
    private final DesignerMapper mapper;
    private final LayoutValidator layoutValidator;
    private final CurrentUser currentUser;
    private final ApplicationGuard applicationGuard;

    public SiteServiceImpl(SiteRepository repository, DesignerMapper mapper, LayoutValidator layoutValidator,
                           CurrentUser currentUser, ApplicationGuard applicationGuard) {
        this.repository = repository;
        this.mapper = mapper;
        this.layoutValidator = layoutValidator;
        this.currentUser = currentUser;
        this.applicationGuard = applicationGuard;
    }

    @Override
    public SiteResponse getOrCreate(String tenantId, Long applicationId) {
        return mapper.toResponse(findOrCreate(tenantId, applicationId));
    }

    @Override
    public SiteResponse update(String tenantId, Long applicationId, SiteRequest r) {
        validate(r);
        SiteEntity e = findOrCreate(tenantId, applicationId);
        if (r.siteName() != null && !r.siteName().isBlank()) {
            e.setSiteName(r.siteName().trim());
        }
        if (r.theme() != null) {
            e.setThemeJson(mapper.write(r.theme()));
        }
        if (r.header() != null) {
            e.setHeaderJson(mapper.write(r.header()));
        }
        if (r.footer() != null) {
            e.setFooterJson(mapper.write(r.footer()));
        }
        if (r.menus() != null) {
            e.setMenusJson(mapper.write(r.menus()));
        }
        if (r.seoDefaults() != null) {
            e.setSeoDefaultsJson(mapper.write(r.seoDefaults()));
        }
        if (r.faviconUrl() != null) {
            e.setFaviconUrl(blankToNull(r.faviconUrl()));
        }
        if (r.logoUrl() != null) {
            e.setLogoUrl(blankToNull(r.logoUrl()));
        }
        if (r.customDomain() != null) {
            e.setCustomDomain(blankToNull(r.customDomain()) == null ? null : r.customDomain().trim().toLowerCase());
        }
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    private SiteEntity findOrCreate(String tenantId, Long applicationId) {
        return repository.findByTenantIdAndApplicationId(tenantId, applicationId)
                .orElseGet(() -> repository.save(defaults(tenantId, applicationId)));
    }

    private SiteEntity defaults(String tenantId, Long applicationId) {
        applicationGuard.check(tenantId, applicationId);
        SiteEntity e = new SiteEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(applicationId);
        e.setSiteName(DEFAULT_NAME);
        e.setThemeJson(mapper.write(mapper.toTree(ThemePresets.defaultPreset().theme())));
        e.setHeaderJson(mapper.write(mapper.toTree(SectionTemplates.headerTree())));
        e.setFooterJson(mapper.write(mapper.toTree(SectionTemplates.footerTree("site-footer"))));
        e.setMenusJson(mapper.write(mapper.toTree(List.of(Map.of("id", "main", "label", "Main menu",
                "items", List.of())))));
        Map<String, Object> seo = new LinkedHashMap<>();
        seo.put("titleTemplate", "%s | " + DEFAULT_NAME);
        seo.put("description", "");
        seo.put("ogImage", "");
        seo.put("robotsIndex", true);
        e.setSeoDefaultsJson(mapper.write(mapper.toTree(seo)));
        e.setCreatedBy(currentUser.id());
        e.setUpdatedBy(currentUser.id());
        return e;
    }

    private void validate(SiteRequest r) {
        Map<String, String> errors = new LinkedHashMap<>();
        objectOrNull(r.theme(), "theme", errors);
        objectOrNull(r.seoDefaults(), "seoDefaults", errors);
        for (String part : new String[]{"header", "footer"}) {
            JsonNode tree = "header".equals(part) ? r.header() : r.footer();
            if (tree != null && !tree.isNull()) {
                try {
                    layoutValidator.validate(tree);
                } catch (InvalidDesignException ex) {
                    ex.getFieldErrors().forEach((k, v) -> errors.putIfAbsent(part + k.substring("layout".length()), v));
                }
            }
        }
        JsonNode menus = r.menus();
        if (menus != null && !menus.isNull()) {
            if (!menus.isArray()) {
                errors.put("menus", "must be an array");
            } else {
                for (int i = 0; i < menus.size(); i++) {
                    JsonNode m = menus.get(i);
                    if (!m.isObject() || !m.path("id").isString() || m.path("id").asString().isBlank()) {
                        errors.putIfAbsent("menus[" + i + "].id", "is required");
                    }
                    JsonNode items = m.get("items");
                    if (items != null && !items.isNull() && !items.isArray()) {
                        errors.putIfAbsent("menus[" + i + "].items", "must be an array");
                    }
                }
            }
        }
        for (String[] url : new String[][]{{"faviconUrl", r.faviconUrl()}, {"logoUrl", r.logoUrl()}}) {
            if (url[1] != null && !url[1].isBlank() && !PageHtmlExporter.isSafeUrl(url[1])) {
                errors.put(url[0], "must be an http(s) or relative URL");
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidDesignException("Site settings are invalid", errors);
        }
    }

    private static void objectOrNull(JsonNode node, String field, Map<String, String> errors) {
        if (node != null && !node.isNull() && !node.isObject()) {
            errors.put(field, "must be an object");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
