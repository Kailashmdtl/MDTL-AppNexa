package com.mdtl.appforge.commerce.constants;

/** Claims of site-member tokens issued by runtime-service: typ=member, aud=site:{appId}, sub=member id. */
public final class MemberTokenClaims {
    public static final String TYPE = "typ";
    public static final String MEMBER = "member";
    public static final String AUDIENCE_PREFIX = "site:";

    private MemberTokenClaims() {
    }
}
