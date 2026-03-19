package com.ticketwave.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret",
                "dGlja2V0d2F2ZSFzZWN1cmUha2V5IUAxMjM0NTY3ODkwYWJjZGVmZ2hpamtsbW5vcA==");
        ReflectionTestUtils.setField(jwtUtil, "jwtExpirationMs", 86400000L);
    }

    private UserDetails buildUser(String username) {
        return User.builder()
                .username(username)
                .password("password")
                .authorities(Collections.emptyList())
                .build();
    }

    @Test
    void generateToken_shouldReturnNonNullToken() {
        UserDetails userDetails = buildUser("testuser");
        String token = jwtUtil.generateToken(userDetails);
        assertThat(token).isNotNull().isNotBlank();
    }

    @Test
    void extractUsername_shouldReturnCorrectUsername() {
        UserDetails userDetails = buildUser("alice");
        String token = jwtUtil.generateToken(userDetails);
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("alice");
    }

    @Test
    void validateToken_withValidToken_shouldReturnTrue() {
        UserDetails userDetails = buildUser("bob");
        String token = jwtUtil.generateToken(userDetails);
        assertThat(jwtUtil.validateToken(token, userDetails)).isTrue();
    }

    @Test
    void validateToken_withWrongUser_shouldReturnFalse() {
        UserDetails userDetails1 = buildUser("user1");
        UserDetails userDetails2 = buildUser("user2");
        String token = jwtUtil.generateToken(userDetails1);
        assertThat(jwtUtil.validateToken(token, userDetails2)).isFalse();
    }

    @Test
    void validateToken_withExpiredToken_shouldReturnFalse() throws Exception {
        JwtUtil expiredJwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(expiredJwtUtil, "jwtSecret",
                "dGlja2V0d2F2ZSFzZWN1cmUha2V5IUAxMjM0NTY3ODkwYWJjZGVmZ2hpamtsbW5vcA==");
        ReflectionTestUtils.setField(expiredJwtUtil, "jwtExpirationMs", 1L); // 1ms expiry

        UserDetails userDetails = buildUser("expireduser");
        String token = expiredJwtUtil.generateToken(userDetails);

        Thread.sleep(10);
        assertThat(expiredJwtUtil.validateToken(token, userDetails)).isFalse();
    }

    @Test
    void generateToken_differentUsers_shouldProduceDifferentTokens() {
        String token1 = jwtUtil.generateToken(buildUser("userA"));
        String token2 = jwtUtil.generateToken(buildUser("userB"));
        assertThat(token1).isNotEqualTo(token2);
    }

    @Test
    void validateToken_withMalformedToken_shouldReturnFalse() {
        // A malformed token triggers JwtException inside validateToken's catch block
        UserDetails userDetails = buildUser("anyuser");
        assertThat(jwtUtil.validateToken("not.a.valid.jwt.token", userDetails)).isFalse();
    }

    @Test
    void validateToken_withTamperedSignature_shouldReturnFalse() {
        UserDetails userDetails = buildUser("tampered");
        String token = jwtUtil.generateToken(userDetails);
        // Corrupt the signature portion of the JWT
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "invalidsig";
        assertThat(jwtUtil.validateToken(tampered, userDetails)).isFalse();
    }
}
