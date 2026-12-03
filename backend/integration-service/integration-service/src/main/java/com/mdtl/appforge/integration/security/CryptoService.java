package com.mdtl.appforge.integration.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM encryption for secrets at rest (webhook signing secrets, connector credentials).
 * Key = Base64 of 32 bytes from APPFORGE_ENCRYPTION_KEY. Stored format: "v1:" + Base64(iv[12] || ciphertext+tag).
 */
@Component
public class CryptoService {

    private static final Logger log = LoggerFactory.getLogger(CryptoService.class);
    private static final String PREFIX = "v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKeySpec key;

    @Autowired
    public CryptoService(@Value("${appforge.integration.encryption-key:}") String base64Key,
                         @Value("${appforge.integration.allow-ephemeral-key:false}") boolean allowEphemeral) {
        this.key = resolveKey(base64Key, allowEphemeral);
    }

    /** For tests: use the given raw 32-byte key. */
    public CryptoService(byte[] rawKey) {
        this.key = new SecretKeySpec(checkLength(rawKey), "AES");
    }

    public static byte[] randomKey() {
        byte[] k = new byte[32];
        RANDOM.nextBytes(k);
        return k;
    }

    public String encrypt(String plain) {
        if (plain == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, requireKey(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + ct.length)
                    .put(iv).put(ct).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Encryption failed", e);
        }
    }

    public String decrypt(String stored) {
        if (stored == null) {
            return null;
        }
        if (!stored.startsWith(PREFIX)) {
            throw new IllegalStateException("Unknown secret format");
        }
        try {
            byte[] all = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, requireKey(), new GCMParameterSpec(TAG_BITS, all, 0, IV_BYTES));
            return new String(cipher.doFinal(all, IV_BYTES, all.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Stored secret cannot be decrypted (wrong APPFORGE_ENCRYPTION_KEY?)", e);
        }
    }

    private SecretKeySpec requireKey() {
        if (key == null) {
            throw new IllegalStateException("APPFORGE_ENCRYPTION_KEY is not configured (Base64 of 32 bytes)");
        }
        return key;
    }

    private static SecretKeySpec resolveKey(String base64Key, boolean allowEphemeral) {
        if (StringUtils.hasText(base64Key)) {
            return new SecretKeySpec(checkLength(Base64.getDecoder().decode(base64Key.trim())), "AES");
        }
        if (allowEphemeral) {
            log.warn("APPFORGE_ENCRYPTION_KEY not set: using a random in-memory key; stored secrets are lost on restart");
            return new SecretKeySpec(randomKey(), "AES");
        }
        log.warn("APPFORGE_ENCRYPTION_KEY not set: secrets cannot be stored until it is configured");
        return null;
    }

    private static byte[] checkLength(byte[] k) {
        if (k.length != 32) {
            throw new IllegalStateException("APPFORGE_ENCRYPTION_KEY must decode to exactly 32 bytes");
        }
        return k;
    }
}
