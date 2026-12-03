package com.mdtl.appforge.application.service.impl;

import com.mdtl.appforge.application.dto.request.AddCollaboratorRequest;
import com.mdtl.appforge.application.dto.response.CollaboratorResponse;
import com.mdtl.appforge.application.entity.ApplicationCollaboratorEntity;
import com.mdtl.appforge.application.exception.DuplicateResourceException;
import com.mdtl.appforge.application.exception.ResourceNotFoundException;
import com.mdtl.appforge.application.mapper.CollaborationMapper;
import com.mdtl.appforge.application.repository.ApplicationCollaboratorRepository;
import com.mdtl.appforge.application.repository.ApplicationRepository;
import com.mdtl.appforge.application.service.CollaboratorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@Transactional
public class CollaboratorServiceImpl implements CollaboratorService {

    private final ApplicationRepository applications;
    private final ApplicationCollaboratorRepository collaborators;
    private final CollaborationMapper mapper;

    public CollaboratorServiceImpl(ApplicationRepository applications,
                                   ApplicationCollaboratorRepository collaborators, CollaborationMapper mapper) {
        this.applications = applications;
        this.collaborators = collaborators;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CollaboratorResponse> list(String tenantId, Long applicationId) {
        requireApplication(tenantId, applicationId);
        return collaborators.findByTenantIdAndApplicationIdOrderByIdAsc(tenantId, applicationId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    public CollaboratorResponse add(String tenantId, Long applicationId, AddCollaboratorRequest request) {
        requireApplication(tenantId, applicationId);
        String userId = request.userId().trim();
        if (collaborators.existsByApplicationIdAndUserId(applicationId, userId)) {
            throw new DuplicateResourceException("User '" + userId + "' is already a collaborator on this application");
        }
        ApplicationCollaboratorEntity e = new ApplicationCollaboratorEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(applicationId);
        e.setUserId(userId);
        e.setDisplayName(StringUtils.hasText(request.displayName()) ? request.displayName().trim() : userId);
        e.setRole(request.role());
        return mapper.toResponse(collaborators.save(e));
    }

    @Override
    public void delete(String tenantId, Long applicationId, Long collaboratorId) {
        ApplicationCollaboratorEntity e = collaborators
                .findByIdAndTenantIdAndApplicationId(collaboratorId, tenantId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Collaborator", collaboratorId));
        collaborators.delete(e);
    }

    private void requireApplication(String tenantId, Long applicationId) {
        if (applications.findByIdAndTenantId(applicationId, tenantId).isEmpty()) {
            throw new ResourceNotFoundException("Application", applicationId);
        }
    }
}
