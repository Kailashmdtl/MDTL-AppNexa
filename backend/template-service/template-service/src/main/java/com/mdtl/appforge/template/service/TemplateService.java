package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.constants.TemplateCategory;
import com.mdtl.appforge.template.dto.request.TemplateRequest;
import com.mdtl.appforge.template.dto.response.InstantiatedTemplateResponse;
import com.mdtl.appforge.template.dto.response.PageResponse;
import com.mdtl.appforge.template.dto.response.TemplateResponse;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface TemplateService {

    TemplateResponse create(String tenantId, TemplateRequest request);

    TemplateResponse get(String tenantId, Long id);

    PageResponse<TemplateResponse> search(String tenantId, TemplateCategory category, Boolean builtIn, String search,
                                          Pageable pageable);

    TemplateResponse update(String tenantId, Long id, TemplateRequest request);

    void delete(String tenantId, Long id);

    InstantiatedTemplateResponse instantiate(String tenantId, Long id, Map<String, String> values);
}
