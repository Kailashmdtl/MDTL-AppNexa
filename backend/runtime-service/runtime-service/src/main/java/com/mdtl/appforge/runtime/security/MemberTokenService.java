package com.mdtl.appforge.runtime.security;

import com.mdtl.appforge.runtime.constants.MemberTokenClaims;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Issues and verifies site-member tokens (HS256, APPFORGE_JWT_SECRET, min 32 bytes):
 * sub = member id, aud = site:{appId}, typ = member, tenant, email, roles; valid 7 days.
 * Only with appforge.security.dev-random-secret=true (profile "local" and tests) and no secret set,
 * a random key is generated at startup (tokens die with the process).
 */
@Component
public class MemberTokenService {

    public static final Duration TTL = Duration.ofDays(7);
    private static final int MIN_BYTES = 32;
    private static final Logger log = LoggerFactory.getLogger(MemberTokenService.class);

    private final JwtEncoder encoder;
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
            log.warn("APPFORGE_JWT_SECRET is not set: site-member tokens use a random in-memory key and are valid "
                    + "only until restart. Set APPFORGE_JWT_SECRET for real use.");
        }
        SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new com.nimbusds.jose.jwk.source.ImmutableSecret<>(key));
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    public record Issued(String token, Instant expiresAt) {
    }

    /** Verified member identity taken from a token. */
    public record MemberPrincipal(Long memberId, Long appId, String tenantId, List<String> roles) {
    }

    public Issued issue(Long memberId, Long appId, String tenantId, String email, List<String> roles) {
        Instant now = Instant.now();
        Instant exp = now.plus(TTL);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(MemberTokenClaims.ISSUER)
                .subject(String.valueOf(memberId))
                .audience(List.of(MemberTokenClaims.AUDIENCE_PREFIX + appId))
                .issuedAt(now)
                .expiresAt(exp)
                .claim(MemberTokenClaims.TYPE, MemberTokenClaims.MEMBER)
                .claim(MemberTokenClaims.TENANT, tenantId)
                .claim(MemberTokenClaims.EMAIL, email)
                .claim(MemberTokenClaims.ROLES, roles)
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new Issued(token, exp);
    }

    /**
     * Verifies a member token for the given site. Platform tokens (no typ=member), expired tokens, bad signatures
     * and tokens of another site or tenant are rejected with 401.
     */
    public MemberPrincipal verify(String token, Long appId, String tenantId) {
        Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (JwtException e) {
            throw PublicAccessException.unauthorized("Invalid or expired member token");
        }
        List<String> aud = jwt.getAudience();
        if (!MemberTokenClaims.MEMBER.equals(jwt.getClaimAsString(MemberTokenClaims.TYPE))
                || aud == null || !aud.contains(MemberTokenClaims.AUDIENCE_PREFIX + appId)
                || !tenantId.equals(jwt.getClaimAsString(MemberTokenClaims.TENANT))) {
            throw PublicAccessException.unauthorized("Token is not a member token of this site");
        }
        List<String> roles = jwt.getClaimAsStringList(MemberTokenClaims.ROLES);
        try {
            return new MemberPrincipal(Long.valueOf(jwt.getSubject()), appId, tenantId,
                    roles == null ? List.of() : roles);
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
