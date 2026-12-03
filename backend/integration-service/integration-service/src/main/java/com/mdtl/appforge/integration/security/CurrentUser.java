package com.mdtl.appforge.integration.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Resolves the calling user (and tenant) from the JWT; "system" when security is off or the caller is anonymous. */
@Component
public class CurrentUser {

    public static final String SYSTEM = "system";

    public String id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return SYSTEM;
        }
        if (auth.getPrincipal() instanceof Jwt jwt && jwt.getSubject() != null) {
            return jwt.getSubject();
        }
        String name = auth.getName();
        return name == null || "anonymousUser".equals(name) ? SYSTEM : name;
    }

    /**
     * The tenant to operate on. When the JWT carries a "tenant" claim it wins, and a different
     * X-Tenant-Id header is rejected; without a JWT (local profile, tests) the header is used.
     */
    public String tenant(String headerTenant) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            String claim = jwt.getClaimAsString("tenant");
            if (StringUtils.hasText(claim)) {
                if (StringUtils.hasText(headerTenant) && !"default".equals(headerTenant) && !claim.equals(headerTenant)) {
                    throw new AccessDeniedException("X-Tenant-Id does not match the tenant of the token");
                }
                return claim;
            }
        }
        return headerTenant;
    }
}
