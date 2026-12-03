package com.mdtl.appforge.identity.service;

import com.mdtl.appforge.identity.dto.request.LoginRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.entity.RoleEntity;
import com.mdtl.appforge.identity.entity.UserEntity;
import com.mdtl.appforge.identity.exception.AuthenticationFailedException;
import com.mdtl.appforge.identity.mapper.UserMapper;
import com.mdtl.appforge.identity.repository.UserRepository;
import com.mdtl.appforge.identity.security.JwtTokenService;
import com.mdtl.appforge.identity.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserRepository repository;
    private AuthServiceImpl service;
    private String secret;

    @BeforeEach
    void setUp() {
        // Random per run: no secret is ever written to a file.
        byte[] raw = new byte[48];
        new SecureRandom().nextBytes(raw);
        secret = Base64.getEncoder().encodeToString(raw);
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtTokenService tokens = new JwtTokenService(
                NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build(), 60);
        repository = mock(UserRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new AuthServiceImpl(repository, new UserMapper(), encoder, tokens);
    }

    @Test
    void loginReturnsTokenThatDecodesWithTheSameSecret() {
        when(repository.findByTenantIdAndUsernameIgnoreCase("t1", "jane")).thenReturn(Optional.of(user(true)));

        LoginResponse r = service.login("t1", new LoginRequest("jane", "secretPw1"));

        assertThat(r.tokenType()).isEqualTo("Bearer");
        assertThat(r.expiresIn()).isEqualTo(3600);
        // Decode exactly the way every other service does (see SecurityConfig).
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        Jwt jwt = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
                .decode(r.accessToken());
        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("username")).isEqualTo("jane");
        assertThat(jwt.getClaimAsString("tenant")).isEqualTo("t1");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ADMIN");
        assertThat(r.user().lastLoginAt()).isNotNull();
    }

    @Test
    void wrongPasswordIs401() {
        when(repository.findByTenantIdAndUsernameIgnoreCase("t1", "jane")).thenReturn(Optional.of(user(true)));
        assertThatThrownBy(() -> service.login("t1", new LoginRequest("jane", "nope12345")))
                .isInstanceOf(AuthenticationFailedException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void unknownUserIs401() {
        when(repository.findByTenantIdAndUsernameIgnoreCase("t1", "ghost")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.login("t1", new LoginRequest("ghost", "secretPw1")))
                .isInstanceOf(AuthenticationFailedException.class);
    }

    @Test
    void disabledUserCannotLogin() {
        when(repository.findByTenantIdAndUsernameIgnoreCase("t1", "jane")).thenReturn(Optional.of(user(false)));
        assertThatThrownBy(() -> service.login("t1", new LoginRequest("jane", "secretPw1")))
                .isInstanceOf(AuthenticationFailedException.class).hasMessageContaining("disabled");
    }

    private UserEntity user(boolean enabled) {
        UserEntity e = new UserEntity();
        e.setId(42L);
        e.setTenantId("t1");
        e.setUsername("jane");
        e.setPasswordHash(encoder.encode("secretPw1"));
        e.setEnabled(enabled);
        RoleEntity admin = new RoleEntity();
        admin.setCode("ADMIN");
        e.setRoles(Set.of(admin));
        return e;
    }
}
