package com.mdtl.appforge.booking.security;

import com.mdtl.appforge.booking.constants.MemberTokenClaims;
import com.mdtl.appforge.booking.exception.UnauthorizedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.List;

/**
 * Verifies site-member tokens issued by runtime-service: HS256 with APPFORGE_JWT_SECRET, typ=member,
 * aud=site:{appId}, sub=member id. Only with appforge.security.dev-random-secret=true (profile "local", tests) and no
 * secret set, a random key is used (then no real member token verifies).
 */
@Component
public class MemberTokenService {

    private static final int MIN_BYTES = 32;
    private static final Logger log = LoggerFactory.getLogger(MemberTokenService.class);

    private final JwtDecoder decoder;

    public MemberTokenService(@Value("${appforge.security.jwt-secret:}") String secret,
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
        SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Verified member identity. tenantId may be null when the token has no tenant claim. */
    public record MemberPrincipal(Long memberId, Long appId, String tenantId) {
    }

    /** 401 for missing, expired, badly signed, platform (non-member) and other-site tokens. */
    public MemberPrincipal verify(String token, Long appId) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("A site member token is required");
        }
        Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (JwtException e) {
            throw new UnauthorizedException("Invalid or expired member token");
        }
        List<String> aud = jwt.getAudience();
        if (!MemberTokenClaims.MEMBER.equals(jwt.getClaimAsString(MemberTokenClaims.TYPE))
                || aud == null || !aud.contains(MemberTokenClaims.AUDIENCE_PREFIX + appId)) {
            throw new UnauthorizedException("Token is not a member token of this site");
        }
        try {
            return new MemberPrincipal(Long.valueOf(jwt.getSubject()), appId, jwt.getClaimAsString("tenant"));
        } catch (NumberFormatException | NullPointerException e) {
            throw new UnauthorizedException("Invalid member token");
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
