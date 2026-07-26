package com.clone.airbnb.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.clone.airbnb.controllers.helper.ErrorResponse;
import com.clone.airbnb.exceptions.auth.TokenParsingException;
import com.clone.airbnb.exceptions.auth.UserDeletedException;
import com.clone.airbnb.exceptions.users.UserNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Logger logger = LoggerFactory.getLogger(getClass());

    private final String JWT_AUTH_FAILURE_MESSAGE = "Authentication failed for the provided JWT Token.";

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
            if (isJwtExpired(jwt)) {
                throw new TokenExpiredException("The incoming JWT Token has expired");
            }
            userId = jwtServiceImpl.getUserIDFromJwtToken(jwt);
            if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserEntity user = userRepository.findById(userId).orElse(null);
                if (user != null) {
                    if (!user.isEnabled()) {
                        throw new UserDeletedException("Current user is already deleted.");
                    }
                    Map<String, Integer> versionsMap = jwtServiceImpl.getVersions(jwt);
                    if (!Objects.equals(versionsMap.get("userVersion"), user.getUserVersion()) || !Objects.equals(versionsMap.get("updateVersion"), user.getUpdateVersion())) {
                        throw new TokenExpiredException("Credentials have changed since last login. Please login again and make use of new credentials.");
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
                    throw new UserNotFoundException(String.format("No user found with user id %s.", userId));
                }
            }
            if (userId == null) {
                throw new RuntimeException("JWT token returns invalid userID.");
            }
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            logger.error("Failed to process the authorization header, the following exception occurred: {}", e.getMessage(), e);
            ErrorResponse errorResponse = getErrorResponse(request);
            writeAndFlushErrorResponse(response, errorResponse);
        }
    }

    private void writeAndFlushErrorResponse(HttpServletResponse response, ErrorResponse errorResponse) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON.toString());
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
        response.getWriter().flush();
    }

    private @NonNull ErrorResponse getErrorResponse(HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse();
        errorResponse.setTimestamp(Instant.now().toString());
        errorResponse.setStatus(HttpStatus.UNAUTHORIZED.toString());
        errorResponse.setPath(request.getRequestURI());
        errorResponse.setError(JWT_AUTH_FAILURE_MESSAGE);
        return errorResponse;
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
