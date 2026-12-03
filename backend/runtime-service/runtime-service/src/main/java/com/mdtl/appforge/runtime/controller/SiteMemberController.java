package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.dto.request.MemberRequests;
import com.mdtl.appforge.runtime.dto.response.MemberResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.service.SiteMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

/** Admin management of site members (platform token required). */
@RestController
@RequestMapping(ApiPaths.RUNTIME_APPS + "/{appId}/members")
@Tag(name = "Site members (admin)")
public class SiteMemberController {

    private final SiteMemberService service;

    public SiteMemberController(SiteMemberService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List the members of a site (paged, newest first; search matches email or name)")
    public PageResponse<MemberResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(tenantId, appId, search, PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt", "id")));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate, block or set a member to pending")
    public MemberResponse changeStatus(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id,
            @Valid @RequestBody MemberRequests.StatusChange request) {
        return service.changeStatus(tenantId, appId, id, request);
    }
}
