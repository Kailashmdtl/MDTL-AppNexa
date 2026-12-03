package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.dto.request.EntityModelRequest;
import com.mdtl.appforge.template.dto.response.EntityModelResponse;
import com.mdtl.appforge.template.service.generator.EntityModel;

import java.util.List;

public interface EntityModelService {

    EntityModelResponse create(String tenantId, EntityModelRequest request);

    EntityModelResponse get(String tenantId, Long id);

    List<EntityModelResponse> listByApplication(String tenantId, Long applicationId);

    EntityModelResponse update(String tenantId, Long id, EntityModelRequest request);

    void delete(String tenantId, Long id);

    /** Parses JDL text and creates all entities it declares (all or nothing). */
    List<EntityModelResponse> importJdl(String tenantId, Long applicationId, String jdl);

    /** Models of one application for the generators. */
    List<EntityModel> modelsOf(String tenantId, Long applicationId);
}
