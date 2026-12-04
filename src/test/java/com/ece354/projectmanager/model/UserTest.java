package com.ece354.projectmanager.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    private static final String PASSWORD = "MemberDemo26!";
    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");

    @Test
    @DisplayName("NFR-3: the right password signs in and a wrong one is refused")
    void checksPassword() {
        User user = new TeamMember("Diego", PASSWORD);

        assertTrue(user.login("Diego", PASSWORD));
        assertFalse(user.login("Diego", "wrong-password"));
        assertFalse(user.login("Alex", PASSWORD));
        assertFalse(user.login("Diego", null));
    }

    @Test
    @DisplayName("NFR-3: the password is stored only as a salted hash, never as plain text")
    void storesOnlySaltedHash() throws Exception {
        User diego = new TeamMember("Diego", PASSWORD);
        User alex = new TeamMember("Alex", PASSWORD);

        // No field on the user holds the password text.
        for (Field field : User.class.getDeclaredFields()) {
            field.setAccessible(true);
            Object value = field.get(diego);
            if (value instanceof String text) {
                assertNotEquals(PASSWORD, text, "field " + field.getName() + " holds the password");
            }
            if (value instanceof byte[] bytes) {
                assertFalse(new String(bytes, StandardCharsets.UTF_8).contains(PASSWORD),
                        "field " + field.getName() + " holds the password");
            }
        }

        // Each user gets their own random salt, so the same password gives different hashes.
        byte[] diegoHash = (byte[]) read(diego, "passwordHash");
        byte[] alexHash = (byte[]) read(alex, "passwordHash");
        assertFalse(Arrays.equals(diegoHash, alexHash));
    }

    @Test
    @DisplayName("NFR-3: the 5th wrong password in a row locks the account")
    void locksAfterFiveFailures() {
        User user = new TeamMember("Diego", PASSWORD);

        for (int attempt = 1; attempt <= 4; attempt++) {
            assertFalse(user.recordFailedLogin(NOW), "attempt " + attempt + " should not lock");
            assertFalse(user.isLocked(NOW));
        }
        assertTrue(user.recordFailedLogin(NOW), "the 5th attempt should lock");
        assertTrue(user.isLocked(NOW));
    }

    @Test
    @DisplayName("NFR-3: the lock lasts 15 minutes, then the account opens again")
    void lockLastsFifteenMinutes() {
        User user = new TeamMember("Diego", PASSWORD);
        for (int attempt = 1; attempt <= 5; attempt++) {
            user.recordFailedLogin(NOW);
        }

        assertTrue(user.isLocked(NOW.plus(Duration.ofMinutes(14))));
        assertFalse(user.isLocked(NOW.plus(Duration.ofMinutes(15))));
    }

    @Test
    @DisplayName("NFR-3: a correct password resets the count of wrong tries")
    void correctPasswordResetsCount() {
        User user = new TeamMember("Diego", PASSWORD);
        for (int attempt = 1; attempt <= 4; attempt++) {
            user.recordFailedLogin(NOW);
        }
        user.resetFailedLogins();

        // After the reset, 4 more wrong tries still don't lock the account.
        for (int attempt = 1; attempt <= 4; attempt++) {
            assertFalse(user.recordFailedLogin(NOW));
        }
        assertFalse(user.isLocked(NOW));
    }

    private static Object read(User user, String fieldName) throws Exception {
        Field field = User.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(user);
    }
}
