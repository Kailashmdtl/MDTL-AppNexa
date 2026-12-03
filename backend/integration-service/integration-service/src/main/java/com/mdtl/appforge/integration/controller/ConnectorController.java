package com.mdtl.appforge.integration.controller;

import com.mdtl.appforge.integration.constants.ApiPaths;
import com.mdtl.appforge.integration.dto.request.ConnectorCallRequest;
import com.mdtl.appforge.integration.dto.request.ConnectorRequest;
import com.mdtl.appforge.integration.dto.response.ConnectorCallResponse;
import com.mdtl.appforge.integration.dto.response.ConnectorResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.ConnectorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping(ApiPaths.CONNECTORS)
@Tag(name = "API connectors")
public class ConnectorController {

    private final ConnectorService service;
    private final CurrentUser currentUser;

    public ConnectorController(ConnectorService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "List external API connectors")
    public PageResponse<ConnectorResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(currentUser.tenant(tenantId), Paging.newestFirst(page, size, "createdAt"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one connector (the secret is never returned)")
    public ConnectorResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(currentUser.tenant(tenantId), id);
    }

    @PostMapping
    @Operation(summary = "Register a connector (auth NONE, API_KEY, BEARER, BASIC)")
    public ResponseEntity<ConnectorResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody ConnectorRequest request) {
        ConnectorResponse created = service.create(currentUser.tenant(tenantId), request);
        return ResponseEntity.created(URI.create(ApiPaths.CONNECTORS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a connector (secret null keeps the current one)")
    public ConnectorResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody ConnectorRequest request) {
        return service.update(currentUser.tenant(tenantId), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a connector")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(currentUser.tenant(tenantId), id);
    }

    @PostMapping("/{id}/call")
    @Operation(summary = "Call the external API through the connector (credentials added server side)")
    public ConnectorCallResponse call(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody ConnectorCallRequest request) {
        return service.call(currentUser.tenant(tenantId), id, request);
    }
}
