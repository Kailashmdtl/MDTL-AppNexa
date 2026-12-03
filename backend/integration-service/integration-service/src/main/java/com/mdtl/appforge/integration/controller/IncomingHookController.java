package com.mdtl.appforge.integration.controller;

import com.mdtl.appforge.integration.constants.ApiPaths;
import com.mdtl.appforge.integration.dto.request.IncomingHookRequest;
import com.mdtl.appforge.integration.dto.response.HookReceivedResponse;
import com.mdtl.appforge.integration.dto.response.IncomingEventResponse;
import com.mdtl.appforge.integration.dto.response.IncomingHookResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.IncomingHookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@Tag(name = "Incoming webhooks")
public class IncomingHookController {

    private final IncomingHookService service;
    private final CurrentUser currentUser;

    public IncomingHookController(IncomingHookService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping(ApiPaths.INCOMING_HOOKS)
    @Operation(summary = "Create an incoming webhook; the token/URL is returned only once")
    public ResponseEntity<IncomingHookResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody IncomingHookRequest request) {
        IncomingHookResponse created = service.create(currentUser.tenant(tenantId), request);
        return ResponseEntity.created(URI.create(ApiPaths.INCOMING_HOOKS + "/" + created.id())).body(created);
    }

    @GetMapping(ApiPaths.INCOMING_HOOKS)
    @Operation(summary = "List incoming webhooks")
    public PageResponse<IncomingHookResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Long applicationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(currentUser.tenant(tenantId), applicationId, Paging.newestFirst(page, size, "createdAt"));
    }

    @PatchMapping(ApiPaths.INCOMING_HOOKS + "/{id}")
    @Operation(summary = "Enable or disable an incoming webhook (?enabled=false)")
    public IncomingHookResponse setEnabled(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestParam boolean enabled) {
        return service.setEnabled(currentUser.tenant(tenantId), id, enabled);
    }

    @DeleteMapping(ApiPaths.INCOMING_HOOKS + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an incoming webhook and its stored payloads")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(currentUser.tenant(tenantId), id);
    }

    @GetMapping(ApiPaths.INCOMING_HOOKS + "/{id}/events")
    @Operation(summary = "Payloads received by an incoming webhook (newest first)")
    public PageResponse<IncomingEventResponse> events(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return service.events(currentUser.tenant(tenantId), id, Paging.newestFirst(page, size, "receivedAt"));
    }

    @PostMapping(ApiPaths.HOOKS + "/{token}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Public: receive a payload for an incoming webhook (no JWT, the token is the credential)")
    public HookReceivedResponse receive(@PathVariable String token,
                                        @RequestBody(required = false) String payload,
                                        HttpServletRequest request) {
        return service.receive(token, request.getHeader(HttpHeaders.CONTENT_TYPE), payload, request.getRemoteAddr());
    }
}
