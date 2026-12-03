package com.mdtl.appforge.workflow.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Resolves the calling user from the JWT; "system" when security is off or the caller is anonymous.
 * {@link #resolve(String, String)} lets endpoints accept ?userId=&roles= when no JWT is present (security disabled).
 */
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

    /** Role names without the ROLE_ prefix. */
    public Set<String> roles() {
        Set<String> roles = new LinkedHashSet<>();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return roles;
        }
        for (GrantedAuthority a : auth.getAuthorities()) {
            String name = a.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                roles.add(name.substring(5));
            }
        }
        return roles;
    }

    public boolean hasJwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Jwt;
    }

    /** The JWT wins; otherwise the given parameters (only meaningful when security is disabled). */
    public Caller resolve(String userIdParam, String rolesParam) {
        if (hasJwt() || !StringUtils.hasText(userIdParam)) {
            Set<String> roles = roles();
            if (!hasJwt() && StringUtils.hasText(rolesParam)) {
                roles = parseRoles(rolesParam);
            }
            return new Caller(id(), roles);
        }
        return new Caller(userIdParam.trim(), parseRoles(rolesParam));
    }

    static Set<String> parseRoles(String csv) {
        Set<String> roles = new LinkedHashSet<>();
        if (StringUtils.hasText(csv)) {
            Arrays.stream(csv.split(",")).map(String::trim).filter(StringUtils::hasText)
                    .map(r -> r.startsWith("ROLE_") ? r.substring(5) : r).forEach(roles::add);
        }
        return roles;
    }
}
