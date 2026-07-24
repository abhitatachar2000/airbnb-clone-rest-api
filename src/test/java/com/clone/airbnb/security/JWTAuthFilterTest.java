package com.clone.airbnb.security;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import com.clone.airbnb.exceptions.auth.JwtAuthenticationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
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
    private FilterChain filterChain;

    @InjectMocks
    private JWTAuthFilter jwtAuthFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setup() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void doFilterInternalWithoutAuthorizationHeaderCallsFilterChain() throws Exception {
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilterInternalWithNonBearerAuthorizationHeaderCallsFilterChain() throws Exception {
        request.addHeader("Authorization", "Basic abc123");
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilterInternalWithNoUserIdReturnsUnauthorizedError() throws Exception {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(null);
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
    }

    @Test
    public void doFilterInternalWithUnknownUserReturnsUnauthorizedError() throws Exception {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(2L);
        when(userRepository.findById(2L)).thenReturn(Optional.empty());
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
    }

    @Test
    public void doFilterInternalWithDeletedUserUnauthorizedError() throws Exception {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);

        UserEntity user = getUserEntity("expired.user@example.com", "password");
        user.setId(1L);
        user.setEnabled(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
    @Test
    public void doFilterInternalWithExpiredTokenReturnsUnauthorizedError() throws Exception {
        String token = "expired.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);

        UserEntity user = getUserEntity("expired.user@example.com", "password");
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().minusSeconds(3600)));
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilterWithUnUpdatedUserDetailsFails() throws Exception {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);
        UserEntity user = getUserEntity("expired.user@example.com", "password");
        user.setId(1L);
        user.setEnabled(true);
        user.setUserVersion(2);
        user.setUpdateVersion(2);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().plusSeconds(3600)));

        Map<String, Integer> versionMap = new HashMap<>();
        versionMap.put("userVersion", 1);
        versionMap.put("updateVersion", 1);
        when(jwtService.getVersions(token)).thenReturn(versionMap);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilterInternalWithNoAuthoritiesTokenReturnsUnauthorizedError() throws Exception {
        String token = "expired.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);

        UserEntity user = getUserEntity("expired.user@example.com", "password");
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().plusSeconds(3600)));

        Map<String, Integer> versionMap = new HashMap<>();
        versionMap.put("userVersion", 1);
        versionMap.put("updateVersion", 1);
        when(jwtService.getVersions(token)).thenReturn(versionMap);

        when(jwtService.getAuthoritiesFromJwtToken(token)).thenReturn(null);
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilterInternalWithEmptyAuthoritiesReturnsUnauthorizedError() throws Exception {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);

        UserEntity user = getUserEntity("john.doe@example.com", "password");
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.getAuthoritiesFromJwtToken(token)).thenReturn(Set.of());
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().plusSeconds(3600)));

        Map<String, Integer> versionMap = new HashMap<>();
        versionMap.put("userVersion", 1);
        versionMap.put("updateVersion", 1);
        when(jwtService.getVersions(token)).thenReturn(versionMap);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    public void doFilterInternalWithValidTokenSetsAuthenticationAndContinuesChain() throws Exception {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);
        when(jwtService.getUserIDFromJwtToken(token)).thenReturn(1L);
        when(jwtService.getTokenExpiry(token)).thenReturn(Date.from(Instant.now().plusSeconds(3600)));

        Map<String, Integer> versionMap = new HashMap<>();
        versionMap.put("userVersion", 1);
        versionMap.put("updateVersion", 1);
        when(jwtService.getVersions(token)).thenReturn(versionMap);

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
}
