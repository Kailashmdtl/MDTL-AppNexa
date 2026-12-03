package com.mdtl.appforge.booking.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

/** Issues HS256 test tokens the way runtime-service (members) and identity-service (platform) do. */
public final class TestTokens {

    /** Test-only key material (not a real secret). */
    public static final String SECRET = "test-only-signing-key-0123456789-abcdefghij";

    private TestTokens() {
    }

    public static String sign(String secret, Consumer<JwtClaimsSet.Builder> claims) {
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        JwtClaimsSet.Builder b = JwtClaimsSet.builder().issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofHours(1)));
        claims.accept(b);
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), b.build()))
                .getTokenValue();
    }

    public static String member(String secret, long memberId, long appId) {
        return sign(secret, b -> b.subject(String.valueOf(memberId)).audience(List.of("site:" + appId))
                .claim("typ", "member").claim("tenant", "default").claim("roles", List.of("MEMBER")));
    }

    public static String platform(String secret, String userId) {
        return sign(secret, b -> b.subject(userId).claim("roles", List.of("ADMIN")));
    }
}
