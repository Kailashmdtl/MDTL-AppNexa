package com.mdtl.appforge.integration.controller;

import com.mdtl.appforge.integration.constants.ApiPaths;
import com.mdtl.appforge.integration.dto.request.PublishEventRequest;
import com.mdtl.appforge.integration.dto.request.WebhookRequest;
import com.mdtl.appforge.integration.dto.response.EventDispatchResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.dto.response.WebhookDeliveryResponse;
import com.mdtl.appforge.integration.dto.response.WebhookResponse;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@Tag(name = "Webhooks")
public class WebhookController {

    private final WebhookService service;
    private final CurrentUser currentUser;

    public WebhookController(WebhookService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping(ApiPaths.WEBHOOKS)
    @Operation(summary = "List outgoing webhooks (optionally of one application)")
    public PageResponse<WebhookResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Long applicationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(currentUser.tenant(tenantId), applicationId, Paging.newestFirst(page, size, "createdAt"));
    }

    @GetMapping(ApiPaths.WEBHOOKS + "/{id}")
    @Operation(summary = "Get one webhook (the secret is never returned)")
    public WebhookResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(currentUser.tenant(tenantId), id);
    }

    @PostMapping(ApiPaths.WEBHOOKS)
    @Operation(summary = "Create a webhook; a generated signing secret is returned once")
    public ResponseEntity<WebhookResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody WebhookRequest request) {
        WebhookResponse created = service.create(currentUser.tenant(tenantId), request);
        return ResponseEntity.created(URI.create(ApiPaths.WEBHOOKS + "/" + created.id())).body(created);
    }

    @PutMapping(ApiPaths.WEBHOOKS + "/{id}")
    @Operation(summary = "Update a webhook (secret null keeps the current one)")
    public WebhookResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody WebhookRequest request) {
        return service.update(currentUser.tenant(tenantId), id, request);
    }

    @DeleteMapping(ApiPaths.WEBHOOKS + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a webhook and its delivery log")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(currentUser.tenant(tenantId), id);
    }

    @GetMapping(ApiPaths.WEBHOOKS + "/{id}/deliveries")
    @Operation(summary = "Delivery log (one row per attempt, newest first)")
    public PageResponse<WebhookDeliveryResponse> deliveries(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return service.deliveries(currentUser.tenant(tenantId), id, Paging.newestFirst(page, size, "createdAt"));
    }

    @PostMapping(ApiPaths.EVENTS)
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Publish an application event; subscribed webhooks are called asynchronously")
    public EventDispatchResponse publish(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody PublishEventRequest request) {
        return service.publish(currentUser.tenant(tenantId), request);
    }
}
