package com.growfollowers.analytics.security;

import com.growfollowers.analytics.client.InternalUserRoleClient;
import com.growfollowers.analytics.dto.InternalUserRoleResponse;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final InternalUserRoleClient internalUserRoleClient;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            InternalUserRoleClient internalUserRoleClient) {
        this.jwtService = jwtService;
        this.internalUserRoleClient = internalUserRoleClient;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        SecurityContextHolder.clearContext();

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        Claims claims;

        try {
            if (!jwtService.isTokenValid(token)) {
                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Invalid or expired token"
                );
                return;
            }

            claims = jwtService.extractAllClaims(token);

        } catch (Exception exception) {
            SecurityContextHolder.clearContext();
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid token"
            );
            return;
        }

        Long userId;
        String email;

        try {
            userId = claims.get("userId", Long.class);
            email = claims.getSubject();
        } catch (Exception exception) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid token claims"
            );
            return;
        }

        if (userId == null || userId <= 0
                || email == null || email.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid token claims"
            );
            return;
        }

        InternalUserRoleResponse userState;

        try {
            userState = internalUserRoleClient.getCurrentUserState(userId);

        } catch (Exception exception) {
            SecurityContextHolder.clearContext();
            response.sendError(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Unable to verify current user status"
            );
            return;
        }

        if (userState == null) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Unable to verify user account"
            );
            return;
        }

        if (!Boolean.TRUE.equals(userState.active())) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Account is inactive"
            );
            return;
        }

        String role = userState.role();

        if (role == null || role.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid user role"
            );
            return;
        }

        String currentRole = role.toUpperCase(Locale.ROOT);

        if (!"ADMIN".equals(currentRole)
                && !"USER".equals(currentRole)) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid user role"
            );
            return;
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userId,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + currentRole
                                )
                        )
                );

        authentication.setDetails(email);

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }
}