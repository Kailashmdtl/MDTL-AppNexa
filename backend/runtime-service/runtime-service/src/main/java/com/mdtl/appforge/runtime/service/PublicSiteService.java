package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.PublicSiteResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;

/** Read side of published sites (no platform auth). Only ACTIVE deployments are served. */
public interface PublicSiteService {

    /**
     * Snapshot of the active deployment. Without a valid member token, member-only pages
     * (settings.memberOnly / settings.membersOnly = true) lose their layout (page.locked = true) and the children of
     * memberContainer widgets are removed, so gated content never reaches anonymous visitors.
     */
    PublicSiteResponse site(String tenantId, String slug, String authorization);

    /**
     * @param filter "field:value" (optional)
     * @param sort   "field", "-field" or "field,asc|desc" (optional; default newest first)
     */
    PageResponse<PublicItemResponse> items(String tenantId, String slug, String key, String filter, String sort,
                                           int page, int size, String authorization);

    PublicItemResponse itemBySlug(String tenantId, String slug, String key, String itemSlug,
                                  String authorization);

    /** Anonymous (or member) form submission; rules run with trigger ON_SUBMIT. */
    RecordResponse submitForm(String tenantId, String slug, String formKey, RecordRequest request,
                              String authorization);
}
