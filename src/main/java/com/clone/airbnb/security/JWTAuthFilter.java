package com.clone.airbnb.security;

import java.io.IOException;
import java.util.Date;
import java.util.Set;

import com.clone.airbnb.exceptions.auth.TokenParsingException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.auth.TokenExpiredException;
import com.clone.airbnb.repositories.UserRepository;
import com.clone.airbnb.security.interfaces.JWTService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JWTAuthFilter extends OncePerRequestFilter {

    private final JWTService jwtServiceImpl;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final Long userId;

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return ;
        }

        try {
            jwt = authHeader.substring(7);
            userId = jwtServiceImpl.getUserIDFromJwtToken(jwt);
            if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserEntity user = userRepository.findById(userId).orElse(null);
                if (user != null) {
                    if (isJwtExpired(jwt)) {
                        throw new TokenExpiredException("The incoming JWT Tokwn has expired");
                    }
                    Set<GrantedAuthority> authorities = jwtServiceImpl.getAuthoritiesFromJwtToken(jwt);
                    if (authorities != null && !authorities.isEmpty()) {
                        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                                user,
                                null,
                                authorities
                        );
                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    } else {
                        throw new RuntimeException(String.format("JWT token generated for user id %s did not contain any authorities.", userId));
                    }
                } else {
                    throw new RuntimeException(String.format("No user found with user id %s.", userId));
                }
            }
            if (userId == null) {
                throw new RuntimeException("JWT token returns invalid userID");
            }
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            String error = String.format("Failed to process the authorization header, the following exception occurred: %s", e.getMessage());
            logger.error(error);
            throw new IOException(error, e);
        }
    }

    private boolean isJwtExpired(String jwt) throws TokenParsingException {
        Date tokenExpiry = jwtServiceImpl.getTokenExpiry(jwt);
        Date currentDateTime = new Date();

        if (tokenExpiry == null) {
            return true;
        }

        return tokenExpiry.before(currentDateTime);
    }
}
