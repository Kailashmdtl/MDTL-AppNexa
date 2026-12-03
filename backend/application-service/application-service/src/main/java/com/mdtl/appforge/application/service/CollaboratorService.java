package com.mdtl.appforge.application.service;

import com.mdtl.appforge.application.dto.request.AddCollaboratorRequest;
import com.mdtl.appforge.application.dto.response.CollaboratorResponse;

import java.util.List;

public interface CollaboratorService {

    List<CollaboratorResponse> list(String tenantId, Long applicationId);

    CollaboratorResponse add(String tenantId, Long applicationId, AddCollaboratorRequest request);

    void delete(String tenantId, Long applicationId, Long collaboratorId);
}
