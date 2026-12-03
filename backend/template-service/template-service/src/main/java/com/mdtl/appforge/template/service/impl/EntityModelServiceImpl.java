package com.mdtl.appforge.template.service.impl;

import com.mdtl.appforge.template.dto.request.EntityModelRequest;
import com.mdtl.appforge.template.dto.response.EntityModelResponse;
import com.mdtl.appforge.template.entity.EntityModelEntity;
import com.mdtl.appforge.template.exception.DuplicateResourceException;
import com.mdtl.appforge.template.exception.InvalidModelException;
import com.mdtl.appforge.template.exception.ResourceNotFoundException;
import com.mdtl.appforge.template.mapper.EntityModelMapper;
import com.mdtl.appforge.template.repository.EntityModelRepository;
import com.mdtl.appforge.template.security.CurrentUser;
import com.mdtl.appforge.template.service.EntityModelService;
import com.mdtl.appforge.template.service.generator.EntityModel;
import com.mdtl.appforge.template.service.jdl.JdlParser;
import com.mdtl.appforge.template.validation.EntityModelValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class EntityModelServiceImpl implements EntityModelService {

    private final EntityModelRepository repository;
    private final EntityModelMapper mapper;
    private final CurrentUser currentUser;

    public EntityModelServiceImpl(EntityModelRepository repository, EntityModelMapper mapper,
                                  CurrentUser currentUser) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    public EntityModelResponse create(String tenantId, EntityModelRequest request) {
        EntityModel m = validated(mapper.toModel(request));
        checkUnique(tenantId, request.applicationId(), m, null);
        return mapper.toResponse(repository.save(newEntity(tenantId, request.applicationId(), m)));
    }

    @Override
    @Transactional(readOnly = true)
    public EntityModelResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EntityModelResponse> listByApplication(String tenantId, Long applicationId) {
        return repository.findByTenantIdAndApplicationIdOrderByNameAsc(tenantId, applicationId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    public EntityModelResponse update(String tenantId, Long id, EntityModelRequest request) {
        EntityModelEntity e = find(tenantId, id);
        EntityModel m = validated(mapper.toModel(request));
        checkUnique(tenantId, e.getApplicationId(), m, id);
        mapper.apply(e, m);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(find(tenantId, id));
    }

    @Override
    public List<EntityModelResponse> importJdl(String tenantId, Long applicationId, String jdl) {
        List<EntityModel> parsed = JdlParser.parse(jdl);
        List<EntityModel> all = new ArrayList<>(modelsOf(tenantId, applicationId));
        all.addAll(parsed);
        List<String> errors = EntityModelValidator.validateAll(all);
        if (!errors.isEmpty()) {
            throw new InvalidModelException(errors);
        }
        List<EntityModelResponse> created = new ArrayList<>();
        for (EntityModel m : parsed) {
            created.add(mapper.toResponse(repository.save(newEntity(tenantId, applicationId, m))));
        }
        return created;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EntityModel> modelsOf(String tenantId, Long applicationId) {
        return repository.findByTenantIdAndApplicationIdOrderByNameAsc(tenantId, applicationId).stream()
                .map(mapper::toModel).toList();
    }

    private EntityModelEntity newEntity(String tenantId, Long applicationId, EntityModel m) {
        EntityModelEntity e = new EntityModelEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(applicationId);
        e.setCreatedBy(currentUser.id());
        mapper.apply(e, m);
        return e;
    }

    private static EntityModel validated(EntityModel m) {
        List<String> errors = EntityModelValidator.validate(m);
        if (!errors.isEmpty()) {
            throw new InvalidModelException(errors);
        }
        return m;
    }

    private void checkUnique(String tenantId, Long applicationId, EntityModel m, Long id) {
        boolean nameTaken = id == null
                ? repository.existsByTenantIdAndApplicationIdAndNameIgnoreCase(tenantId, applicationId, m.name())
                : repository.existsByTenantIdAndApplicationIdAndNameIgnoreCaseAndIdNot(tenantId, applicationId,
                m.name(), id);
        if (nameTaken) {
            throw new DuplicateResourceException("Entity '" + m.name() + "' already exists in this application");
        }
        boolean tableTaken = id == null
                ? repository.existsByTenantIdAndApplicationIdAndTableNameIgnoreCase(tenantId, applicationId,
                m.tableName())
                : repository.existsByTenantIdAndApplicationIdAndTableNameIgnoreCaseAndIdNot(tenantId, applicationId,
                m.tableName(), id);
        if (tableTaken) {
            throw new DuplicateResourceException("Table '" + m.tableName() + "' is already used in this application");
        }
    }

    private EntityModelEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Entity model", id));
    }
}
