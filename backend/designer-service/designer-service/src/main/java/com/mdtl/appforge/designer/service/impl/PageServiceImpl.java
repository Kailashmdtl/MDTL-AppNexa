package com.mdtl.appforge.designer.service.impl;

import com.mdtl.appforge.designer.dto.request.CreatePageRequest;
import com.mdtl.appforge.designer.dto.request.UpdatePageRequest;
import com.mdtl.appforge.designer.dto.response.DesignPageResponse;
import com.mdtl.appforge.designer.dto.response.PageExportResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.dto.response.PageVersionResponse;
import com.mdtl.appforge.designer.entity.PageEntity;
import com.mdtl.appforge.designer.entity.PageVersionEntity;
import com.mdtl.appforge.designer.exception.DuplicateResourceException;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.exception.ResourceNotFoundException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.PageRepository;
import com.mdtl.appforge.designer.repository.PageVersionRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.PageService;
import com.mdtl.appforge.designer.validation.LayoutValidator;
import com.mdtl.appforge.designer.validation.SlugValidator;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class PageServiceImpl implements PageService {

    private static final String STATIC = "STATIC";

    private final PageRepository repository;
    private final PageVersionRepository versionRepository;
    private final DesignerMapper mapper;
    private final LayoutValidator layoutValidator;
    private final PageHtmlExporter exporter;
    private final CurrentUser currentUser;
    private final ApplicationGuard applicationGuard;

    public PageServiceImpl(PageRepository repository, PageVersionRepository versionRepository, DesignerMapper mapper,
                           LayoutValidator layoutValidator, PageHtmlExporter exporter, CurrentUser currentUser,
                           ApplicationGuard applicationGuard) {
        this.repository = repository;
        this.versionRepository = versionRepository;
        this.mapper = mapper;
        this.layoutValidator = layoutValidator;
        this.exporter = exporter;
        this.currentUser = currentUser;
        this.applicationGuard = applicationGuard;
    }

    @Override
    public DesignPageResponse create(String tenantId, CreatePageRequest r) {
        applicationGuard.check(tenantId, r.applicationId());
        String slug = StringUtils.hasText(r.slug()) ? r.slug() : uniqueSlug(tenantId, r.applicationId(), r.name());
        if (repository.existsByTenantIdAndApplicationIdAndSlug(tenantId, r.applicationId(), slug)) {
            throw new DuplicateResourceException("A page with slug '" + slug + "' already exists in this application");
        }
        JsonNode layout = r.layout() == null || r.layout().isNull() ? mapper.emptyLayout() : r.layout();
        layoutValidator.validate(layout);
        checkSettings(r.settings());

        PageEntity e = new PageEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(r.applicationId());
        e.setName(r.name().trim());
        e.setSlug(slug);
        e.setRoutePath(StringUtils.hasText(r.routePath()) ? r.routePath() : "/" + slug);
        e.setSortOrder(r.sortOrder() == null ? 0 : r.sortOrder());
        e.setHome(Boolean.TRUE.equals(r.home()));
        e.setLayoutJson(mapper.write(layout));
        e.setStyles(r.styles());
        e.setSettingsJson(mapper.write(r.settings()));
        checkSeo(r.seo());
        e.setSeoJson(mapper.write(r.seo()));
        e.setPageType(r.pageType() == null ? STATIC : r.pageType());
        e.setCollectionKey(r.collectionKey());
        e.setUrlPattern(r.urlPattern());
        checkDynamic(e);
        e.setCurrentVersion(1);
        e.setCreatedBy(currentUser.id());
        e.setUpdatedBy(currentUser.id());
        PageEntity saved = repository.save(e);
        snapshot(saved, "Created");
        if (saved.isHome()) {
            repository.clearHome(tenantId, saved.getApplicationId(), saved.getId());
        }
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DesignPageResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DesignPageResponse> listByApplication(String tenantId, Long applicationId) {
        return repository.findByTenantIdAndApplicationIdOrderBySortOrderAscIdAsc(tenantId, applicationId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    public DesignPageResponse update(String tenantId, Long id, UpdatePageRequest r) {
        PageEntity e = find(tenantId, id);
        if (StringUtils.hasText(r.slug()) && !r.slug().equals(e.getSlug())) {
            if (repository.existsByTenantIdAndApplicationIdAndSlugAndIdNot(tenantId, e.getApplicationId(), r.slug(), id)) {
                throw new DuplicateResourceException(
                        "A page with slug '" + r.slug() + "' already exists in this application");
            }
            e.setSlug(r.slug());
        }
        if (r.layout() != null && !r.layout().isNull()) {
            layoutValidator.validate(r.layout());
            e.setLayoutJson(mapper.write(r.layout()));
        }
        if (r.settings() != null) {
            checkSettings(r.settings());
            e.setSettingsJson(mapper.write(r.settings()));
        }
        if (r.styles() != null) {
            e.setStyles(r.styles());
        }
        e.setName(r.name().trim());
        if (StringUtils.hasText(r.routePath())) {
            e.setRoutePath(r.routePath());
        }
        if (r.sortOrder() != null) {
            e.setSortOrder(r.sortOrder());
        }
        if (r.home() != null) {
            e.setHome(r.home());
        }
        if (r.seo() != null) {
            checkSeo(r.seo());
            e.setSeoJson(mapper.write(r.seo()));
        }
        if (r.pageType() != null) {
            e.setPageType(r.pageType());
        }
        if (r.collectionKey() != null) {
            e.setCollectionKey(r.collectionKey().isBlank() ? null : r.collectionKey());
        }
        if (r.urlPattern() != null) {
            e.setUrlPattern(r.urlPattern().isBlank() ? null : r.urlPattern());
        }
        checkDynamic(e);
        if (e.isHome()) {
            repository.clearHome(tenantId, e.getApplicationId(), id);
        }
        e.setCurrentVersion(e.getCurrentVersion() + 1);
        e.setUpdatedBy(currentUser.id());
        PageEntity saved = repository.save(e);
        snapshot(saved, r.comment());
        return mapper.toResponse(saved);
    }

    @Override
    public void delete(String tenantId, Long id) {
        PageEntity e = find(tenantId, id);
        versionRepository.deleteByPageId(e.getId());
        repository.delete(e);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PageVersionResponse> versions(String tenantId, Long pageId, Pageable pageable) {
        find(tenantId, pageId);
        return PageResponse.of(versionRepository.findByPageIdOrderByVersionNumberDesc(pageId, pageable),
                mapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public PageVersionResponse version(String tenantId, Long pageId, int versionNumber) {
        find(tenantId, pageId);
        return mapper.toDetail(findVersion(pageId, versionNumber));
    }

    @Override
    public DesignPageResponse restore(String tenantId, Long pageId, int versionNumber) {
        PageEntity e = find(tenantId, pageId);
        PageVersionEntity v = findVersion(pageId, versionNumber);
        e.setLayoutJson(v.getLayoutJson());
        e.setStyles(v.getStyles());
        e.setSettingsJson(v.getSettingsJson());
        e.setCurrentVersion(e.getCurrentVersion() + 1);
        e.setUpdatedBy(currentUser.id());
        PageEntity saved = repository.save(e);
        snapshot(saved, "Restored from version " + versionNumber);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageExportResponse export(String tenantId, Long id) {
        PageEntity e = find(tenantId, id);
        return exporter.export(mapper.read(e.getLayoutJson()), e.getStyles());
    }

    private void snapshot(PageEntity page, String comment) {
        PageVersionEntity v = new PageVersionEntity();
        v.setPageId(page.getId());
        v.setVersionNumber(page.getCurrentVersion());
        v.setLayoutJson(page.getLayoutJson());
        v.setStyles(page.getStyles());
        v.setSettingsJson(page.getSettingsJson());
        v.setComment(comment);
        v.setCreatedBy(currentUser.id());
        versionRepository.save(v);
    }

    private static void checkSeo(JsonNode seo) {
        if (seo != null && !seo.isNull() && !seo.isObject()) {
            throw new InvalidDesignException("Page SEO must be a JSON object", Map.of("seo", "must be an object"));
        }
    }

    /** Dynamic pages need the CMS collection they render. */
    private static void checkDynamic(PageEntity e) {
        if (!STATIC.equals(e.getPageType()) && !StringUtils.hasText(e.getCollectionKey())) {
            throw new InvalidDesignException("Dynamic pages need a collection",
                    Map.of("collectionKey", "is required for page type " + e.getPageType()));
        }
    }

    private static void checkSettings(JsonNode settings) {
        if (settings != null && !settings.isNull() && !settings.isObject()) {
            throw new InvalidDesignException("Page settings must be a JSON object",
                    Map.of("settings", "must be an object"));
        }
    }

    private PageEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Page", id));
    }

    private PageVersionEntity findVersion(Long pageId, int versionNumber) {
        return versionRepository.findByPageIdAndVersionNumber(pageId, versionNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Page version", versionNumber));
    }

    private String uniqueSlug(String tenantId, Long applicationId, String name) {
        String base = SlugValidator.toSlug(name);
        if (base.length() > 140) {
            base = base.substring(0, 140);
        }
        String slug = base;
        for (int i = 2; repository.existsByTenantIdAndApplicationIdAndSlug(tenantId, applicationId, slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }
}
