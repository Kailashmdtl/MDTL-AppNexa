package com.mdtl.appforge.tenant.service;

import com.mdtl.appforge.tenant.constants.TenantStatus;
import com.mdtl.appforge.tenant.dto.request.CreateTenantRequest;
import com.mdtl.appforge.tenant.dto.request.UpdateTenantRequest;
import com.mdtl.appforge.tenant.dto.response.PageResponse;
import com.mdtl.appforge.tenant.dto.response.TenantResponse;
import org.springframework.data.domain.Pageable;

public interface TenantService {

    TenantResponse create(CreateTenantRequest request);

    TenantResponse get(Long id);

    TenantResponse getByCode(String code);

    PageResponse<TenantResponse> search(TenantStatus status, String search, Pageable pageable);

    TenantResponse update(Long id, UpdateTenantRequest request);

    TenantResponse changeStatus(Long id, TenantStatus status);

    void delete(Long id);

    /** Throws BusinessRuleException unless the tenant (by code) exists and is ACTIVE. */
    void requireActive(String code);
}
