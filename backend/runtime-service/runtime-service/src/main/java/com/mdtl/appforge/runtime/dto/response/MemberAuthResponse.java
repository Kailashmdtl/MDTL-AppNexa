package com.mdtl.appforge.runtime.dto.response;

import java.time.Instant;

/** Result of member signup/login: a member JWT (typ=member, aud=site:{appId}, 7 days). */
public record MemberAuthResponse(
        String token,
        String tokenType,
        Instant expiresAt,
        MemberResponse member) {
}
