package com.mdtl.appforge.datasource.security;

import com.mdtl.appforge.datasource.exception.EncryptionNotConfiguredException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM encryption of datasource secrets. Key = APPFORGE_ENCRYPTION_KEY (base64 of 32 bytes).
 * Stored format: base64(12-byte IV + ciphertext + 16-byte tag). The key is only required when a secret is used.
 */
@Component
public class SecretCipher {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;
    private final String keyProblem;

    public SecretCipher(@Value("${appforge.encryption.key:}") String base64Key) {
        SecretKeySpec k = null;
        String problem = null;
        if (base64Key == null || base64Key.isBlank()) {
            problem = "APPFORGE_ENCRYPTION_KEY is not set; it is required to store datasource secrets "
                    + "(base64 of 32 random bytes)";
        } else {
            try {
                byte[] raw = Base64.getDecoder().decode(base64Key.trim());
                if (raw.length != 32) {
                    problem = "APPFORGE_ENCRYPTION_KEY must decode to exactly 32 bytes (got " + raw.length + ")";
                } else {
                    k = new SecretKeySpec(raw, "AES");
                }
            } catch (IllegalArgumentException e) {
                problem = "APPFORGE_ENCRYPTION_KEY is not valid base64";
            }
        }
        this.key = k;
        this.keyProblem = problem;
    }

    public boolean isConfigured() {
        return key != null;
    }

    public String encrypt(String plain) {
        requireKey();
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + ct.length).put(iv).put(ct).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Secret encryption failed", e);
        }
    }

    public String decrypt(String stored) {
        requireKey();
        try {
            byte[] all = Base64.getDecoder().decode(stored);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, all, 0, IV_LENGTH));
            return new String(cipher.doFinal(all, IV_LENGTH, all.length - IV_LENGTH), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new EncryptionNotConfiguredException(
                    "Stored secret cannot be decrypted (was APPFORGE_ENCRYPTION_KEY changed?)");
        }
    }

    private void requireKey() {
        if (key == null) {
            throw new EncryptionNotConfiguredException(keyProblem);
        }
    }
}
