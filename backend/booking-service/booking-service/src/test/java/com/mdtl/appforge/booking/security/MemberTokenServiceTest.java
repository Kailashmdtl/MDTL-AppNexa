package com.mdtl.appforge.booking.security;

import com.mdtl.appforge.booking.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberTokenServiceTest {

    private final MemberTokenService service = new MemberTokenService(TestTokens.SECRET, false);

    @Test
    void validMemberTokenOfThisSiteIsAccepted() {
        MemberTokenService.MemberPrincipal p = service.verify(TestTokens.member(TestTokens.SECRET, 42, 7), 7L);
        assertThat(p.memberId()).isEqualTo(42L);
        assertThat(p.appId()).isEqualTo(7L);
        assertThat(p.tenantId()).isEqualTo("default");
    }

    @Test
    void tokenOfAnotherSiteIsRejected() {
        assertThatThrownBy(() -> service.verify(TestTokens.member(TestTokens.SECRET, 42, 8), 7L))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void platformTokenIsNotAMemberToken() {
        assertThatThrownBy(() -> service.verify(TestTokens.platform(TestTokens.SECRET, "u1"), 7L))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void tokenWithoutMemberTypeIsRejectedEvenWithSiteAudience() {
        String token = TestTokens.sign(TestTokens.SECRET, b -> b.subject("42").audience(List.of("site:7")));
        assertThatThrownBy(() -> service.verify(token, 7L)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void wrongSignatureExpiredMissingAndNonNumericSubjectAreRejected() {
        String other = TestTokens.member("another-test-key-0123456789-abcdefghijklmn", 42, 7);
        assertThatThrownBy(() -> service.verify(other, 7L)).isInstanceOf(UnauthorizedException.class);
        String expired = TestTokens.sign(TestTokens.SECRET, b -> b.subject("42").audience(List.of("site:7"))
                .claim("typ", "member").issuedAt(Instant.now().minusSeconds(7200))
                .expiresAt(Instant.now().minusSeconds(3600)));
        assertThatThrownBy(() -> service.verify(expired, 7L)).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> service.verify(null, 7L)).isInstanceOf(UnauthorizedException.class);
        String badSub = TestTokens.sign(TestTokens.SECRET, b -> b.subject("abc").audience(List.of("site:7"))
                .claim("typ", "member"));
        assertThatThrownBy(() -> service.verify(badSub, 7L)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void shortSecretFailsUnlessDevRandomAllowed() {
        assertThatThrownBy(() -> new MemberTokenService("short", false)).isInstanceOf(IllegalStateException.class);
        MemberTokenService dev = new MemberTokenService("", true);
        assertThatThrownBy(() -> dev.verify(TestTokens.member(TestTokens.SECRET, 1, 7), 7L))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void bearerHeaderParsing() {
        assertThat(MemberTokenService.bearer("Bearer abc")).isEqualTo("abc");
        assertThat(MemberTokenService.bearer("bearer  abc ")).isEqualTo("abc");
        assertThat(MemberTokenService.bearer("Basic abc")).isNull();
        assertThat(MemberTokenService.bearer(null)).isNull();
        assertThat(MemberTokenService.bearer("Bearer ")).isNull();
    }
}
