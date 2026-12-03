package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.entity.CollectionEntity;
import com.mdtl.appforge.runtime.exception.DuplicateResourceException;
import com.mdtl.appforge.runtime.exception.RecordValidationException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.mapper.CmsMapper;
import com.mdtl.appforge.runtime.repository.CollectionRepository;
import com.mdtl.appforge.runtime.security.CurrentUser;
import com.mdtl.appforge.runtime.service.CollectionService;
import com.mdtl.appforge.runtime.validation.KeyValidator;
import com.mdtl.appforge.runtime.validation.RecordDataValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class CollectionServiceImpl implements CollectionService {

    private final CollectionRepository repository;
    private final CmsMapper mapper;
    private final CurrentUser currentUser;

    public CollectionServiceImpl(CollectionRepository repository, CmsMapper mapper, CurrentUser currentUser) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CollectionResponse> list(String tenantId, Long appId) {
        return repository.findByTenantIdAndAppIdOrderByKeyAsc(tenantId, appId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CollectionResponse get(String tenantId, Long appId, String key) {
        return mapper.toResponse(findEntity(tenantId, appId, key));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CollectionResponse> find(String tenantId, Long appId, String key) {
        return repository.findByTenantIdAndAppIdAndKey(tenantId, appId, key).map(mapper::toResponse);
    }

    @Override
    public CollectionResponse create(String tenantId, Long appId, CollectionRequest r) {
        if (!StringUtils.hasText(r.key())) {
            throw new RecordValidationException("Collection schema is invalid", Map.of("key", "is required"));
        }
        KeyValidator.require(r.key(), "collection key");
        RecordDataValidator.requireValidSchema(r);
        if (repository.existsByTenantIdAndAppIdAndKey(tenantId, appId, r.key())) {
            throw new DuplicateResourceException("A collection with key '" + r.key() + "' already exists");
        }
        CollectionEntity e = new CollectionEntity();
        e.setTenantId(tenantId);
        e.setAppId(appId);
        e.setKey(r.key());
        e.setCreatedBy(currentUser.id());
        apply(e, r);
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public CollectionResponse update(String tenantId, Long appId, String key, CollectionRequest r) {
        RecordDataValidator.requireValidSchema(r);
        CollectionEntity e = findEntity(tenantId, appId, key);
        apply(e, r);
        return mapper.toResponse(repository.saveAndFlush(e));
    }

    @Override
    public void delete(String tenantId, Long appId, String key) {
        repository.delete(findEntity(tenantId, appId, key));
    }

    private void apply(CollectionEntity e, CollectionRequest r) {
        e.setName(r.name().trim());
        e.setFieldsJson(mapper.toJson(mapper.toFieldDefs(r.fields())));
        e.setPermissionsJson(mapper.toJson(mapper.toPermissions(r.permissions())));
        e.setSlugField(StringUtils.hasText(r.slugField()) ? r.slugField() : null);
        e.setUpdatedBy(currentUser.id());
    }

    private CollectionEntity findEntity(String tenantId, Long appId, String key) {
        return repository.findByTenantIdAndAppIdAndKey(tenantId, appId, key)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", key));
    }
}
