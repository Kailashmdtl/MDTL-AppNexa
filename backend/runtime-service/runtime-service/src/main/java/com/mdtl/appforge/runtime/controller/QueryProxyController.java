package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.dto.request.QueryRunRequest;
import com.mdtl.appforge.runtime.service.QueryProxyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping(ApiPaths.RUNTIME_APPS)
@Tag(name = "Queries")
public class QueryProxyController {

    private final QueryProxyService service;

    public QueryProxyController(QueryProxyService service) {
        this.service = service;
    }

    @PostMapping("/{applicationId}/queries/{queryId}/run")
    @Operation(summary = "Run a datasource query (proxied to datasource-service)")
    public JsonNode run(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable Long queryId,
            @RequestBody(required = false) QueryRunRequest request) {
        return service.run(tenantId, applicationId, queryId, request == null ? null : request.params());
    }
}
