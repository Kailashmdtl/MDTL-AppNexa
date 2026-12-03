package com.mdtl.appforge.template.service.impl;

import com.mdtl.appforge.template.constants.TemplateCategory;
import com.mdtl.appforge.template.dto.request.TemplateRequest;
import com.mdtl.appforge.template.dto.response.InstantiatedTemplateResponse;
import com.mdtl.appforge.template.dto.response.PageResponse;
import com.mdtl.appforge.template.dto.response.TemplateResponse;
import com.mdtl.appforge.template.entity.TemplateEntity;
import com.mdtl.appforge.template.exception.BusinessRuleException;
import com.mdtl.appforge.template.exception.DuplicateResourceException;
import com.mdtl.appforge.template.exception.ResourceNotFoundException;
import com.mdtl.appforge.template.mapper.JsonSupport;
import com.mdtl.appforge.template.mapper.TemplateMapper;
import com.mdtl.appforge.template.repository.TemplateRepository;
import com.mdtl.appforge.template.security.CurrentUser;
import com.mdtl.appforge.template.service.TemplateService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

import java.util.Map;

@Service
@Transactional
public class TemplateServiceImpl implements TemplateService {

    private final TemplateRepository repository;
    private final TemplateMapper mapper;
    private final CurrentUser currentUser;

    public TemplateServiceImpl(TemplateRepository repository, TemplateMapper mapper, CurrentUser currentUser) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    public TemplateResponse create(String tenantId, TemplateRequest request) {
        if (repository.existsByTenantIdAndName(tenantId, request.name().trim())) {
            throw new DuplicateResourceException("A template named '" + request.name().trim() + "' already exists");
        }
        TemplateEntity e = mapper.toEntity(request);
        e.setTenantId(tenantId);
        e.setBuiltIn(false);
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public TemplateResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TemplateResponse> search(String tenantId, TemplateCategory category, Boolean builtIn,
                                                 String search, Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, category, builtIn, term, pageable), mapper::toResponse);
    }

    @Override
    public TemplateResponse update(String tenantId, Long id, TemplateRequest request) {
        TemplateEntity e = findOwned(tenantId, id);
        String name = request.name().trim();
        if (repository.existsByTenantIdAndNameAndIdNot(tenantId, name, id)) {
            throw new DuplicateResourceException("A template named '" + name + "' already exists");
        }
        mapper.update(e, request);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(findOwned(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public InstantiatedTemplateResponse instantiate(String tenantId, Long id, Map<String, String> values) {
        TemplateEntity e = find(tenantId, id);
        String replaced = Placeholders.replace(e.getContent(), values);
        JsonNode content = JsonSupport.tryReadTree(replaced);
        if (content == null) {
            throw new BusinessRuleException("Template content is not valid JSON after replacing placeholders");
        }
        return new InstantiatedTemplateResponse(e.getId(), e.getName(), e.getCategory(), content,
                Placeholders.find(replaced));
    }

    private TemplateEntity find(String tenantId, Long id) {
        return repository.findVisible(id, tenantId).orElseThrow(() -> new ResourceNotFoundException("Template", id));
    }

    private TemplateEntity findOwned(String tenantId, Long id) {
        TemplateEntity e = find(tenantId, id);
        if (e.isBuiltIn()) {
            throw new BusinessRuleException("Built-in templates are read-only; create a copy instead");
        }
        return e;
    }
}
