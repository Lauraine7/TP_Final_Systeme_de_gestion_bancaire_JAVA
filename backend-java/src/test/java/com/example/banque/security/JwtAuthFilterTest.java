package com.example.banque.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock
    private JwtUtils jwtUtils;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthFilter filter;

    @Captor
    private ArgumentCaptor<Authentication> authCaptor;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldSkipWhenNoAuthHeader() throws Exception {
        when(request.getHeader("Authorization")).thenReturn(null);

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldSkipWhenHeaderDoesNotStartWithBearer() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Basic someToken");

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldSkipWhenTokenInvalid() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer invalidToken");
        when(jwtUtils.validateJwtToken("invalidToken")).thenReturn(false);

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldSetAuthenticationWhenTokenValid() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer validToken");
        when(jwtUtils.validateJwtToken("validToken")).thenReturn(true);

        var claims = mock(io.jsonwebtoken.Claims.class);
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("email", String.class)).thenReturn("user@test.com");
        when(claims.get("role", String.class)).thenReturn("USER");
        when(claims.get("accountId")).thenReturn(10L);
        when(jwtUtils.getClaimsFromJwt("validToken")).thenReturn(claims);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertTrue(auth.isAuthenticated());
        assertEquals("user@test.com", ((JwtUserDetails) auth.getPrincipal()).getUsername());
        assertEquals("USER", ((JwtUserDetails) auth.getPrincipal()).getRole());
        assertEquals(10L, ((JwtUserDetails) auth.getPrincipal()).getAccountId());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldHandleNullAccountIdInClaims() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer tokenNoAcc");
        when(jwtUtils.validateJwtToken("tokenNoAcc")).thenReturn(true);

        var claims = mock(io.jsonwebtoken.Claims.class);
        when(claims.getSubject()).thenReturn("2");
        when(claims.get("email", String.class)).thenReturn("noacc@test.com");
        when(claims.get("role", String.class)).thenReturn("USER");
        when(claims.get("accountId")).thenReturn(null);
        when(jwtUtils.getClaimsFromJwt("tokenNoAcc")).thenReturn(claims);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertNull(((JwtUserDetails) auth.getPrincipal()).getAccountId());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldSetAdminRoleAuthority() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer adminToken");
        when(jwtUtils.validateJwtToken("adminToken")).thenReturn(true);

        var claims = mock(io.jsonwebtoken.Claims.class);
        when(claims.getSubject()).thenReturn("3");
        when(claims.get("email", String.class)).thenReturn("admin@test.com");
        when(claims.get("role", String.class)).thenReturn("ADMIN");
        when(claims.get("accountId")).thenReturn(20L);
        when(jwtUtils.getClaimsFromJwt("adminToken")).thenReturn(claims);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        verify(filterChain).doFilter(request, response);
    }
}
