package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import org.springframework.data.domain.Pageable;

public interface RecordService {

    RecordResponse create(String tenantId, Long applicationId, String key, RecordRequest request,
                          RuleTrigger trigger);

    RecordResponse get(String tenantId, Long applicationId, String key, Long id);

    PageResponse<RecordResponse> search(String tenantId, Long applicationId, String key, String field,
                                        String value, Pageable pageable);

    RecordResponse update(String tenantId, Long applicationId, String key, Long id, RecordRequest request);

    void delete(String tenantId, Long applicationId, String key, Long id);
}
