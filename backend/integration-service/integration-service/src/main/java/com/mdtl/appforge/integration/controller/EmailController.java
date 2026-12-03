package com.mdtl.appforge.integration.controller;

import com.mdtl.appforge.integration.constants.ApiPaths;
import com.mdtl.appforge.integration.dto.request.EmailTemplateRequest;
import com.mdtl.appforge.integration.dto.request.SendEmailRequest;
import com.mdtl.appforge.integration.dto.response.EmailLogResponse;
import com.mdtl.appforge.integration.dto.response.EmailTemplateResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping(ApiPaths.EMAIL)
@Tag(name = "Email")
public class EmailController {

    private final EmailService service;
    private final CurrentUser currentUser;

    public EmailController(EmailService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/templates")
    @Operation(summary = "List email templates")
    public PageResponse<EmailTemplateResponse> listTemplates(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.listTemplates(currentUser.tenant(tenantId), Paging.newestFirst(page, size, "createdAt"));
    }

    @GetMapping("/templates/{id}")
    @Operation(summary = "Get one email template")
    public EmailTemplateResponse getTemplate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.getTemplate(currentUser.tenant(tenantId), id);
    }

    @PostMapping("/templates")
    @Operation(summary = "Create an email template (subject/body may use {{var}} placeholders)")
    public ResponseEntity<EmailTemplateResponse> createTemplate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody EmailTemplateRequest request) {
        EmailTemplateResponse created = service.createTemplate(currentUser.tenant(tenantId), request);
        return ResponseEntity.created(URI.create(ApiPaths.EMAIL + "/templates/" + created.id())).body(created);
    }

    @PutMapping("/templates/{id}")
    @Operation(summary = "Update an email template")
    public EmailTemplateResponse updateTemplate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody EmailTemplateRequest request) {
        return service.updateTemplate(currentUser.tenant(tenantId), id, request);
    }

    @DeleteMapping("/templates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an email template")
    public void deleteTemplate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.deleteTemplate(currentUser.tenant(tenantId), id);
    }

    @PostMapping("/send")
    @Operation(summary = "Send an email from a template or subject/body; returns the log entry (SENT or FAILED)")
    public EmailLogResponse send(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody SendEmailRequest request) {
        return service.send(currentUser.tenant(tenantId), request);
    }

    @GetMapping("/logs")
    @Operation(summary = "Email log (newest first)")
    public PageResponse<EmailLogResponse> logs(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return service.logs(currentUser.tenant(tenantId), Paging.newestFirst(page, size, "createdAt"));
    }
}
