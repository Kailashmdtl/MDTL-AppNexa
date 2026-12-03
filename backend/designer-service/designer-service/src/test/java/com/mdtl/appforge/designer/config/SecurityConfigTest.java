package com.mdtl.appforge.designer.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    @Test
    void memberTokensAreRejected() {
        Jwt member = Jwt.withTokenValue("t").header("alg", "HS256").subject("1").claim("typ", "member")
                .issuedAt(Instant.now()).build();
        Jwt user = Jwt.withTokenValue("t").header("alg", "HS256").subject("1").claim("roles", "ADMIN")
                .issuedAt(Instant.now()).build();

        assertThat(SecurityConfig.rejectMemberTokens().validate(member).hasErrors()).isTrue();
        assertThat(SecurityConfig.rejectMemberTokens().validate(user).hasErrors()).isFalse();
    }
}
