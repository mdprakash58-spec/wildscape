package com.wildscape;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatiblePasswordEncoderTest {
    private final CompatiblePasswordEncoder encoder = new CompatiblePasswordEncoder();

    @Test
    void verifiesWerkzeugScryptAndRequestsHashUpgrade() {
        String existing = "scrypt:32768:8:1$7EksEDRR0vO8t0QJ$79b7f6916eb05dcfe6cd10002729ba1a3e8885f3e8411006e740ad4327925da1d1c13197dc3205c7049abd45cb9f2172b042a5dec3aa1aff1bb73fa364a34233";
        assertTrue(encoder.matches("wildscape-test-password", existing));
        assertFalse(encoder.matches("wrong-password", existing));
        assertTrue(encoder.upgradeEncoding(existing));
    }

    @Test
    void verifiesOlderWerkzeugPbkdf2Hashes() {
        String existing = "pbkdf2:sha256:600000$FfczoW9a8ea2xyBp$1198cb73b55082c400483596b325915987f548ef434628c5f1e71dfa197a4687";
        assertTrue(encoder.matches("wildscape-test-password", existing));
        assertFalse(encoder.matches("wrong-password", existing));
        assertTrue(encoder.upgradeEncoding(existing));
    }

    @Test
    void encodesNewPasswordsWithBcrypt() {
        String encoded = encoder.encode("a-strong-test-password");
        assertTrue(encoded.startsWith("$2a$"));
        assertTrue(encoder.matches("a-strong-test-password", encoded));
        assertFalse(encoder.matches("wrong-password", encoded));
        assertFalse(encoder.upgradeEncoding(encoded));
    }
}
