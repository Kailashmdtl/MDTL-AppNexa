package com.mdtl.appforge.booking.service;

import com.mdtl.appforge.booking.dto.request.ServiceRequest;
import com.mdtl.appforge.booking.dto.response.ServiceResponse;

import java.util.List;

/** Admin CRUD of bookable services. */
public interface ServiceCatalogService {

    List<ServiceResponse> list(String tenantId, Long appId);

    ServiceResponse get(String tenantId, Long appId, Long id);

    ServiceResponse create(String tenantId, Long appId, ServiceRequest request);

    ServiceResponse update(String tenantId, Long appId, Long id, ServiceRequest request);

    void delete(String tenantId, Long appId, Long id);
}
