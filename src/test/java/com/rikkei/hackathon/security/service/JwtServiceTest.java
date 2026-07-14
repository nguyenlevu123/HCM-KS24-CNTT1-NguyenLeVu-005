package com.rikkei.hackathon.security.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="; // 32 bytes
    private static final long TEST_EXPIRATION = 3600000; // 1 hour

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(TEST_SECRET, TEST_EXPIRATION);
    }

    @Test
    void givenUsernameAndRoles_whenGenerateToken_thenReturnValidJwt() {
        String username = "testuser";
        List<String> roles = List.of("USER", "ADMIN");

        String token = jwtService.generateToken(username, roles);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo(username);
        assertThat(jwtService.extractRoles(token)).containsExactlyInAnyOrder("USER", "ADMIN");
    }

    @Test
    void givenTokenWithNullSubject_whenExtractUsername_thenThrowExceptionOrNull() {
        // Generate a token without subject manually to test extraction
        byte[] keyBytes = Decoders.BASE64.decode(TEST_SECRET);
        String tokenWithoutSub = Jwts.builder()
                .claim("roles", List.of("USER"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + TEST_EXPIRATION))
                .signWith(Keys.hmacShaKeyFor(keyBytes))
                .compact();

        assertThat(jwtService.extractUsername(tokenWithoutSub)).isNull();
    }

    @Test
    void givenTokenWithInvalidRolesClaim_whenExtractRoles_thenReturnEmptyList() {
        // Generate a token with invalid roles claim (String instead of Collection)
        byte[] keyBytes = Decoders.BASE64.decode(TEST_SECRET);
        String tokenInvalidRoles = Jwts.builder()
                .subject("testuser")
                .claim("roles", "USER_ROLE_STRING_NOT_COLLECTION")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + TEST_EXPIRATION))
                .signWith(Keys.hmacShaKeyFor(keyBytes))
                .compact();

        List<String> roles = jwtService.extractRoles(tokenInvalidRoles);
        assertThat(roles).isEmpty();
    }

    @Test
    void givenTokenWithMissingRolesClaim_whenExtractRoles_thenReturnEmptyList() {
        byte[] keyBytes = Decoders.BASE64.decode(TEST_SECRET);
        String tokenNoRoles = Jwts.builder()
                .subject("testuser")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + TEST_EXPIRATION))
                .signWith(Keys.hmacShaKeyFor(keyBytes))
                .compact();

        List<String> roles = jwtService.extractRoles(tokenNoRoles);
        assertThat(roles).isEmpty();
    }

    @Test
    void givenTokenSignedWithDifferentKey_whenParseClaims_thenThrowSignatureException() {
        String differentSecret = "YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXoxMjM0NTY="; // another 32 bytes key
        JwtService anotherService = new JwtService(differentSecret, TEST_EXPIRATION);
        String token = anotherService.generateToken("testuser", List.of("USER"));

        assertThatThrownBy(() -> jwtService.parseClaims(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void givenExpiredToken_whenParseClaims_thenThrowExpiredJwtException() {
        // Initialize JwtService with negative expiration for instant expiry
        JwtService expiredService = new JwtService(TEST_SECRET, -1000);
        String token = expiredService.generateToken("testuser", List.of("USER"));

        assertThatThrownBy(() -> expiredService.parseClaims(token))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
