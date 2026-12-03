package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.dto.request.ProductRequest;
import com.mdtl.appforge.commerce.dto.response.PageResponse;
import com.mdtl.appforge.commerce.dto.response.ProductResponse;

public interface ProductService {

    PageResponse<ProductResponse> list(String tenantId, Long appId, String status, String search, Long categoryId,
                                       int page, int size);

    ProductResponse get(String tenantId, Long appId, Long id);

    ProductResponse create(String tenantId, Long appId, ProductRequest request);

    ProductResponse update(String tenantId, Long appId, Long id, ProductRequest request);

    void delete(String tenantId, Long appId, Long id);

    /** ACTIVE products only. category = category slug or id; sort = newest|price_asc|price_desc|name_asc|name_desc. */
    PageResponse<ProductResponse> publicList(Long appId, String category, String search, String sort, int page,
                                             int size);

    ProductResponse publicGet(Long appId, String slug);
}
