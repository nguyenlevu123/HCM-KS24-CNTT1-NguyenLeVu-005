package com.rikkei.hackathon.security.filter;

import com.rikkei.hackathon.security.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER =
            "Authorization";

    private static final String BEARER_PREFIX =
            "Bearer ";

    private final JwtService jwtService;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AuthenticationEntryPoint authenticationEntryPoint
    ) {
        this.jwtService = jwtService;
        this.authenticationEntryPoint =
                authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader(AUTHORIZATION_HEADER);

        /*
         * Không có Bearer token:
         * tiếp tục Filter Chain. Nếu endpoint yêu cầu đăng nhập,
         * Spring Security sẽ gọi AuthenticationEntryPoint.
         */
        if (authorizationHeader == null
                || !authorizationHeader.startsWith(BEARER_PREFIX)) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader
                .substring(BEARER_PREFIX.length())
                .trim();

        if (token.isBlank()) {
            handleUnauthorized(
                    request,
                    response,
                    "Bearer token must not be empty",
                    null
            );
            return;
        }

        try {
            authenticateToken(token);
            filterChain.doFilter(request, response);

        } catch (ExpiredJwtException exception) {
            handleUnauthorized(
                    request,
                    response,
                    "Token has expired",
                    exception
            );

        } catch (AuthenticationException exception) {
            handleUnauthorized(
                    request,
                    response,
                    exception.getMessage(),
                    exception
            );

        } catch (JwtException | IllegalArgumentException exception) {
            handleUnauthorized(
                    request,
                    response,
                    "Token is invalid",
                    exception
            );
        }
    }

    private void authenticateToken(String token) {
        Claims claims = jwtService.parseClaims(token);
        String username = claims.getSubject();

        if (username == null || username.isBlank()) {
            throw new BadCredentialsException(
                    "Token subject is missing"
            );
        }

        /*
         * Không ghi đè Authentication nếu request đã được
         * xác thực bởi cơ chế khác.
         */
        if (SecurityContextHolder.getContext()
                .getAuthentication() != null) {
            return;
        }

        List<SimpleGrantedAuthority> authorities =
                jwtService.extractRoles(claims)
                        .stream()
                        .map(this::normalizeRole)
                        .map(SimpleGrantedAuthority::new)
                        .toList();

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        authorities
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private String normalizeRole(String role) {
        if (role.startsWith("ROLE_")) {
            return role;
        }

        return "ROLE_" + role;
    }

    private void handleUnauthorized(
            HttpServletRequest request,
            HttpServletResponse response,
            String message,
            Exception cause
    ) throws IOException, ServletException {

        SecurityContextHolder.clearContext();
        request.setAttribute("jwt_error", message);

        BadCredentialsException authenticationException =
                new BadCredentialsException(message, cause);

        authenticationEntryPoint.commence(
                request,
                response,
                authenticationException
        );
    }
}