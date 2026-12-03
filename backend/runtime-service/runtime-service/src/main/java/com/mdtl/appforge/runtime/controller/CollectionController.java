package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.service.CollectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(ApiPaths.RUNTIME_APPS + "/{appId}/cms/collections")
@Tag(name = "CMS collections")
public class CollectionController {

    private final CollectionService service;

    public CollectionController(CollectionService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List the CMS collection schemas of an app")
    public List<CollectionResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId) {
        return service.list(tenantId, appId);
    }

    @GetMapping("/{key}")
    @Operation(summary = "Get one collection schema")
    public CollectionResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable String key) {
        return service.get(tenantId, appId, key);
    }

    @PostMapping
    @Operation(summary = "Create a collection schema")
    public ResponseEntity<CollectionResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @Valid @RequestBody CollectionRequest request) {
        CollectionResponse created = service.create(tenantId, appId, request);
        return ResponseEntity.created(URI.create(ApiPaths.RUNTIME_APPS + "/" + appId + "/cms/collections/"
                + created.key())).body(created);
    }

    @PutMapping("/{key}")
    @Operation(summary = "Replace a collection schema (key cannot change)")
    public CollectionResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable String key, @Valid @RequestBody CollectionRequest request) {
        return service.update(tenantId, appId, key, request);
    }

    @DeleteMapping("/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a collection schema (records are kept)")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable String key) {
        service.delete(tenantId, appId, key);
    }
}
