package com.mdtl.appforge.runtime.constants;

/** Claims of site-member tokens: typ=member, aud=site:{appId}, sub=member id. */
public final class MemberTokenClaims {
    public static final String ISSUER = "appforge-runtime";
    public static final String TYPE = "typ";
    public static final String MEMBER = "member";
    public static final String AUDIENCE_PREFIX = "site:";
    public static final String TENANT = "tenant";
    public static final String EMAIL = "email";
    public static final String ROLES = "roles";

    private MemberTokenClaims() {
    }
}
