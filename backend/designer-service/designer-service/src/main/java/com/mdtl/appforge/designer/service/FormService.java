package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.dto.request.CreateFormRequest;
import com.mdtl.appforge.designer.dto.request.UpdateFormRequest;
import com.mdtl.appforge.designer.dto.response.FormResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse;
import org.springframework.data.domain.Pageable;
import tools.jackson.databind.JsonNode;

public interface FormService {

    FormResponse create(String tenantId, CreateFormRequest request);

    FormResponse get(String tenantId, Long id);

    PageResponse<FormResponse> search(String tenantId, Long applicationId, String search, Pageable pageable);

    FormResponse update(String tenantId, Long id, UpdateFormRequest request);

    void delete(String tenantId, Long id);

    SubmissionValidationResponse validateSubmission(String tenantId, Long id, JsonNode submission);
}
