package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.dto.request.CustomComponentRequest;
import com.mdtl.appforge.designer.dto.response.CustomComponentResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CustomComponentService {

    PageResponse<CustomComponentResponse> search(String tenantId, String search, Pageable pageable);

    CustomComponentResponse get(String tenantId, Long id);

    CustomComponentResponse create(String tenantId, CustomComponentRequest request);

    CustomComponentResponse update(String tenantId, Long id, CustomComponentRequest request);

    void delete(String tenantId, Long id);
}
