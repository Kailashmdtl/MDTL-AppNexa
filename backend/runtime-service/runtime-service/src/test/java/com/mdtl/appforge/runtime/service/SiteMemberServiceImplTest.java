package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.dto.request.MemberRequests;
import com.mdtl.appforge.runtime.constants.CmsEnums.MemberStatus;
import com.mdtl.appforge.runtime.dto.response.MemberAuthResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.entity.SiteMemberEntity;
import com.mdtl.appforge.runtime.exception.DuplicateResourceException;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.mapper.CmsMapper;
import com.mdtl.appforge.runtime.repository.SiteMemberRepository;
import com.mdtl.appforge.runtime.security.MemberTokenService;
import com.mdtl.appforge.runtime.security.RateLimiter;
import com.mdtl.appforge.runtime.service.impl.SiteMemberServiceImpl;
import com.mdtl.appforge.runtime.service.impl.SiteResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SiteMemberServiceImplTest {

    private SiteMemberRepository repository;
    private SiteMemberServiceImpl service;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final MemberTokenService tokens = new MemberTokenService("", true);

    @BeforeEach
    void setUp() {
        repository = mock(SiteMemberRepository.class);
        SiteResolver resolver = mock(SiteResolver.class);
        DeploymentEntity d = new DeploymentEntity();
        d.setApplicationId(5L);
        when(resolver.active("t1", "shop")).thenReturn(d);
        when(repository.save(any())).thenAnswer(inv -> {
            SiteMemberEntity m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId(9L);
            }
            return m;
        });
        service = new SiteMemberServiceImpl(repository, resolver, tokens, encoder, RateLimiter.of(10,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC)), new CmsMapper(JsonMapper.builder().build()));
    }

    @Test
    void signupHashesPasswordAndReturnsMemberToken() {
        MemberAuthResponse r = service.signup("t1", "shop",
                new MemberRequests.Signup("Ann@Example.com", "secret123", "Ann"), "1.1.1.1");

        assertThat(r.token()).isNotBlank();
        assertThat(r.member().email()).isEqualTo("ann@example.com");
        assertThat(r.member().roles()).containsExactly("MEMBER");
        assertThat(r.member().status()).isEqualTo("ACTIVE");
        assertThat(tokens.verify(r.token(), 5L, "t1").memberId()).isEqualTo(9L);
        verify(repository).save(argThat(m -> encoder.matches("secret123", m.getPasswordHash())
                && !m.getPasswordHash().contains("secret123")));
    }

    @Test
    void signupDuplicateEmailIs409() {
        when(repository.existsByTenantIdAndAppIdAndEmail("t1", 5L, "ann@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.signup("t1", "shop",
                new MemberRequests.Signup("ann@example.com", "secret123", null), "ip"))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void loginChecksPasswordAndStatusThenMeWorksWithToken() {
        SiteMemberEntity m = member(MemberStatus.ACTIVE);
        when(repository.findByTenantIdAndAppIdAndEmail("t1", 5L, "ann@example.com")).thenReturn(Optional.of(m));
        when(repository.findByIdAndTenantIdAndAppId(9L, "t1", 5L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> service.login("t1", "shop", new MemberRequests.Login("ann@example.com", "wrong"), "ip"))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        MemberAuthResponse r = service.login("t1", "shop", new MemberRequests.Login("ANN@example.com", "secret123"), "ip");
        assertThat(m.getLastLoginAt()).isNotNull();
        assertThat(service.me("t1", "shop", "Bearer " + r.token()).email()).isEqualTo("ann@example.com");

        assertThatThrownBy(() -> service.me("t1", "shop", null))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        m.setStatus("BLOCKED");
        assertThatThrownBy(() -> service.me("t1", "shop", "Bearer " + r.token()))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.login("t1", "shop", new MemberRequests.Login("ann@example.com", "secret123"), "ip"))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void loginIsRateLimitedPerIp() {
        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> service.login("t1", "shop", new MemberRequests.Login("x@y.z", "nope"), "2.2.2.2"))
                    .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        }
        assertThatThrownBy(() -> service.login("t1", "shop", new MemberRequests.Login("x@y.z", "nope"), "2.2.2.2"))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        // another IP is not affected
        assertThatThrownBy(() -> service.login("t1", "shop", new MemberRequests.Login("x@y.z", "nope"), "3.3.3.3"))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void changeStatusBlocksMember() {
        SiteMemberEntity m = member(MemberStatus.ACTIVE);
        when(repository.findByIdAndTenantIdAndAppId(9L, "t1", 5L)).thenReturn(Optional.of(m));
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.changeStatus("t1", 5L, 9L, new MemberRequests.StatusChange(MemberStatus.BLOCKED)).status())
                .isEqualTo("BLOCKED");
    }

    private SiteMemberEntity member(MemberStatus status) {
        SiteMemberEntity m = new SiteMemberEntity();
        m.setId(9L);
        m.setTenantId("t1");
        m.setAppId(5L);
        m.setEmail("ann@example.com");
        m.setPasswordHash(encoder.encode("secret123"));
        m.setStatus(status.name());
        m.setRolesJson("[\"MEMBER\"]");
        return m;
    }
}
