package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.dto.request.CouponRequest;
import com.mdtl.appforge.commerce.dto.response.CouponResponse;

import java.util.List;

public interface CouponService {

    List<CouponResponse> list(String tenantId, Long appId);

    CouponResponse get(String tenantId, Long appId, Long id);

    CouponResponse create(String tenantId, Long appId, CouponRequest request);

    CouponResponse update(String tenantId, Long appId, Long id, CouponRequest request);

    void delete(String tenantId, Long appId, Long id);
}
