package com.mdtl.appforge.commerce.controller;

import com.mdtl.appforge.commerce.constants.ApiPaths;
import com.mdtl.appforge.commerce.dto.request.ProductRequest;
import com.mdtl.appforge.commerce.dto.response.PageResponse;
import com.mdtl.appforge.commerce.dto.response.ProductResponse;
import com.mdtl.appforge.commerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping(ApiPaths.ADMIN_APPS + "/{appId}/products")
@Tag(name = "Products (admin)")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List products (any status), paged, filter by status/search/categoryId")
    public PageResponse<ProductResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @RequestParam(required = false) String status,
            @RequestParam(required = false) String search, @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(tenantId, appId, status, search, categoryId, page, size);
    }

    @GetMapping("/{id}")
    public ProductResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        return service.get(tenantId, appId, id);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @Valid @RequestBody ProductRequest request) {
        ProductResponse created = service.create(tenantId, appId, request);
        return ResponseEntity.created(URI.create(ApiPaths.ADMIN_APPS + "/" + appId + "/products/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    public ProductResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id, @Valid @RequestBody ProductRequest request) {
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
