package com.clone.airbnb.security;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.repositories.UserRepository;
import com.clone.airbnb.security.interfaces.JWTService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@ExtendWith(MockitoExtension.class)
public class JWTAuthFilterTest {

    @Mock
    private JWTService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JWTAuthFilter jwtAuthFilter;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void doFilterInternalWithoutAuthorizationHeader_callsFilterChain() throws Exception {
        when(request.getHeader("Authorization")).thenReturn(null);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilterInternalWithNonBearerAuthorizationHeader_callsFilterChain() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Basic abc123");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilterInternalWithValidToken_setsAuthenticationAndContinuesChain() throws Exception {
        String token = "valid.jwt.token";
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().plusSeconds(3600)));

        UserEntity user = getUserEntity("john.doe@example.com", "password");
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.getAuthoritiesFromJwtToken(token)).thenReturn(Set.of(new SimpleGrantedAuthority(String.format("ROLE_%s", Roles.USER.name()))));

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        Assertions.assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertSame(user, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        Assertions.assertEquals(1, SecurityContextHolder.getContext().getAuthentication().getAuthorities().size());
    }

    @Test
    public void doFilterInternalWithUnknownUser_throwsIOException() throws Exception {
        String token = "valid.jwt.token";
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(2L);
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        Assertions.assertThrows(java.io.IOException.class, () -> jwtAuthFilter.doFilterInternal(request, response, filterChain));
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    public void doFilterInternalWithEmptyAuthorities_throwsIOException() throws Exception {
        String token = "valid.jwt.token";
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);

        UserEntity user = getUserEntity("john.doe@example.com", "password");
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.getAuthoritiesFromJwtToken(token)).thenReturn(Set.of());
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().plusSeconds(3600)));

        Assertions.assertThrows(java.io.IOException.class, () -> jwtAuthFilter.doFilterInternal(request, response, filterChain));
        verify(filterChain, never()).doFilter(any(), any());
    }

    private static UserEntity getUserEntity(String email, String password) {
        return new UserEntity(
                "First",
                "Last",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                email,
                password,
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
    }

    @Test
    public void doFilterInternalWithExpiredToken_throwsIOException() throws Exception {
        String token = "expired.jwt.token";
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);

        UserEntity user = getUserEntity("expired.user@example.com", "password");
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        // token expiry in the past
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().minusSeconds(3600)));

        Assertions.assertThrows(java.io.IOException.class, () -> jwtAuthFilter.doFilterInternal(request, response, filterChain));
        verify(filterChain, never()).doFilter(any(), any());
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
