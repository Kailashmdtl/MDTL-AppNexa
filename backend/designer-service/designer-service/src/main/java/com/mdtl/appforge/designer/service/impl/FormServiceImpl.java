package com.mdtl.appforge.designer.service.impl;

import com.mdtl.appforge.designer.constants.FormDisplay;
import com.mdtl.appforge.designer.dto.request.CreateFormRequest;
import com.mdtl.appforge.designer.dto.request.UpdateFormRequest;
import com.mdtl.appforge.designer.dto.response.FormResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse;
import com.mdtl.appforge.designer.entity.FormEntity;
import com.mdtl.appforge.designer.exception.ResourceNotFoundException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.FormRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.FormService;
import com.mdtl.appforge.designer.validation.FormSchemaValidator;
import com.mdtl.appforge.designer.validation.SubmissionValidator;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;

@Service
@Transactional
public class FormServiceImpl implements FormService {

    private final FormRepository repository;
    private final DesignerMapper mapper;
    private final FormSchemaValidator schemaValidator;
    private final SubmissionValidator submissionValidator;
    private final CurrentUser currentUser;
    private final ApplicationGuard applicationGuard;

    public FormServiceImpl(FormRepository repository, DesignerMapper mapper, FormSchemaValidator schemaValidator,
                           SubmissionValidator submissionValidator, CurrentUser currentUser,
                           ApplicationGuard applicationGuard) {
        this.repository = repository;
        this.mapper = mapper;
        this.schemaValidator = schemaValidator;
        this.submissionValidator = submissionValidator;
        this.currentUser = currentUser;
        this.applicationGuard = applicationGuard;
    }

    @Override
    public FormResponse create(String tenantId, CreateFormRequest r) {
        applicationGuard.check(tenantId, r.applicationId());
        JsonNode schema = schemaValidator.validate(r.schema());
        FormEntity e = new FormEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(r.applicationId());
        e.setName(r.name().trim());
        e.setDisplay(r.display() == null ? FormDisplay.FORM : r.display());
        e.setSchemaJson(mapper.write(schema));
        e.setCreatedBy(currentUser.id());
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public FormResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FormResponse> search(String tenantId, Long applicationId, String search, Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, applicationId, term, pageable), mapper::toResponse);
    }

    @Override
    public FormResponse update(String tenantId, Long id, UpdateFormRequest r) {
        FormEntity e = find(tenantId, id);
        JsonNode schema = schemaValidator.validate(r.schema());
        e.setName(r.name().trim());
        if (r.display() != null) {
            e.setDisplay(r.display());
        }
        e.setSchemaJson(mapper.write(schema));
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionValidationResponse validateSubmission(String tenantId, Long id, JsonNode submission) {
        FormEntity e = find(tenantId, id);
        return submissionValidator.validate(mapper.read(e.getSchemaJson()), submission);
    }

    private FormEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Form", id));
    }
}
