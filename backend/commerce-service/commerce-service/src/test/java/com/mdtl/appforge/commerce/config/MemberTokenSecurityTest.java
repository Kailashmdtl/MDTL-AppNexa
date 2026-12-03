package com.mdtl.appforge.commerce.config;

import com.mdtl.appforge.commerce.exception.PublicAccessException;
import com.mdtl.appforge.commerce.security.CartTokens;
import com.mdtl.appforge.commerce.security.MemberTokenVerifier;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberTokenSecurityTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef-test";

    private static String token(String secret, String typ, String aud, String sub, Instant exp) {
        JwtEncoder enc = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder().subject(sub).issuedAt(exp.minus(Duration.ofDays(8)))
                .expiresAt(exp);
        if (aud != null) {
            claims.audience(List.of(aud));
        }
        if (typ != null) {
            claims.claim("typ", typ);
        }
        claims.claim("roles", List.of("MEMBER"));
        return enc.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
                .getTokenValue();
    }

    private static String member(long appId) {
        return token(SECRET, "member", "site:" + appId, "7", Instant.now().plus(Duration.ofDays(7)));
    }

    @Test
    void memberTokenOfTheSiteIsAccepted() {
        MemberTokenVerifier v = new MemberTokenVerifier(SECRET, false);
        assertThat(v.verify(member(5L), 5L).memberId()).isEqualTo(7L);
    }

    @Test
    void wrongSiteTypeSignatureOrExpiryIsRejected() {
        MemberTokenVerifier v = new MemberTokenVerifier(SECRET, false);
        Instant later = Instant.now().plus(Duration.ofDays(1));
        assertUnauthorized(() -> v.verify(member(5L), 6L));
        assertUnauthorized(() -> v.verify(token(SECRET, null, "site:5", "7", later), 5L));
        assertUnauthorized(() -> v.verify(token(SECRET, "member", null, "7", later), 5L));
        assertUnauthorized(() -> v.verify(token(SECRET, "member", "site:5", "abc", later), 5L));
        assertUnauthorized(() -> v.verify(token("y".repeat(40), "member", "site:5", "7", later), 5L));
        assertUnauthorized(() -> v.verify(token(SECRET, "member", "site:5", "7",
                Instant.now().minus(Duration.ofHours(1))), 5L));
        assertUnauthorized(() -> v.verify(null, 5L));
    }

    @Test
    void memberTokenIsRejectedOnAdminEndpoints() {
        JwtDecoder platform = new SecurityConfig().jwtDecoder(SECRET);
        assertThatThrownBy(() -> platform.decode(member(5L))).isInstanceOf(JwtValidationException.class);
        // A platform token (no typ, no site audience) passes.
        String platformToken = token(SECRET, null, null, "user-1", Instant.now().plus(Duration.ofHours(1)));
        assertThat(platform.decode(platformToken).getSubject()).isEqualTo("user-1");
    }

    @Test
    void rolesClaimMapsToRoleAuthorities() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("u").claim("roles", List.of("ADMIN"))
                .build();
        assertThat(SecurityConfig.rolesConverter().convert(jwt).getAuthorities())
                .extracting(a -> a.getAuthority()).contains("ROLE_ADMIN");
    }

    @Test
    void bearerHeaderIsIgnoredOnPublicPathsOnly() {
        MockHttpServletRequest pub = new MockHttpServletRequest("GET", "/api/v1/public/apps/5/my/orders");
        pub.addHeader("Authorization", "Bearer abc");
        MockHttpServletRequest admin = new MockHttpServletRequest("GET", "/api/v1/commerce/apps/5/orders");
        admin.addHeader("Authorization", "Bearer abc");
        assertThat(SecurityConfig.platformTokenResolver().resolve(pub)).isNull();
        assertThat(SecurityConfig.platformTokenResolver().resolve(admin)).isEqualTo("abc");
        assertThat(MemberTokenVerifier.bearer("Bearer xyz")).isEqualTo("xyz");
        assertThat(MemberTokenVerifier.bearer("Basic xyz")).isNull();
    }

    @Test
    void shortSecretFailsUnlessDevRandomAllowed() {
        assertThatThrownBy(() -> new MemberTokenVerifier("short", false)).isInstanceOf(IllegalStateException.class);
        assertThat(new MemberTokenVerifier("", true)).isNotNull();
    }

    @Test
    void cartTokensAreRandomAndOnlyHashesAreCompared() {
        String a = CartTokens.newToken();
        String b = CartTokens.newToken();
        assertThat(a).isNotEqualTo(b).hasSizeGreaterThanOrEqualTo(43);
        String hash = CartTokens.hash(a);
        assertThat(hash).hasSize(64).doesNotContain(a);
        assertThat(CartTokens.matches(a, hash)).isTrue();
        assertThat(CartTokens.matches(b, hash)).isFalse();
        assertThat(CartTokens.matches(null, hash)).isFalse();
        assertThat(CartTokens.matches(a, "not-hex")).isFalse();
    }

    private static void assertUnauthorized(Runnable r) {
        assertThatThrownBy(r::run).isInstanceOf(PublicAccessException.class)
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
