package com.mdtl.appforge.datasource;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

/** Registered in META-INF/spring.factories: gives every test context a fresh random AES key. */
public class TestEncryptionKeyInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    public static String randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    @Override
    public void initialize(ConfigurableApplicationContext ctx) {
        ctx.getEnvironment().getPropertySources().addFirst(
                new MapPropertySource("testEncryptionKey", Map.of("appforge.encryption.key", randomKey())));
    }
}
