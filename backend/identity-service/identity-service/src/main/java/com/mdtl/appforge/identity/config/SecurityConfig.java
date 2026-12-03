package com.mdtl.appforge.identity.config;

import com.mdtl.appforge.identity.constants.ApiPaths;
import com.mdtl.appforge.identity.constants.JwtClaims;
import com.mdtl.appforge.identity.constants.RoleCode;
import com.mdtl.appforge.identity.security.JwtSecretProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.Customizer;

/**
 * Stateless JWT (HS256). identity-service both issues and validates tokens signed with APPFORGE_JWT_SECRET.
 * The "roles" claim becomes authorities ROLE_x. Write operations on users need ROLE_ADMIN.
 * appforge.security.enabled=false (profile "local") permits every request; a bearer token, if sent, is still
 * read so /auth/me works.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${appforge.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)));

        if (!securityEnabled) {
            http.authorizeHttpRequests(a -> a.anyRequest().permitAll());
            return http.build();
        }
        String admin = RoleCode.ADMIN.name();
        http.authorizeHttpRequests(a -> a
                .requestMatchers(ApiPaths.PUBLIC_PATHS).permitAll()
                .requestMatchers(HttpMethod.POST, ApiPaths.USERS, ApiPaths.USERS + "/**").hasRole(admin)
                .requestMatchers(HttpMethod.PUT, ApiPaths.USERS + "/**").hasRole(admin)
                .requestMatchers(HttpMethod.PATCH, ApiPaths.USERS + "/**").hasRole(admin)
                .requestMatchers(HttpMethod.DELETE, ApiPaths.USERS + "/**").hasRole(admin)
                .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(JwtClaims.ROLES);
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    JwtEncoder jwtEncoder(JwtSecretProvider secrets) {
        return NimbusJwtEncoder.withSecretKey(secrets.key()).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder(JwtSecretProvider secrets) {
        return NimbusJwtDecoder.withSecretKey(secrets.key()).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
