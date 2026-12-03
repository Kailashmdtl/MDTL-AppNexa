package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.dto.request.CreatePageRequest;
import com.mdtl.appforge.designer.dto.request.UpdatePageRequest;
import com.mdtl.appforge.designer.dto.response.DesignPageResponse;
import com.mdtl.appforge.designer.dto.response.PageExportResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.dto.response.PageVersionResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PageService {

    DesignPageResponse create(String tenantId, CreatePageRequest request);

    DesignPageResponse get(String tenantId, Long id);

    List<DesignPageResponse> listByApplication(String tenantId, Long applicationId);

    DesignPageResponse update(String tenantId, Long id, UpdatePageRequest request);

    void delete(String tenantId, Long id);

    PageResponse<PageVersionResponse> versions(String tenantId, Long pageId, Pageable pageable);

    PageVersionResponse version(String tenantId, Long pageId, int versionNumber);

    DesignPageResponse restore(String tenantId, Long pageId, int versionNumber);

    PageExportResponse export(String tenantId, Long id);
}
