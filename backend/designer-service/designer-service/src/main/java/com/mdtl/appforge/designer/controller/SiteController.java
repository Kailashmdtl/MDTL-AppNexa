package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.constants.ApiPaths;
import com.mdtl.appforge.designer.dto.request.SiteRequest;
import com.mdtl.appforge.designer.dto.response.SiteResponse;
import com.mdtl.appforge.designer.service.SiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.SITES)
@Tag(name = "Sites")
public class SiteController {

    private final SiteService service;

    public SiteController(SiteService service) {
        this.service = service;
    }

    @GetMapping("/by-app/{applicationId}")
    @Operation(summary = "Site settings of an application (created with defaults when missing)")
    public SiteResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId) {
        return service.getOrCreate(tenantId, applicationId);
    }

    @PutMapping("/by-app/{applicationId}")
    @Operation(summary = "Update site settings; null fields keep the current value")
    public SiteResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @Valid @RequestBody SiteRequest request) {
        return service.update(tenantId, applicationId, request);
    }
}
