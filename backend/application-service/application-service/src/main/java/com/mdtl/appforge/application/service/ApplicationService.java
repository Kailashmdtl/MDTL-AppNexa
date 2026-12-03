package com.mdtl.appforge.application.service;

import com.mdtl.appforge.application.constants.ApplicationStatus;
import com.mdtl.appforge.application.dto.request.CreateApplicationRequest;
import com.mdtl.appforge.application.dto.request.UpdateApplicationRequest;
import com.mdtl.appforge.application.dto.response.ApplicationResponse;
import com.mdtl.appforge.application.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface ApplicationService {

    ApplicationResponse create(String tenantId, CreateApplicationRequest request);

    ApplicationResponse get(String tenantId, Long id);

    PageResponse<ApplicationResponse> search(String tenantId, ApplicationStatus status, String folder, String search,
                                             Pageable pageable);

    ApplicationResponse update(String tenantId, Long id, UpdateApplicationRequest request);

    ApplicationResponse changeStatus(String tenantId, Long id, ApplicationStatus target);

    ApplicationResponse publish(String tenantId, Long id);

    ApplicationResponse duplicate(String tenantId, Long id);

    ApplicationResponse updateRequirements(String tenantId, Long id, String requirements);

    void delete(String tenantId, Long id);
}
