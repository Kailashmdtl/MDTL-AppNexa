package com.mdtl.appforge.gateway.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Every request needs a valid identity-service token, except the public paths below. The services trust the
 * X-Tenant-Id header, so it is always replaced by the tenant of the verified token: a user can never reach the data
 * of another organization by changing the header.
 */
public class GatewayAuthFilter extends OncePerRequestFilter {

    static final String TENANT_HEADER = "X-Tenant-Id";

    private static final Pattern PUBLIC = Pattern.compile("^(/actuator/health"
            + "|/[a-z]+/actuator/health"
            + "|/identity/api/v1/auth/(login|signup)"
            + "|/(runtime|commerce|booking)/api/v1/public/.+"
            + "|/integration/api/v1/hooks/.+)$");
    /** Spellings that a service could read differently from this filter. */
    private static final Pattern AMBIGUOUS = Pattern.compile("//|/\\.{1,2}(/|$)|[;\\\\]|%(2[eEfF]|5[cC]|3[bB]|25|00)");
    /** Unreserved characters never need encoding; an encoded one can only be used to hide a path. */
    private static final Pattern ENCODED_LETTER = Pattern.compile("%(3[0-9]|[46][1-9a-fA-F]|[57][0-9aA])");
    private static final Pattern TENANT_ADMIN = Pattern.compile("^/tenant/api/v1/tenants(/.*)?$");

    private final JwtDecoder decoder;
    private final String platformTenant;

    public GatewayAuthFilter(JwtDecoder decoder, String platformTenant) {
        this.decoder = decoder;
        this.platformTenant = platformTenant;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (AMBIGUOUS.matcher(path).find() || ENCODED_LETTER.matcher(path).find()) {
            reject(response, 400, "Bad Request", "Malformed path");
            return;
        }
        if (PUBLIC.matcher(path).matches()) {
            chain.doFilter(new CleanRequest(request, null), response);
            return;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            reject(response, 401, "Unauthorized", "Please sign in");
            return;
        }
        String tenant;
        try {
            Jwt jwt = decoder.decode(header.substring(7).trim());
            tenant = jwt.getClaimAsString("tenant");
            // Site member tokens are signed with the same secret but have no platform roles.
            if (tenant == null || tenant.isBlank() || jwt.getClaimAsString("username") == null
                    || !jwt.hasClaim("roles")) {
                throw new JwtException("Not a platform token");
            }
        } catch (JwtException e) {
            reject(response, 401, "Unauthorized", "Your session has expired. Please sign in again");
            return;
        }
        if (TENANT_ADMIN.matcher(path).matches() && !platformTenant.equals(tenant)) {
            reject(response, 403, "Forbidden", "Only platform administrators can manage organizations");
            return;
        }
        chain.doFilter(new CleanRequest(request, tenant), response);
    }

    private static void reject(HttpServletResponse response, int status, String error, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status
                + ",\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
    }

    /** Hides client-sent forwarding headers and, for signed-in users, fixes the tenant header. */
    private static final class CleanRequest extends HttpServletRequestWrapper {

        private final String tenant;

        CleanRequest(HttpServletRequest request, String tenant) {
            super(request);
            this.tenant = tenant;
        }

        private static boolean hidden(String name) {
            String n = name.toLowerCase(Locale.ROOT);
            return n.equals("forwarded") || n.startsWith("x-forwarded-") || n.equals("x-real-ip");
        }

        private boolean fixed(String name) {
            return tenant != null && TENANT_HEADER.equalsIgnoreCase(name);
        }

        @Override
        public String getHeader(String name) {
            return hidden(name) ? null : fixed(name) ? tenant : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (hidden(name)) {
                return Collections.emptyEnumeration();
            }
            return fixed(name) ? Collections.enumeration(List.of(tenant)) : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>();
            for (String n : Collections.list(super.getHeaderNames())) {
                if (!hidden(n) && !fixed(n)) {
                    names.add(n);
                }
            }
            if (tenant != null) {
                names.add(TENANT_HEADER);
            }
            return Collections.enumeration(names);
        }
    }
}
