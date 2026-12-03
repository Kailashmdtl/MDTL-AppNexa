package com.mdtl.appforge.workflow.controller;

import com.mdtl.appforge.workflow.constants.ApiPaths;
import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.dto.request.EvaluateRulesRequest;
import com.mdtl.appforge.workflow.dto.request.ExpressionCheckRequest;
import com.mdtl.appforge.workflow.dto.request.RuleRequest;
import com.mdtl.appforge.workflow.dto.response.ExpressionCheckResponse;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.RuleEvaluationResponse;
import com.mdtl.appforge.workflow.dto.response.RuleResponse;
import com.mdtl.appforge.workflow.security.CurrentUser;
import com.mdtl.appforge.workflow.service.RuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping(ApiPaths.RULES)
@Tag(name = "Business rules")
public class RuleController {

    private static final Set<String> SORTABLE = Set.of("name", "priority", "trigger", "createdAt", "updatedAt");

    private final RuleService service;
    private final CurrentUser currentUser;

    public RuleController(RuleService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "List rules (paged, filter by applicationId, trigger, key)")
    public PageResponse<RuleResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Long applicationId,
            @RequestParam(required = false) RuleTrigger trigger,
            @RequestParam(required = false) String key,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "priority") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return service.search(tenantId, applicationId, trigger, key,
                Paging.of(page, size, sort, direction, SORTABLE, "priority"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one rule")
    public RuleResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a rule")
    public ResponseEntity<RuleResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody RuleRequest request) {
        RuleResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.RULES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a rule")
    public RuleResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody RuleRequest request) {
        return service.update(tenantId, id, request);
    }

    @PatchMapping("/{id}/enabled")
    @Operation(summary = "Enable or disable a rule")
    public RuleResponse setEnabled(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestParam boolean enabled) {
        return service.setEnabled(tenantId, id, enabled);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a rule")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/evaluate")
    @Operation(summary = "Run enabled rules for application + trigger + key against record data")
    public RuleEvaluationResponse evaluate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String roles,
            @Valid @RequestBody EvaluateRulesRequest request) {
        return service.evaluate(tenantId, request, currentUser.resolve(userId, roles));
    }

    @PostMapping("/expressions/check")
    @Operation(summary = "Check an expression's syntax and evaluate it against sample data")
    public ExpressionCheckResponse check(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String roles,
            @Valid @RequestBody ExpressionCheckRequest request) {
        return service.check(request, currentUser.resolve(userId, roles));
    }
}
