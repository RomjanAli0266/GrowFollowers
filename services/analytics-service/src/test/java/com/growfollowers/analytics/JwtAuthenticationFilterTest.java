package com.growfollowers.analytics;

import com.growfollowers.analytics.client.InternalUserRoleClient;
import com.growfollowers.analytics.security.JwtAuthenticationFilter;
import com.growfollowers.analytics.security.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private InternalUserRoleClient internalUserRoleClient;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        internalUserRoleClient = mock(InternalUserRoleClient.class);

        filter = new JwtAuthenticationFilter(
                jwtService,
                internalUserRoleClient
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsRequestWhenUserServiceCannotVerifyCurrentRole()
            throws Exception {

        Claims claims = mock(Claims.class);

        when(jwtService.isTokenValid("valid-token"))
                .thenReturn(true);

        when(jwtService.extractAllClaims("valid-token"))
                .thenReturn(claims);

        when(claims.get("userId", Long.class))
                .thenReturn(1L);

        when(claims.getSubject())
                .thenReturn("admin@example.com");

        when(internalUserRoleClient.getCurrentRole(1L))
                .thenThrow(new RuntimeException("User Service unavailable"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(503, response.getStatus());

        verify(internalUserRoleClient).getCurrentRole(1L);
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void usesCurrentDatabaseRoleInsteadOfStaleAdminJwtRole()
            throws Exception {

        Claims claims = mock(Claims.class);

        when(jwtService.isTokenValid("valid-token"))
                .thenReturn(true);

        when(jwtService.extractAllClaims("valid-token"))
                .thenReturn(claims);

        when(claims.get("userId", Long.class))
                .thenReturn(1L);

        when(claims.getSubject())
                .thenReturn("user@example.com");

        // JWT contains an old ADMIN role.
        when(claims.get("role", String.class))
                .thenReturn("ADMIN");

        // User Service reports the current database role as USER.
        when(internalUserRoleClient.getCurrentRole(1L))
                .thenReturn("USER");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);

        assertEquals(
                "ROLE_USER",
                authentication.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority()
        );

        verify(internalUserRoleClient).getCurrentRole(1L);
        verify(chain).doFilter(any(), any());
    }
}
