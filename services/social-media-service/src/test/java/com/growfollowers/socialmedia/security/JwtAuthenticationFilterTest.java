package com.growfollowers.socialmedia.security;

import com.growfollowers.socialmedia.client.InternalUserStatusClient;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private InternalUserStatusClient internalUserStatusClient;
    private JwtAuthenticationFilter filter;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        internalUserStatusClient = mock(InternalUserStatusClient.class);
        filter = new JwtAuthenticationFilter(
                jwtService,
                internalUserStatusClient
        );
        filterChain = mock(FilterChain.class);
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAllowRequestWhenUserIsActive() throws Exception {
        Claims claims = validClaims();
        MockHttpServletRequest request = authenticatedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.isTokenValid("test-token")).thenReturn(true);
        when(jwtService.extractAllClaims("test-token")).thenReturn(claims);
        when(internalUserStatusClient.isUserActive(4L)).thenReturn(true);

        filter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldRejectRequestWhenUserIsInactive() throws Exception {
        Claims claims = validClaims();
        MockHttpServletRequest request = authenticatedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.isTokenValid("test-token")).thenReturn(true);
        when(jwtService.extractAllClaims("test-token")).thenReturn(claims);
        when(internalUserStatusClient.isUserActive(4L)).thenReturn(false);

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void shouldReturn503WhenUserServiceIsUnavailable() throws Exception {
        Claims claims = validClaims();
        MockHttpServletRequest request = authenticatedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.isTokenValid("test-token")).thenReturn(true);
        when(jwtService.extractAllClaims("test-token")).thenReturn(claims);
        when(internalUserStatusClient.isUserActive(4L))
                .thenThrow(new RuntimeException("User Service unavailable"));

        filter.doFilter(request, response, filterChain);

        assertEquals(503, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, never()).doFilter(request, response);
    }

    private MockHttpServletRequest authenticatedRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer test-token");
        return request;
    }

    private Claims validClaims() {
        Claims claims = mock(Claims.class);

        when(claims.get("userId", Long.class)).thenReturn(4L);
        when(claims.getSubject()).thenReturn("rahul@example.com");
        when(claims.get("role", String.class)).thenReturn("USER");

        return claims;
    }
}
