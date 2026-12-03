package com.mdtl.appforge.commerce.controller;

import com.mdtl.appforge.commerce.constants.ApiPaths;
import com.mdtl.appforge.commerce.dto.request.SettingsRequest;
import com.mdtl.appforge.commerce.dto.response.SettingsResponse;
import com.mdtl.appforge.commerce.service.StoreSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.ADMIN_APPS + "/{appId}/settings")
@Tag(name = "Store settings (admin)")
public class SettingsController {

    private final StoreSettingsService service;

    public SettingsController(StoreSettingsService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Store settings; created with defaults (INR, 0% tax, 0 shipping) on first access")
    public SettingsResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId) {
        return service.get(tenantId, appId);
    }

    @PutMapping
    public SettingsResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @Valid @RequestBody SettingsRequest request) {
        return service.update(tenantId, appId, request);
    }
}
