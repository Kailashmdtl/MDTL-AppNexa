package com.mdtl.appforge.template.controller;

import com.mdtl.appforge.template.constants.ApiPaths;
import com.mdtl.appforge.template.dto.response.GenerationPreviewResponse;
import com.mdtl.appforge.template.service.GeneratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.GENERATOR)
@Tag(name = "Generator")
public class GeneratorController {

    private final GeneratorService service;

    public GeneratorController(GeneratorService service) {
        this.service = service;
    }

    @GetMapping("/apps/{applicationId}/preview")
    @Operation(summary = "Generate DDL, Spring Boot, Angular and designer files and return them as JSON")
    public GenerationPreviewResponse preview(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId) {
        return service.preview(tenantId, applicationId);
    }

    @GetMapping("/apps/{applicationId}/download")
    @Operation(summary = "Download all generated files as a zip")
    public ResponseEntity<byte[]> download(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId) {
        byte[] zip = service.download(tenantId, applicationId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("app-" + applicationId + "-generated.zip").build().toString())
                .body(zip);
    }
}
