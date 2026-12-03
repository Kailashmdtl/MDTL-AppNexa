package com.mdtl.appforge.integration.service;

import com.mdtl.appforge.integration.dto.request.EmailTemplateRequest;
import com.mdtl.appforge.integration.dto.request.SendEmailRequest;
import com.mdtl.appforge.integration.dto.response.EmailLogResponse;
import com.mdtl.appforge.integration.dto.response.EmailTemplateResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface EmailService {

    EmailTemplateResponse createTemplate(String tenantId, EmailTemplateRequest request);

    EmailTemplateResponse getTemplate(String tenantId, Long id);

    PageResponse<EmailTemplateResponse> listTemplates(String tenantId, Pageable pageable);

    EmailTemplateResponse updateTemplate(String tenantId, Long id, EmailTemplateRequest request);

    void deleteTemplate(String tenantId, Long id);

    /** Never throws for SMTP problems: the log entry is stored as FAILED with the reason. */
    EmailLogResponse send(String tenantId, SendEmailRequest request);

    PageResponse<EmailLogResponse> logs(String tenantId, Pageable pageable);
}
