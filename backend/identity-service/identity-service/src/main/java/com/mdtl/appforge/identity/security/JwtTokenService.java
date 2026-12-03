package com.mdtl.appforge.identity.security;

import com.mdtl.appforge.identity.constants.JwtClaims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Issues HS256 access tokens: sub = user id, claims username, tenant, roles. */
@Component
public class JwtTokenService {

    private final JwtEncoder encoder;
    private final Duration ttl;

    public JwtTokenService(JwtEncoder encoder,
                           @Value("${appforge.security.token-ttl-minutes:480}") long ttlMinutes) {
        this.encoder = encoder;
        this.ttl = Duration.ofMinutes(ttlMinutes);
    }

    public String issue(Long userId, String username, String tenantId, List<String> roles) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtClaims.ISSUER)
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim(JwtClaims.USERNAME, username)
                .claim(JwtClaims.TENANT, tenantId)
                .claim(JwtClaims.ROLES, roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long ttlSeconds() {
        return ttl.toSeconds();
    }
}
