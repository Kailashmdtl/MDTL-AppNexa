package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.constants.ApiPaths;
import com.mdtl.appforge.designer.dto.request.CreateFormRequest;
import com.mdtl.appforge.designer.dto.request.UpdateFormRequest;
import com.mdtl.appforge.designer.dto.response.FormResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse;
import com.mdtl.appforge.designer.service.FormService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping(ApiPaths.FORMS)
@Tag(name = "Forms")
public class FormController {

    private static final Set<String> SORTABLE = Set.of("name", "createdAt", "updatedAt");

    private final FormService service;

    public FormController(FormService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List forms (paged, filter by application, search by name)")
    public PageResponse<FormResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Long applicationId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "updatedAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.DESC, "id")));
        return service.search(tenantId, applicationId, search, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one form with its schema")
    public FormResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a form (schema is validated)")
    public ResponseEntity<FormResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody CreateFormRequest request) {
        FormResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.FORMS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a form (schema is validated)")
    public FormResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody UpdateFormRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a form")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/{id}/validate-submission")
    @Operation(summary = "Validate a submission ({\"data\":{...}}) against the form schema; returns field errors")
    public SubmissionValidationResponse validateSubmission(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestBody JsonNode submission) {
        return service.validateSubmission(tenantId, id, submission);
    }
}
