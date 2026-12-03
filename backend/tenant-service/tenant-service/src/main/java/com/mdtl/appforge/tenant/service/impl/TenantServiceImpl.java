package com.mdtl.appforge.tenant.service.impl;

import com.mdtl.appforge.tenant.constants.ApiPaths;
import com.mdtl.appforge.tenant.constants.TenantStatus;
import com.mdtl.appforge.tenant.dto.request.CreateTenantRequest;
import com.mdtl.appforge.tenant.dto.request.UpdateTenantRequest;
import com.mdtl.appforge.tenant.dto.response.PageResponse;
import com.mdtl.appforge.tenant.dto.response.TenantResponse;
import com.mdtl.appforge.tenant.entity.TenantEntity;
import com.mdtl.appforge.tenant.exception.BusinessRuleException;
import com.mdtl.appforge.tenant.exception.DuplicateResourceException;
import com.mdtl.appforge.tenant.exception.ResourceNotFoundException;
import com.mdtl.appforge.tenant.mapper.TenantMapper;
import com.mdtl.appforge.tenant.repository.TenantRepository;
import com.mdtl.appforge.tenant.repository.WorkspaceRepository;
import com.mdtl.appforge.tenant.security.CurrentUser;
import com.mdtl.appforge.tenant.service.TenantService;
import com.mdtl.appforge.tenant.validation.SlugValidator;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class TenantServiceImpl implements TenantService {

    private final TenantRepository repository;
    private final WorkspaceRepository workspaceRepository;
    private final TenantMapper mapper;
    private final CurrentUser currentUser;

    public TenantServiceImpl(TenantRepository repository, WorkspaceRepository workspaceRepository,
                             TenantMapper mapper, CurrentUser currentUser) {
        this.repository = repository;
        this.workspaceRepository = workspaceRepository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    public TenantResponse create(CreateTenantRequest request) {
        String code = StringUtils.hasText(request.code()) ? request.code() : uniqueCode(request.name());
        if (repository.existsByCode(code)) {
            throw new DuplicateResourceException("A tenant with code '" + code + "' already exists");
        }
        TenantEntity e = mapper.toEntity(request);
        e.setCode(code);
        e.setStatus(TenantStatus.ACTIVE);
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public TenantResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public TenantResponse getByCode(String code) {
        return mapper.toResponse(repository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", code)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TenantResponse> search(TenantStatus status, String search, Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(status, term, pageable), mapper::toResponse);
    }

    @Override
    public TenantResponse update(Long id, UpdateTenantRequest request) {
        TenantEntity e = find(id);
        mapper.update(e, request);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public TenantResponse changeStatus(Long id, TenantStatus status) {
        TenantEntity e = find(id);
        if (status == TenantStatus.SUSPENDED && ApiPaths.DEFAULT_TENANT.equals(e.getCode())) {
            throw new BusinessRuleException("The default tenant cannot be suspended");
        }
        e.setStatus(status);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(Long id) {
        TenantEntity e = find(id);
        if (ApiPaths.DEFAULT_TENANT.equals(e.getCode())) {
            throw new BusinessRuleException("The default tenant cannot be deleted");
        }
        if (workspaceRepository.countByTenantId(e.getCode()) > 0) {
            throw new BusinessRuleException("Delete the tenant's workspaces first");
        }
        repository.delete(e);
    }

    @Override
    @Transactional(readOnly = true)
    public void requireActive(String code) {
        TenantEntity e = repository.findByCode(code)
                .orElseThrow(() -> new BusinessRuleException("Unknown tenant: " + code));
        if (e.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleException("Tenant is suspended: " + code);
        }
    }

    private TenantEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tenant", id));
    }

    private String uniqueCode(String name) {
        String base = SlugValidator.toSlug(name);
        if (base.length() > 56) {
            base = base.substring(0, 56);
        }
        String code = base;
        for (int i = 2; repository.existsByCode(code); i++) {
            code = base + "-" + i;
        }
        return code;
    }
}
