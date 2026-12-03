package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.dto.request.BlogRequests;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.service.BlogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Public blog endpoints: RSS feed and member comments. Post/comment reads use the public CMS items endpoints. */
@RestController
@RequestMapping(ApiPaths.PUBLIC_SITES + "/{slug}/blog")
@Tag(name = "Public blog")
public class PublicBlogController {

    public static final String RSS_TYPE = "application/rss+xml";

    private final BlogService service;

    public PublicBlogController(BlogService service) {
        this.service = service;
    }

    @GetMapping(value = "/rss.xml", produces = RSS_TYPE)
    @Operation(summary = "RSS 2.0 of the latest 20 published posts")
    public ResponseEntity<String> rss(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable String slug) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(RSS_TYPE + ";charset=UTF-8"))
                .body(service.rss(tenantId, slug));
    }

    @PostMapping("/posts/{postSlug}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Comment on a published post (member token required); stored with approved=false")
    public PublicItemResponse comment(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String slug, @PathVariable String postSlug,
            @Valid @RequestBody BlogRequests.CommentCreate request) {
        return service.addComment(tenantId, slug, postSlug, request, authorization);
    }
}
