package com.mdtl.appforge.datasource.security;

import com.mdtl.appforge.datasource.TestEncryptionKeyInitializer;
import com.mdtl.appforge.datasource.exception.EncryptionNotConfiguredException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecretCipherTest {

    @Test
    void roundTripUsesRandomIv() {
        SecretCipher cipher = new SecretCipher(TestEncryptionKeyInitializer.randomKey());
        String a = cipher.encrypt("p@ss w0rd-é");
        String b = cipher.encrypt("p@ss w0rd-é");
        assertThat(a).isNotEqualTo(b).doesNotContain("p@ss");
        assertThat(cipher.decrypt(a)).isEqualTo("p@ss w0rd-é");
        assertThat(cipher.decrypt(b)).isEqualTo("p@ss w0rd-é");
    }

    @Test
    void otherKeyCannotDecrypt() {
        String stored = new SecretCipher(TestEncryptionKeyInitializer.randomKey()).encrypt("secret");
        SecretCipher other = new SecretCipher(TestEncryptionKeyInitializer.randomKey());
        assertThatThrownBy(() -> other.decrypt(stored)).isInstanceOf(EncryptionNotConfiguredException.class);
    }

    @Test
    void missingKeyFailsClearlyOnlyWhenUsed() {
        SecretCipher cipher = new SecretCipher("");
        assertThat(cipher.isConfigured()).isFalse();
        assertThatThrownBy(() -> cipher.encrypt("x"))
                .isInstanceOf(EncryptionNotConfiguredException.class)
                .hasMessageContaining("APPFORGE_ENCRYPTION_KEY");
    }

    @Test
    void wrongKeyLengthIsRejected() {
        SecretCipher cipher = new SecretCipher("c2hvcnQ=");
        assertThatThrownBy(() -> cipher.encrypt("x")).hasMessageContaining("32 bytes");
    }
}
