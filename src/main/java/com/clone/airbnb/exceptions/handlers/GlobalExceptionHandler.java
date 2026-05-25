package com.clone.airbnb.exceptions.handlers;

import java.time.Instant;

import com.clone.airbnb.exceptions.auth.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.clone.airbnb.controllers.helper.ErrorResponse;
import com.clone.airbnb.exceptions.users.PasswordUnchangedException;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.exceptions.users.UserDeletionException;
import com.clone.airbnb.exceptions.users.UserFetchException;
import com.clone.airbnb.exceptions.users.UserNotFoundException;
import com.clone.airbnb.exceptions.users.UserUpdateException;

import org.springframework.security.authorization.AuthorizationDeniedException;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final Logger logger = LoggerFactory.getLogger(getClass());

    private ErrorResponse buildError(HttpStatus status, String message, String path) {
        ErrorResponse error = new ErrorResponse();
        error.setTimestamp(Instant.now().toString());
        error.setStatus(status.toString());
        error.setError(message);
        error.setPath(path);
        return error;
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(UserNotFoundException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildError(HttpStatus.NOT_FOUND, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(UserFetchException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(UserFetchException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(buildError(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(UserExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserCreation(UserExistsException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildError(HttpStatus.CONFLICT, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(UserCreationException.class)
    public ResponseEntity<ErrorResponse> handleUserCreation(UserCreationException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(buildError(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(PersistenceException.class)
    public ResponseEntity<ErrorResponse> handleUserCreation(PersistenceException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler({ UnauthorisedLoginException.class})
    public ResponseEntity<ErrorResponse> handleUserLogin(UnauthorisedLoginException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(buildError(HttpStatus.UNAUTHORIZED, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(LoginException.class)
    public ResponseEntity<ErrorResponse> handleUserLogin(LoginException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(buildError(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler({TokenRefreshClientException.class})
    public ResponseEntity<ErrorResponse> handleTokenRefresh(TokenRefreshClientException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(buildError(HttpStatus.UNAUTHORIZED, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler({UserUpdateException.class, UserDeletionException.class, PasswordUnchangedException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(RuntimeException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler({BadCredentialsException.class, UsernameNotFoundException.class})
    public ResponseEntity<ErrorResponse> handleUnauthorized(Exception ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(buildError(HttpStatus.UNAUTHORIZED, "Unauthorized access. Please check credentials.", req.getRequestURI()));
    }

    @ExceptionHandler({TokenRefreshException.class, AuthenticationServiceException.class})
    public ResponseEntity<ErrorResponse> handleTokenErrors(Exception ex, HttpServletRequest req) {
        logger.error(ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(buildError(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(com.clone.airbnb.exceptions.auth.TokenExpiredException.class)
    public ResponseEntity<ErrorResponse> handleTokenExpired(com.clone.airbnb.exceptions.auth.TokenExpiredException ex, HttpServletRequest req) {
        logger.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(buildError(HttpStatus.UNAUTHORIZED, ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(Exception ex, HttpServletRequest req) {
        logger.error("Unhandled exception: " + ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(buildError(HttpStatus.INTERNAL_SERVER_ERROR, "An internal error occurred", req.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        logger.error("Unhandled exception: " + ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildError(HttpStatus.BAD_REQUEST, "Invalid argument passed in body. Validate the input.", req.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        logger.error("Unhandled exception: " + ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildError(HttpStatus.BAD_REQUEST, "Invalid argument passed in body. Validate the input.", req.getRequestURI()));
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorizedMethod(AuthorizationDeniedException ex, HttpServletRequest req) {
        logger.error("Unhandled exception: " + ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(buildError(HttpStatus.UNAUTHORIZED, ex.getMessage(), req.getRequestURI()));
    }
}
