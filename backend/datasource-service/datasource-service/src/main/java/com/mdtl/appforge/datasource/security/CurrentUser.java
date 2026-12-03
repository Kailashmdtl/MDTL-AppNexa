package com.mdtl.appforge.datasource.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Resolves the id of the calling user from the JWT; "system" when security is off or the caller is anonymous. */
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
}
