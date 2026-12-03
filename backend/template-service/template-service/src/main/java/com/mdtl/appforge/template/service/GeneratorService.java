package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.dto.response.GeneratedFile;
import com.mdtl.appforge.template.dto.response.GenerationPreviewResponse;
import com.mdtl.appforge.template.service.generator.EntityModel;

import java.util.List;

public interface GeneratorService {

    GenerationPreviewResponse preview(String tenantId, Long applicationId);

    /** Zip of all generated files under the folder app-{applicationId}/. */
    byte[] download(String tenantId, Long applicationId);

    /** Pure generation from models (no database access). */
    List<GeneratedFile> generate(Long applicationId, List<EntityModel> models);
}
