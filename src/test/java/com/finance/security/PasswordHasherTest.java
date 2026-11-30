package com.finance.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void sameSaltGivesSameHashAndPasswordIsVerified() {
        String salt = hasher.generateSalt();
        String hash = hasher.hash("secret1", salt);

        assertEquals(hash, hasher.hash("secret1", salt));
        assertTrue(hasher.matches("secret1", salt, hash));
        assertFalse(hasher.matches("wrong", salt, hash));
    }

    @Test
    void differentSaltsGiveDifferentHashesForSamePassword() {
        String salt1 = hasher.generateSalt();
        String salt2 = hasher.generateSalt();

        assertNotEquals(salt1, salt2);
        assertNotEquals(hasher.hash("secret1", salt1), hasher.hash("secret1", salt2));
    }
}