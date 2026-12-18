package com.pdfutil.auth.service;

import com.pdfutil.common.config.AppConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        AppConfig appConfig = mock(AppConfig.class);
        AppConfig.JwtConfig jwtConfig = new AppConfig.JwtConfig();
        jwtConfig.setSecret("test-secret-that-is-at-least-512-bits-long-for-testing-purposes-only-abcdefghijklmnop");
        jwtConfig.setAccessTokenExpiry(900L);
        jwtConfig.setRefreshTokenExpiry(2592000L);
        when(appConfig.getJwt()).thenReturn(jwtConfig);

        jwtService = new JwtService(appConfig);
    }

    @Test
    void generateToken_thenValidate_succeeds() {
        UUID userId = UUID.randomUUID();
        String email = "test@example.com";
        Set<String> roles = Set.of("FREE");

        String token = jwtService.generateAccessToken(userId, email, roles);

        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();

        var claims = jwtService.validateToken(token);
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.get("email", String.class)).isEqualTo(email);
    }

    @Test
    void isTokenValid_withTamperedToken_returnsFalse() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId, "x@x.com", Set.of("FREE"));
        // Tamper the signature
        String[] parts = token.split("\\.");
        String tampered = parts[0] + "." + parts[1] + ".invalidsignature";

        assertThat(jwtService.isTokenValid(tampered)).isFalse();
    }

    @Test
    void isTokenValid_withNullOrEmpty_returnsFalse() {
        assertThat(jwtService.isTokenValid("")).isFalse();
        assertThat(jwtService.isTokenValid(null)).isFalse();
    }

    @Test
    void extractUserId_returnsCorrectId() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId, "user@test.com", Set.of("FREE"));

        UUID extracted = jwtService.extractUserId(token);
        assertThat(extracted).isEqualTo(userId);
    }
}
