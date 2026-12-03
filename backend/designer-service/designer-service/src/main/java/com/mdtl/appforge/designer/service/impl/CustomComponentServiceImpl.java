package com.mdtl.appforge.designer.service.impl;

import com.mdtl.appforge.designer.dto.request.CustomComponentRequest;
import com.mdtl.appforge.designer.dto.response.CustomComponentResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.entity.CustomComponentEntity;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.exception.ResourceNotFoundException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.CustomComponentRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.CustomComponentService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;

@Service
@Transactional
public class CustomComponentServiceImpl implements CustomComponentService {

    private final CustomComponentRepository repository;
    private final DesignerMapper mapper;
    private final CurrentUser currentUser;

    public CustomComponentServiceImpl(CustomComponentRepository repository, DesignerMapper mapper,
                                      CurrentUser currentUser) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomComponentResponse> search(String tenantId, String search, Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, term, pageable), mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomComponentResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    public CustomComponentResponse create(String tenantId, CustomComponentRequest r) {
        CustomComponentEntity e = new CustomComponentEntity();
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        apply(e, r);
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public CustomComponentResponse update(String tenantId, Long id, CustomComponentRequest r) {
        CustomComponentEntity e = find(tenantId, id);
        apply(e, r);
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(find(tenantId, id));
    }

    private void apply(CustomComponentEntity e, CustomComponentRequest r) {
        if (r.definition() == null || !(r.definition().isObject() || r.definition().isArray())) {
            throw new InvalidDesignException("Invalid custom component",
                    Map.of("definition", "must be a JSON object or array"));
        }
        e.setName(r.name().trim());
        e.setType(r.type().trim());
        e.setDefinition(mapper.write(r.definition()));
    }

    private CustomComponentEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Custom component", id));
    }
}
