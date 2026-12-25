package com.growfollowers.analytics;

import com.growfollowers.analytics.client.InternalUserRoleClient;
import com.growfollowers.analytics.dto.InternalUserRoleResponse;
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
    void rejectsRequestWhenUserServiceCannotVerifyCurrentUserState()
            throws Exception {

        Claims claims = mock(Claims.class);
        prepareValidToken(claims);

        when(internalUserRoleClient.getCurrentUserState(1L))
                .thenThrow(new RuntimeException("User Service unavailable"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(503, response.getStatus());

        verify(internalUserRoleClient).getCurrentUserState(1L);
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void usesCurrentDatabaseRoleInsteadOfStaleAdminJwtRole()
            throws Exception {

        Claims claims = mock(Claims.class);
        prepareValidToken(claims);

        // JWT contains an old ADMIN role.
        when(claims.get("role", String.class))
                .thenReturn("ADMIN");

        // User Service reports the current role as USER and account as active.
        when(internalUserRoleClient.getCurrentUserState(1L))
                .thenReturn(new InternalUserRoleResponse(
                        1L,
                        "USER",
                        true
                ));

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

        verify(internalUserRoleClient).getCurrentUserState(1L);
        verify(chain).doFilter(any(), any());
    }

    @Test
    void rejectsRequestWhenUserAccountIsInactive()
            throws Exception {

        Claims claims = mock(Claims.class);
        prepareValidToken(claims);

        when(internalUserRoleClient.getCurrentUserState(1L))
                .thenReturn(new InternalUserRoleResponse(
                        1L,
                        "USER",
                        false
                ));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());

        verify(internalUserRoleClient).getCurrentUserState(1L);
        verify(chain, never()).doFilter(any(), any());
    }

    private void prepareValidToken(Claims claims) {
        when(jwtService.isTokenValid("valid-token"))
                .thenReturn(true);

        when(jwtService.extractAllClaims("valid-token"))
                .thenReturn(claims);

        when(claims.get("userId", Long.class))
                .thenReturn(1L);

        when(claims.getSubject())
                .thenReturn("admin@example.com");
    }
}
