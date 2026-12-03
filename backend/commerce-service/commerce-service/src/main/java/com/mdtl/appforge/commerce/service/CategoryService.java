package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.dto.request.CategoryRequest;
import com.mdtl.appforge.commerce.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {

    List<CategoryResponse> list(String tenantId, Long appId);

    CategoryResponse get(String tenantId, Long appId, Long id);

    CategoryResponse create(String tenantId, Long appId, CategoryRequest request);

    CategoryResponse update(String tenantId, Long appId, Long id, CategoryRequest request);

    void delete(String tenantId, Long appId, Long id);

    List<CategoryResponse> publicList(Long appId);
}
