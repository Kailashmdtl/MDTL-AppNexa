package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.dto.request.MemberRequests;
import com.mdtl.appforge.runtime.dto.response.MemberAuthResponse;
import com.mdtl.appforge.runtime.dto.response.MemberResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.security.MemberTokenService.MemberPrincipal;
import org.springframework.data.domain.Pageable;

/** Site members: public signup/login/me (by site slug) and admin management (by app id). */
public interface SiteMemberService {

    MemberAuthResponse signup(String tenantId, String slug, MemberRequests.Signup request, String clientIp);

    MemberAuthResponse login(String tenantId, String slug, MemberRequests.Login request, String clientIp);

    MemberResponse me(String tenantId, String slug, String authorization);

    /** Verifies the bearer member token for the app and that the member is still ACTIVE; 401/403 otherwise. */
    MemberPrincipal requireActiveMember(String tenantId, Long appId, String authorization);

    PageResponse<MemberResponse> list(String tenantId, Long appId, String search, Pageable pageable);

    MemberResponse changeStatus(String tenantId, Long appId, Long memberId, MemberRequests.StatusChange request);
}
