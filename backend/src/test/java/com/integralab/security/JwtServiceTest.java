package com.integralab.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void rejectsMissingOrWeakSigningKeys() {
        assertThrows(IllegalStateException.class, () -> new JwtService("", 60_000));
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short-secret", 60_000));
    }

    @Test
    void signsAndValidatesTokensWithTheConfiguredKey() {
        JwtService jwtService = new JwtService("test-secret-with-at-least-thirty-two-bytes", 60_000);
        UserDetails user = User.withUsername("student@example.com").password("encoded").build();

        String token = jwtService.generateToken(user);

        assertEquals("student@example.com", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, user));
    }
}
