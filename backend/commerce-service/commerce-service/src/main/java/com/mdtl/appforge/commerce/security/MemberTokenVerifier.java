package com.mdtl.appforge.commerce.security;

import com.mdtl.appforge.commerce.constants.MemberTokenClaims;
import com.mdtl.appforge.commerce.exception.PublicAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.List;

/**
 * Verifies site-member tokens issued by runtime-service (HS256, APPFORGE_JWT_SECRET): typ=member,
 * aud contains site:{appId}, sub = numeric member id, not expired. Anything else is a 401.
 * Only with appforge.security.dev-random-secret=true (profile "local" and tests) and no secret set, a random key is
 * used, so no member token verifies (member-only endpoints answer 401).
 */
@Component
public class MemberTokenVerifier {

    private static final int MIN_BYTES = 32;
    private static final Logger log = LoggerFactory.getLogger(MemberTokenVerifier.class);

    private final JwtDecoder decoder;

    public MemberTokenVerifier(@Value("${appforge.security.jwt-secret:}") String secret,
                               @Value("${appforge.security.dev-random-secret:false}") boolean allowRandom) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_BYTES) {
            if (!allowRandom) {
                throw new IllegalStateException(
                        "APPFORGE_JWT_SECRET must be at least 32 bytes (or run with profile 'local')");
            }
            bytes = new byte[MIN_BYTES];
            new SecureRandom().nextBytes(bytes);
            log.warn("APPFORGE_JWT_SECRET is not set: site-member tokens cannot be verified until it is set.");
        }
        this.decoder = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(bytes, "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Verified member identity. */
    public record MemberPrincipal(Long memberId, Long appId, String email) {
    }

    public MemberPrincipal verify(String token, Long appId) {
        if (token == null || token.isBlank()) {
            throw PublicAccessException.unauthorized("Member token required");
        }
        Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (JwtException e) {
            throw PublicAccessException.unauthorized("Invalid or expired member token");
        }
        List<String> aud = jwt.getAudience();
        if (!MemberTokenClaims.MEMBER.equals(jwt.getClaimAsString(MemberTokenClaims.TYPE))
                || aud == null || !aud.contains(MemberTokenClaims.AUDIENCE_PREFIX + appId)) {
            throw PublicAccessException.unauthorized("Token is not a member token of this site");
        }
        try {
            return new MemberPrincipal(Long.valueOf(jwt.getSubject()), appId, jwt.getClaimAsString("email"));
        } catch (NumberFormatException e) {
            throw PublicAccessException.unauthorized("Invalid member token");
        }
    }

    /** "Bearer xyz" to "xyz"; null when absent or not a bearer header. */
    public static String bearer(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String t = authorization.substring(7).trim();
        return t.isEmpty() ? null : t;
    }
}
