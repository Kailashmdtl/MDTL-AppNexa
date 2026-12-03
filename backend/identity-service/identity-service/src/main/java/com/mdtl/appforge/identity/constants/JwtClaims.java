package com.mdtl.appforge.identity.constants;

/** Claim names in tokens issued by identity-service. Every other service reads these. Subject = user id. */
public final class JwtClaims {
    public static final String ISSUER = "appforge-identity";
    public static final String USERNAME = "username";
    public static final String TENANT = "tenant";
    public static final String ROLES = "roles";

    private JwtClaims() {
    }
}
