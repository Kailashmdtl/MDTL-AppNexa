package com.mdtl.appforge.application.service.impl;

import com.mdtl.appforge.application.client.UserServiceClient;
import com.mdtl.appforge.application.constants.ApplicationStatus;
import com.mdtl.appforge.application.dto.request.CreateApplicationRequest;
import com.mdtl.appforge.application.dto.request.UpdateApplicationRequest;
import com.mdtl.appforge.application.dto.response.ApplicationResponse;
import com.mdtl.appforge.application.dto.response.PageResponse;
import com.mdtl.appforge.application.entity.ApplicationEntity;
import com.mdtl.appforge.application.exception.BusinessRuleException;
import com.mdtl.appforge.application.exception.DuplicateResourceException;
import com.mdtl.appforge.application.exception.ResourceNotFoundException;
import com.mdtl.appforge.application.mapper.ApplicationMapper;
import com.mdtl.appforge.application.repository.ApplicationRepository;
import com.mdtl.appforge.application.security.CurrentUser;
import com.mdtl.appforge.application.service.ApplicationService;
import com.mdtl.appforge.application.validation.SlugValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Service
@Transactional
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository repository;
    private final ApplicationMapper mapper;
    private final CurrentUser currentUser;
    private final UserServiceClient userClient;
    private final boolean validateOwner;

    public ApplicationServiceImpl(ApplicationRepository repository, ApplicationMapper mapper, CurrentUser currentUser,
                                  UserServiceClient userClient,
                                  @Value("${appforge.services.identity.validate-owner:false}") boolean validateOwner) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
        this.userClient = userClient;
        this.validateOwner = validateOwner;
    }

    @Override
    public ApplicationResponse create(String tenantId, CreateApplicationRequest request) {
        String slug = StringUtils.hasText(request.slug()) ? request.slug() : uniqueSlug(tenantId, request.name());
        if (repository.existsByTenantIdAndSlug(tenantId, slug)) {
            throw new DuplicateResourceException("An application with slug '" + slug + "' already exists");
        }
        checkOwner(request.ownerId());
        ApplicationEntity e = mapper.toEntity(request);
        e.setTenantId(tenantId);
        e.setSlug(slug);
        e.setStatus(ApplicationStatus.DRAFT);
        e.setCreatedBy(currentUser.id());
        if (e.getOwnerId() == null) {
            e.setOwnerId(currentUser.id());
        }
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> search(String tenantId, ApplicationStatus status, String folder,
                                                    String search, Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        String folderFilter = StringUtils.hasText(folder) ? folder.trim() : null;
        return PageResponse.of(repository.search(tenantId, status, folderFilter, term, pageable), mapper::toResponse);
    }

    @Override
    public ApplicationResponse update(String tenantId, Long id, UpdateApplicationRequest request) {
        ApplicationEntity e = find(tenantId, id);
        if (e.getStatus() == ApplicationStatus.ARCHIVED) {
            throw new BusinessRuleException("An archived application cannot be edited; move it back to DRAFT first");
        }
        if (StringUtils.hasText(request.slug()) && !request.slug().equals(e.getSlug())) {
            if (repository.existsByTenantIdAndSlugAndIdNot(tenantId, request.slug(), id)) {
                throw new DuplicateResourceException(
                        "An application with slug '" + request.slug() + "' already exists");
            }
            e.setSlug(request.slug());
        }
        if (request.ownerId() != null && !request.ownerId().equals(e.getOwnerId())) {
            checkOwner(request.ownerId());
        }
        mapper.update(e, request);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public ApplicationResponse changeStatus(String tenantId, Long id, ApplicationStatus target) {
        if (target == ApplicationStatus.PUBLISHED) {
            return publish(tenantId, id);
        }
        ApplicationEntity e = find(tenantId, id);
        moveTo(e, target);
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public ApplicationResponse publish(String tenantId, Long id) {
        ApplicationEntity e = find(tenantId, id);
        moveTo(e, ApplicationStatus.PUBLISHED);
        if (e.getPublishedAt() != null) {
            e.setCurrentVersion(e.getCurrentVersion() + 1);
        }
        e.setPublishedAt(Instant.now());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public ApplicationResponse duplicate(String tenantId, Long id) {
        ApplicationEntity src = find(tenantId, id);
        String name = src.getName() + " Copy";
        if (name.length() > 150) {
            name = name.substring(0, 150);
        }
        ApplicationEntity copy = new ApplicationEntity();
        copy.setTenantId(tenantId);
        copy.setName(name);
        copy.setSlug(uniqueSlug(tenantId, name));
        copy.setDescription(src.getDescription());
        copy.setIcon(src.getIcon());
        copy.setThemeColor(src.getThemeColor());
        copy.setCategory(src.getCategory());
        copy.setTargetUsers(src.getTargetUsers());
        copy.setEnvironment(src.getEnvironment());
        copy.setFolder(src.getFolder());
        copy.setBrand(src.getBrand());
        copy.setRequirements(src.getRequirements());
        copy.setTemplate(src.getTemplate());
        copy.setStatus(ApplicationStatus.DRAFT);
        copy.setCurrentVersion(1);
        copy.setCreatedBy(currentUser.id());
        copy.setOwnerId(currentUser.id());
        return mapper.toResponse(repository.save(copy));
    }

    @Override
    public ApplicationResponse updateRequirements(String tenantId, Long id, String requirements) {
        ApplicationEntity e = find(tenantId, id);
        if (e.getStatus() == ApplicationStatus.ARCHIVED) {
            throw new BusinessRuleException("An archived application cannot be edited; move it back to DRAFT first");
        }
        e.setRequirements(StringUtils.hasText(requirements) ? requirements : null);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        ApplicationEntity e = find(tenantId, id);
        if (e.getStatus() == ApplicationStatus.PUBLISHED) {
            throw new BusinessRuleException("A published application cannot be deleted; archive it first");
        }
        repository.delete(e);
    }

    private void moveTo(ApplicationEntity e, ApplicationStatus target) {
        if (!e.getStatus().canMoveTo(target)) {
            throw new BusinessRuleException("Cannot change status from " + e.getStatus() + " to " + target);
        }
        e.setStatus(target);
        e.setUpdatedBy(currentUser.id());
    }

    private ApplicationEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", id));
    }

    private String uniqueSlug(String tenantId, String name) {
        String base = SlugValidator.toSlug(name);
        if (base.length() > 140) {
            base = base.substring(0, 140);
        }
        String slug = base;
        for (int i = 2; repository.existsByTenantIdAndSlug(tenantId, slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }

    private void checkOwner(String ownerId) {
        if (validateOwner && ownerId != null && !userClient.userExists(ownerId)) {
            throw new BusinessRuleException("Owner user does not exist: " + ownerId);
        }
    }
}
