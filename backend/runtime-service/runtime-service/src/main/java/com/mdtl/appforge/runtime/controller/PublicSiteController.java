package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.dto.request.MemberRequests;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.MemberAuthResponse;
import com.mdtl.appforge.runtime.dto.response.MemberResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.PublicSiteResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.service.PublicSiteService;
import com.mdtl.appforge.runtime.service.SiteMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Public site endpoints (no platform auth). The optional Authorization header carries a site-member token
 * (from signup/login), needed for /me and for collections whose permission is MEMBERS.
 */
@RestController
@RequestMapping(ApiPaths.PUBLIC_SITES + "/{slug}")
@Tag(name = "Public sites")
public class PublicSiteController {

    private final PublicSiteService siteService;
    private final SiteMemberService memberService;

    public PublicSiteController(PublicSiteService siteService, SiteMemberService memberService) {
        this.siteService = siteService;
        this.memberService = memberService;
    }

    @GetMapping
    @Operation(summary = "Active deployment snapshot plus site settings")
    public PublicSiteResponse site(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String slug) {
        return siteService.site(tenantId, slug, authorization);
    }

    @GetMapping("/collections/{key}/items")
    @Operation(summary = "CMS items (paged; filter=field:value; sort=field|-field|field,desc); honours read permission")
    public PageResponse<PublicItemResponse> items(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String slug, @PathVariable String key,
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return siteService.items(tenantId, slug, key, filter, sort, page, size, authorization);
    }

    @GetMapping("/collections/{key}/items/by-slug/{itemSlug}")
    @Operation(summary = "One CMS item by its slug field (dynamic pages)")
    public PublicItemResponse itemBySlug(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String slug, @PathVariable String key, @PathVariable String itemSlug) {
        return siteService.itemBySlug(tenantId, slug, key, itemSlug, authorization);
    }

    @PostMapping("/members/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Member signup; returns a member token (rate limited per IP)")
    public MemberAuthResponse signup(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable String slug, @Valid @RequestBody MemberRequests.Signup request,
            HttpServletRequest http) {
        return memberService.signup(tenantId, slug, request, http.getRemoteAddr());
    }

    @PostMapping("/members/login")
    @Operation(summary = "Member login; returns a member token (rate limited per IP)")
    public MemberAuthResponse login(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable String slug, @Valid @RequestBody MemberRequests.Login request,
            HttpServletRequest http) {
        return memberService.login(tenantId, slug, request, http.getRemoteAddr());
    }

    @RequestMapping(value = "/members/me", method = {RequestMethod.GET, RequestMethod.POST})
    @Operation(summary = "The logged-in member (Authorization: Bearer <member token>); GET or POST")
    public MemberResponse me(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String slug) {
        return memberService.me(tenantId, slug, authorization);
    }

    @PostMapping("/forms/{formKey}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Anonymous form submission into collection formKey; rules run with ON_SUBMIT")
    public RecordResponse submit(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String slug, @PathVariable String formKey,
            @Valid @RequestBody RecordRequest request) {
        return siteService.submitForm(tenantId, slug, formKey, request, authorization);
    }
}
