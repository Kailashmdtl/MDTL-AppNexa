package com.mdtl.appforge.commerce.controller;

import com.mdtl.appforge.commerce.constants.ApiPaths;
import com.mdtl.appforge.commerce.dto.request.CouponRequest;
import com.mdtl.appforge.commerce.dto.response.CouponResponse;
import com.mdtl.appforge.commerce.service.CouponService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(ApiPaths.ADMIN_APPS + "/{appId}/coupons")
@Tag(name = "Coupons (admin)")
public class CouponController {

    private final CouponService service;

    public CouponController(CouponService service) {
        this.service = service;
    }

    @GetMapping
    public List<CouponResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId) {
        return service.list(tenantId, appId);
    }

    @GetMapping("/{id}")
    public CouponResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        return service.get(tenantId, appId, id);
    }

    @PostMapping
    public ResponseEntity<CouponResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @Valid @RequestBody CouponRequest request) {
        CouponResponse created = service.create(tenantId, appId, request);
        return ResponseEntity.created(URI.create(ApiPaths.ADMIN_APPS + "/" + appId + "/coupons/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    public CouponResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id, @Valid @RequestBody CouponRequest request) {
        return service.update(tenantId, appId, id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        service.delete(tenantId, appId, id);
        return ResponseEntity.noContent().build();
    }
}
