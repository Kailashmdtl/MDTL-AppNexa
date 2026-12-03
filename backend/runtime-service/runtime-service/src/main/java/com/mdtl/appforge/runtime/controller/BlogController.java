package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.dto.request.BlogRequests;
import com.mdtl.appforge.runtime.dto.response.BlogSetupResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.service.BlogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Blog admin (platform JWT): setup and comment moderation. Posts/categories use the CMS record endpoints. */
@RestController
@RequestMapping(ApiPaths.RUNTIME_APPS + "/{appId}/blog")
@Tag(name = "Blog")
public class BlogController {

    private final BlogService service;

    public BlogController(BlogService service) {
        this.service = service;
    }

    @PostMapping("/setup")
    @Operation(summary = "Idempotent: create the posts, categories and comments collections if missing")
    public BlogSetupResponse setup(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId) {
        return service.setup(tenantId, appId);
    }

    @GetMapping("/comments")
    @Operation(summary = "Comments (newest first), optional approved=true|false and postSlug filters")
    public PageResponse<RecordResponse> comments(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId,
            @RequestParam(required = false) Boolean approved,
            @RequestParam(required = false) String postSlug,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.comments(tenantId, appId, approved, postSlug, page, size);
    }

    @PatchMapping("/comments/{id}")
    @Operation(summary = "Approve or unapprove a comment")
    public RecordResponse moderate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id,
            @Valid @RequestBody BlogRequests.Moderation request) {
        return service.moderate(tenantId, appId, id, request.approved());
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a comment")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        service.deleteComment(tenantId, appId, id);
    }
}
