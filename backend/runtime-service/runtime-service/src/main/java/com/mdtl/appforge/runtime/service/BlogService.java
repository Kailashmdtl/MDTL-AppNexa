package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.dto.request.BlogRequests;
import com.mdtl.appforge.runtime.dto.response.BlogSetupResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;

/** Blog on CMS collections (posts, categories, comments). */
public interface BlogService {

    /** Idempotent: creates the missing blog collections, never changes existing ones. */
    BlogSetupResponse setup(String tenantId, Long appId);

    PageResponse<RecordResponse> comments(String tenantId, Long appId, Boolean approved, String postSlug,
                                          int page, int size);

    RecordResponse moderate(String tenantId, Long appId, Long commentId, boolean approved);

    void deleteComment(String tenantId, Long appId, Long commentId);

    /** Member-only comment on a published post; stored with approved=false. */
    PublicItemResponse addComment(String tenantId, String slug, String postSlug, BlogRequests.CommentCreate request,
                                  String authorization);

    /** RSS 2.0 of the latest published posts. */
    String rss(String tenantId, String slug);
}
