package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.dto.request.DeployRequest;
import com.mdtl.appforge.runtime.client.ApplicationClient;
import com.mdtl.appforge.runtime.client.DesignerClient;
import com.mdtl.appforge.runtime.dto.response.DeploymentResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.exception.BusinessRuleException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.repository.DeploymentRepository;
import com.mdtl.appforge.runtime.security.CurrentUser;
import com.mdtl.appforge.runtime.service.CollectionService;
import com.mdtl.appforge.runtime.service.DeploymentService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;

@Service
@Transactional
public class DeploymentServiceImpl implements DeploymentService {

    private final DeploymentRepository repository;
    private final ApplicationClient applicationClient;
    private final DesignerClient designerClient;
    private final RuntimeMapper mapper;
    private final CurrentUser currentUser;
    private final CollectionService collectionService;

    public DeploymentServiceImpl(DeploymentRepository repository, ApplicationClient applicationClient,
                                 DesignerClient designerClient, RuntimeMapper mapper, CurrentUser currentUser,
                                 CollectionService collectionService) {
        this.collectionService = collectionService;
        this.repository = repository;
        this.applicationClient = applicationClient;
        this.designerClient = designerClient;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    public DeploymentResponse deploy(String tenantId, Long applicationId, DeployRequest request) {
        JsonNode app = applicationClient.getApplication(tenantId, applicationId);
        if (app == null) {
            throw new ResourceNotFoundException("Application", applicationId);
        }
        String status = app.path("status").asString("");
        if (!"PUBLISHED".equals(status)) {
            throw new BusinessRuleException("Only a PUBLISHED application can be deployed (status is "
                    + (status.isEmpty() ? "unknown" : status) + ")");
        }
        String slug = app.path("slug").asString("");
        if (slug.isEmpty()) {
            throw new BusinessRuleException("Application " + applicationId + " has no slug");
        }
        JsonNode pages = designerClient.listPages(tenantId, applicationId);
        JsonNode site = designerClient.getSite(tenantId, applicationId);
        JsonNode collections = mapper.toTree(collectionService.list(tenantId, applicationId));
        int version = repository.maxVersion(tenantId, applicationId) + 1;

        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();
        snapshot.put("deploymentVersion", version);
        snapshot.put("capturedAt", Instant.now().toString());
        snapshot.set("application", app);
        snapshot.set("pages", pages);
        snapshot.set("site", site == null ? JsonNodeFactory.instance.objectNode() : site);
        snapshot.set("collections", collections);
        snapshot.set("forms", formsUsedBy(tenantId, pages));

        DeploymentEntity e = new DeploymentEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(applicationId);
        e.setAppSlug(slug);
        e.setVersion(version);
        e.setAppVersion(app.path("currentVersion").isNumber() ? app.path("currentVersion").asInt() : null);
        e.setSnapshot(mapper.toJson(snapshot));
        if (request != null) {
            e.setName(StringUtils.hasText(request.name()) ? request.name().trim() : null);
            e.setNotes(StringUtils.hasText(request.notes()) ? request.notes().trim() : null);
            if (request.environment() != null) {
                e.setEnvironment(request.environment());
            }
        }
        e.setDeployedBy(currentUser.id());
        e.setActive(true);
        repository.deactivateAll(tenantId, applicationId);
        return mapper.toResponse(repository.save(e), true);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DeploymentResponse> list(String tenantId, Long applicationId, Pageable pageable) {
        return PageResponse.of(repository.findByTenantIdAndApplicationId(tenantId, applicationId, pageable),
                d -> mapper.toResponse(d, false));
    }

    @Override
    @Transactional(readOnly = true)
    public DeploymentResponse get(String tenantId, Long applicationId, Long deploymentId) {
        return mapper.toResponse(find(tenantId, applicationId, deploymentId), true);
    }

    @Override
    @Transactional(readOnly = true)
    public DeploymentResponse getActiveBySlug(String tenantId, String slug) {
        return repository.findFirstByTenantIdAndAppSlugAndActiveTrueOrderByVersionDesc(tenantId, slug)
                .map(d -> mapper.toResponse(d, true))
                .orElseThrow(() -> new ResourceNotFoundException("Active deployment for app", slug));
    }

    @Override
    public DeploymentResponse rollback(String tenantId, Long applicationId, Long deploymentId) {
        find(tenantId, applicationId, deploymentId);
        repository.deactivateAll(tenantId, applicationId);
        DeploymentEntity target = find(tenantId, applicationId, deploymentId);
        target.setActive(true);
        return mapper.toResponse(repository.save(target), true);
    }

    /** Forms referenced by form widgets (props.formId) of the pages, fetched from designer-service. */
    private JsonNode formsUsedBy(String tenantId, JsonNode pages) {
        java.util.Set<Long> ids = new java.util.LinkedHashSet<>();
        for (JsonNode page : pages) {
            collectFormIds(page.get("layout"), ids, 0);
        }
        tools.jackson.databind.node.ArrayNode forms = JsonNodeFactory.instance.arrayNode();
        for (Long id : ids) {
            JsonNode form = designerClient.getForm(tenantId, id);
            if (form != null) {
                forms.add(form);
            }
        }
        return forms;
    }

    private static void collectFormIds(JsonNode node, java.util.Set<Long> ids, int depth) {
        if (node == null || !node.isObject() || depth > 50) {
            return;
        }
        JsonNode formId = node.path("props").get("formId");
        if (formId != null && (formId.isIntegralNumber() || (formId.isString() && formId.asString().matches("[0-9]{1,18}")))) {
            ids.add(formId.isIntegralNumber() ? formId.asLong() : Long.valueOf(formId.asString()));
        }
        for (JsonNode child : node.path("children")) {
            collectFormIds(child, ids, depth + 1);
        }
    }

    private DeploymentEntity find(String tenantId, Long applicationId, Long deploymentId) {
        return repository.findByIdAndTenantIdAndApplicationId(deploymentId, tenantId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Deployment", deploymentId));
    }
}
