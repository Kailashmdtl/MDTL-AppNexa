package com.mdtl.appforge.runtime.config;

import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.security.MemberTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberTokenSecurityTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef-test";

    @Test
    void memberTokenIsRejectedByPlatformDecoder() {
        MemberTokenService tokens = new MemberTokenService(SECRET, false);
        String token = tokens.issue(7L, 5L, "t1", "a@b.c", List.of("MEMBER")).token();
        JwtDecoder platform = new SecurityConfig().jwtDecoder(SECRET);

        assertThatThrownBy(() -> platform.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void memberTokenVerifiesOnlyForItsSiteAndTenant() {
        MemberTokenService tokens = new MemberTokenService(SECRET, false);
        MemberTokenService.Issued issued = tokens.issue(7L, 5L, "t1", "a@b.c", List.of("MEMBER"));

        assertThat(issued.expiresAt()).isAfter(java.time.Instant.now().plus(java.time.Duration.ofDays(6)));
        assertThat(tokens.verify(issued.token(), 5L, "t1").memberId()).isEqualTo(7L);
        assertThatThrownBy(() -> tokens.verify(issued.token(), 6L, "t1"))
                .isInstanceOf(PublicAccessException.class)
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        assertThatThrownBy(() -> tokens.verify(issued.token(), 5L, "t2")).isInstanceOf(PublicAccessException.class);
        assertThatThrownBy(() -> new MemberTokenService("x".repeat(40), false).verify(issued.token(), 5L, "t1"))
                .isInstanceOf(PublicAccessException.class);
    }

    @Test
    void shortSecretFailsUnlessDevRandomAllowed() {
        assertThatThrownBy(() -> new MemberTokenService("short", false)).isInstanceOf(IllegalStateException.class);
        assertThat(new MemberTokenService("", true)).isNotNull();
    }

    @Test
    void bearerHeaderIsIgnoredOnPublicPathsOnly() {
        MockHttpServletRequest pub = new MockHttpServletRequest("GET", "/api/v1/public/sites/x/members/me");
        pub.addHeader("Authorization", "Bearer abc");
        MockHttpServletRequest admin = new MockHttpServletRequest("GET", "/api/v1/runtime/apps/5/members");
        admin.addHeader("Authorization", "Bearer abc");

        assertThat(SecurityConfig.platformTokenResolver().resolve(pub)).isNull();
        assertThat(SecurityConfig.platformTokenResolver().resolve(admin)).isEqualTo("abc");
    }
}
