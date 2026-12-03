package com.mdtl.appforge.identity.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/**
 * Supplies the HS256 key used to sign (and here also verify) tokens.
 * Source: APPFORGE_JWT_SECRET (min 32 bytes). Only when appforge.security.dev-random-secret=true (profile "local"
 * and tests) and no secret is set, a random key is generated at startup; tokens then die with the process and
 * other services cannot verify them.
 */
@Component
public class JwtSecretProvider {

    public static final int MIN_BYTES = 32;
    private static final Logger log = LoggerFactory.getLogger(JwtSecretProvider.class);

    private final SecretKey key;

    public JwtSecretProvider(@Value("${appforge.security.jwt-secret:}") String secret,
                             @Value("${appforge.security.dev-random-secret:false}") boolean allowRandom) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_BYTES) {
            if (!allowRandom) {
                throw new IllegalStateException(
                        "APPFORGE_JWT_SECRET must be at least 32 bytes (or run with profile 'local')");
            }
            bytes = new byte[MIN_BYTES];
            new SecureRandom().nextBytes(bytes);
            log.warn("APPFORGE_JWT_SECRET is not set: using a random in-memory signing key. Tokens are valid only "
                    + "until restart and will NOT be accepted by other services. Set APPFORGE_JWT_SECRET for real use.");
        }
        this.key = new SecretKeySpec(bytes, "HmacSHA256");
    }

    public SecretKey key() {
        return key;
    }
}
