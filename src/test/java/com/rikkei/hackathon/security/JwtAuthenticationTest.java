package com.rikkei.hackathon.security;

import com.rikkei.hackathon.security.service.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class JwtAuthenticationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Value("${security.jwt.secret}")
    private String base64Secret;

    @Test
    void givenPublicEndpoint_whenRequestWithoutToken_thenReturn200() throws Exception {
        mockMvc.perform(get("/api/public/hello"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message", is("Public endpoint is working")));
    }

    @Test
    void givenUserEndpoint_whenRequestWithoutToken_thenReturn401() throws Exception {
        mockMvc.perform(get("/api/user/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("UNAUTHORIZED")))
                .andExpect(jsonPath("$.message", is("Authentication is required to access this resource")))
                .andExpect(jsonPath("$.path", is("/api/user/profile")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void givenAdminEndpoint_whenRequestWithoutToken_thenReturn401() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("UNAUTHORIZED")))
                .andExpect(jsonPath("$.message", is("Authentication is required to access this resource")))
                .andExpect(jsonPath("$.path", is("/api/admin/dashboard")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void givenUserToken_whenRequestUserEndpoint_thenReturn200() throws Exception {
        String token = jwtService.generateToken("user1", List.of("USER"));

        mockMvc.perform(get("/api/user/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("User profile endpoint")));
    }

    @Test
    void givenAdminToken_whenRequestUserEndpoint_thenReturn200() throws Exception {
        String token = jwtService.generateToken("admin1", List.of("ADMIN"));

        mockMvc.perform(get("/api/user/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("User profile endpoint")));
    }

    @Test
    void givenUserToken_whenRequestAdminEndpoint_thenReturn403() throws Exception {
        String token = jwtService.generateToken("user1", List.of("USER"));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(403)))
                .andExpect(jsonPath("$.error", is("FORBIDDEN")))
                .andExpect(jsonPath("$.message", is("You do not have permission to access this resource")))
                .andExpect(jsonPath("$.path", is("/api/admin/dashboard")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void givenAdminToken_whenRequestAdminEndpoint_thenReturn200() throws Exception {
        String token = jwtService.generateToken("admin1", List.of("ADMIN"));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Admin dashboard endpoint")));
    }

    @Test
    void givenInvalidTokenFormat_whenRequestUserEndpoint_thenReturn401() throws Exception {
        mockMvc.perform(get("/api/user/profile")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("UNAUTHORIZED")))
                .andExpect(jsonPath("$.message", is("Token is invalid")))
                .andExpect(jsonPath("$.path", is("/api/user/profile")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void givenEmptyBearerToken_whenRequestUserEndpoint_thenReturn401() throws Exception {
        mockMvc.perform(get("/api/user/profile")
                        .header("Authorization", "Bearer "))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("UNAUTHORIZED")))
                .andExpect(jsonPath("$.message", is("Bearer token must not be empty")))
                .andExpect(jsonPath("$.path", is("/api/user/profile")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void givenExpiredToken_whenRequestUserEndpoint_thenReturn401() throws Exception {
        // Create an expired token manually using the same signing key
        byte[] keyBytes = Decoders.BASE64.decode(base64Secret);
        SecretKey signingKey = Keys.hmacShaKeyFor(keyBytes);
        Instant now = Instant.now();
        String token = Jwts.builder()
                .subject("expireduser")
                .claim("roles", List.of("USER"))
                .issuedAt(Date.from(now.minusSeconds(3600)))
                .expiration(Date.from(now.minusSeconds(1800))) // expired 30 mins ago
                .signWith(signingKey)
                .compact();

        mockMvc.perform(get("/api/user/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("UNAUTHORIZED")))
                .andExpect(jsonPath("$.message", is("Token has expired")))
                .andExpect(jsonPath("$.path", is("/api/user/profile")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void givenTokenWithoutSubject_whenRequestUserEndpoint_thenReturn401() throws Exception {
        // Create a token with no subject claim
        byte[] keyBytes = Decoders.BASE64.decode(base64Secret);
        SecretKey signingKey = Keys.hmacShaKeyFor(keyBytes);
        Instant now = Instant.now();
        String token = Jwts.builder()
                .claim("roles", List.of("USER"))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(signingKey)
                .compact();

        mockMvc.perform(get("/api/user/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("UNAUTHORIZED")))
                .andExpect(jsonPath("$.message", is("Token subject is missing")))
                .andExpect(jsonPath("$.path", is("/api/user/profile")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }
}
