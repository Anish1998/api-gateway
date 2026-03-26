package com.apigateway.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtService")
class JwtServiceTest {

    private JwtService jwtService;

    // 256-bit base64-encoded test secret
    private static final String TEST_SECRET =
        "dGVzdFNlY3JldEtleVRoYXRJc0xvbmdFbm91Z2hGb3JIUZE=";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtSecret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", 3_600_000L);
    }

    private UserDetails userDetails(String username) {
        return User.withUsername(username)
            .password("password")
            .authorities(Collections.emptyList())
            .build();
    }

    @Test
    @DisplayName("generateToken returns a non-blank token")
    void generateToken_returnsNonBlankToken() {
        String token = jwtService.generateToken(userDetails("alice"));
        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("extractUsername returns the subject embedded in the token")
    void extractUsername_returnsCorrectSubject() {
        UserDetails ud = userDetails("alice");
        String token = jwtService.generateToken(ud);
        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
    }

    @Test
    @DisplayName("isTokenValid returns true for a freshly generated token")
    void isTokenValid_freshToken_returnsTrue() {
        UserDetails ud = userDetails("bob");
        String token = jwtService.generateToken(ud);
        assertThat(jwtService.isTokenValid(token, ud)).isTrue();
    }

    @Test
    @DisplayName("isTokenValid returns false for a token belonging to a different user")
    void isTokenValid_wrongUser_returnsFalse() {
        String token = jwtService.generateToken(userDetails("alice"));
        assertThat(jwtService.isTokenValid(token, userDetails("bob"))).isFalse();
    }

    @Test
    @DisplayName("isTokenValid returns false for an expired token")
    void isTokenValid_expiredToken_returnsFalse() {
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", -1L);
        UserDetails ud = userDetails("charlie");
        String expiredToken = jwtService.generateToken(ud);

        // Restore expiry so the validator does not throw on parse
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", 3_600_000L);
        assertThat(jwtService.isTokenValid(expiredToken, ud)).isFalse();
    }

    @Test
    @DisplayName("extractUsername throws on a malformed token")
    void extractUsername_malformedToken_throws() {
        assertThatThrownBy(() -> jwtService.extractUsername("not.a.jwt"))
            .isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("getExpirationMs returns the configured value")
    void getExpirationMs_returnsConfiguredValue() {
        assertThat(jwtService.getExpirationMs()).isEqualTo(3_600_000L);
    }
}
