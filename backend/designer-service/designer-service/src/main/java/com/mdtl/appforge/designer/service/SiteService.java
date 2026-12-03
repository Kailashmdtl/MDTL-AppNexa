package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.dto.request.SiteRequest;
import com.mdtl.appforge.designer.dto.response.SiteResponse;

public interface SiteService {

    /** Returns the site of the application, creating it with defaults when missing. */
    SiteResponse getOrCreate(String tenantId, Long applicationId);

    /** Updates the site (creating it first when missing). Null fields keep the current value. */
    SiteResponse update(String tenantId, Long applicationId, SiteRequest request);
}
