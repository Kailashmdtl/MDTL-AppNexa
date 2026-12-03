package com.mdtl.appforge.template.controller;

import com.mdtl.appforge.template.constants.ApiPaths;
import com.mdtl.appforge.template.dto.request.EntityModelRequest;
import com.mdtl.appforge.template.dto.request.ImportJdlRequest;
import com.mdtl.appforge.template.dto.response.EntityModelResponse;
import com.mdtl.appforge.template.service.EntityModelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(ApiPaths.ENTITY_MODELS)
@Tag(name = "Entity models")
public class EntityModelController {

    private final EntityModelService service;

    public EntityModelController(EntityModelService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List the entity models of an application")
    public List<EntityModelResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam Long applicationId) {
        return service.listByApplication(tenantId, applicationId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one entity model")
    public EntityModelResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create an entity model (fields, validations, relations)")
    public ResponseEntity<EntityModelResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody EntityModelRequest request) {
        EntityModelResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.ENTITY_MODELS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace an entity model (applicationId of the stored model is kept)")
    public EntityModelResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody EntityModelRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an entity model")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/import-jdl")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create entity models from JDL-like text (all or nothing)")
    public List<EntityModelResponse> importJdl(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody ImportJdlRequest request) {
        return service.importJdl(tenantId, request.applicationId(), request.jdl());
    }
}
