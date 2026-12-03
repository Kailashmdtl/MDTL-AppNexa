package com.mdtl.appforge.runtime.config;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.constants.MemberTokenClaims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Stateless JWT (HS256) security. Platform tokens are issued by identity-service and signed with APPFORGE_JWT_SECRET.
 * Claim "roles" is mapped to ROLE_x authorities. appforge.security.enabled=false (profile "local") opens everything.
 * /api/v1/public/** is open; there the Authorization header is NOT read by Spring Security (it may carry a
 * site-member token, verified by MemberTokenService). Member tokens (typ=member / aud=site:*) are rejected on every
 * other endpoint.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${appforge.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (!securityEnabled) {
            http.authorizeHttpRequests(a -> a.anyRequest().permitAll());
            return http.build();
        }
        http.authorizeHttpRequests(a -> a
                        .requestMatchers(ApiPaths.PUBLIC_PATHS).permitAll()
                        .requestMatchers(ApiPaths.PUBLIC + "/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(platformTokenResolver())
                        .jwt(j -> j.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /** Ignores the Authorization header on public endpoints (member tokens are checked there by the service). */
    static BearerTokenResolver platformTokenResolver() {
        DefaultBearerTokenResolver delegate = new DefaultBearerTokenResolver();
        return request -> {
            String path = request.getRequestURI().substring(request.getContextPath().length());
            return path.startsWith(ApiPaths.PUBLIC + "/") ? null : delegate.resolve(request);
        };
    }

    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    @ConditionalOnProperty(name = "appforge.security.enabled", havingValue = "true", matchIfMissing = true)
    JwtDecoder jwtDecoder(@Value("${appforge.security.jwt-secret:}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "APPFORGE_JWT_SECRET must be at least 32 bytes (or run with profile 'local')");
        }
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefault(),
                rejectMemberTokens()));
        return decoder;
    }

    /** BCrypt for site-member passwords. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Site-member tokens are never valid platform tokens. */
    static OAuth2TokenValidator<Jwt> rejectMemberTokens() {
        return jwt -> {
            List<String> aud = jwt.getAudience();
            boolean member = MemberTokenClaims.MEMBER.equals(jwt.getClaimAsString(MemberTokenClaims.TYPE))
                    || (aud != null && aud.stream().anyMatch(a -> a.startsWith(MemberTokenClaims.AUDIENCE_PREFIX)));
            return member
                    ? OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token",
                    "Site member tokens are not accepted here", null))
                    : OAuth2TokenValidatorResult.success();
        };
    }
}
