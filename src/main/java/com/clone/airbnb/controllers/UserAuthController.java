package com.clone.airbnb.controllers;

import java.time.Instant;
import java.util.Map;

import com.clone.airbnb.controllers.helper.ErrorResponse;
import com.clone.airbnb.dto.RefreshTokenDTO;
import com.clone.airbnb.exceptions.auth.TokenRefreshClientException;
import com.clone.airbnb.exceptions.auth.TokenRefreshException;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.security.interfaces.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.clone.airbnb.exceptions.auth.TokenExpiredException;
import lombok.RequiredArgsConstructor;


@Tag(name = "User Authentication")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class UserAuthController {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());


    private static final String SIGNUP_INTERNAL_SERVER_ERROR = "Creating a new user failed due to an internal error. Following error occurred: %s";
    private static final String LOGIN_INTERNAL_SERVER_ERROR = "Failed to login user with username %s. Following error occurred: %s";

    private final AuthService authService;

    @PostMapping("/signup")
    @Operation(summary = "Allows new users to signup.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201",
                description = "A new user is successfully created.",
                    content = {
                        @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = UserDTO.class)
                        )
                    }
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid signup request.",
                    content = {
                            @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = ErrorResponse.class)
                            )
                    }
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "User with same email exists.",
                    content = {
                            @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = ErrorResponse.class)
                            )
                    }
            ),
            @ApiResponse(responseCode = "500",
                    description = "An internal error occurred when creating a new user.",
                    content = {
                        @Content(
                                mediaType = "application/json",
                                schema = @Schema(implementation = ErrorResponse.class)
                        )
                    }
            )
    })
    public ResponseEntity<?> signUp(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "User details.", required = true, content = @Content(schema = @Schema(implementation = UserDTO.class))) @Valid @RequestBody UserDTO user,
            @Parameter(description = "Is the user an admin?", content = @Content(schema = @Schema(implementation = String.class)), example = "true or false") @RequestParam Boolean isAdmin) throws Exception {
        logger.info("Received request to create a new user with email: {}", user.getEmail());
        UserDTO createdUser = authService.signUp(user, isAdmin);
        logger.info("Created new user with email {}", createdUser.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    @PostMapping("/login")
    @Operation(summary = "Enables users to login into the application.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "user successfully logged-in.",
                    content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = Map.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Bad Request",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = String.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Unauthorized",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = String.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "internal server error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = String.class)
                    )
            )
    })
    public ResponseEntity<?> login(@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Login credentials", required = true, content = @Content(schema = @Schema(implementation = LoginDTO.class)))
                                       @RequestBody @Valid LoginDTO loginDetails) throws Exception {
        logger.info("Received request to create a new user with email: {}", loginDetails.getEmail());
        Map<String, String> tokens = authService.login(loginDetails);
        return ResponseEntity.status(200).body(tokens);
    }

    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                description = "Refresh token exchanged for access token successfully.",
                content = @Content(schema = @Schema(implementation = Map.class))
            ),
            @ApiResponse(responseCode = "400",
                description = "Bad Request",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "401",
                    description = "Attempted token refresh with an invalid token",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "500",
                description = "Internal Server Error",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/tokenRefresh")
    @Operation(summary = "Allows users to refresh expired access tokens using refresh tokens.")
    public ResponseEntity<?> tokenRefresh(@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Provide current refesh token")
               @RequestBody @Valid RefreshTokenDTO refreshTokenDTO) throws TokenRefreshException, TokenRefreshClientException {
        logger.info("Received request to refresh access token");
        String refreshToken = refreshTokenDTO.getRefreshToken();
        Map<String, String> newAccessTokenPayload = authService.refreshToken(refreshToken);
        return ResponseEntity.status(HttpStatus.OK).body(newAccessTokenPayload);
    }
}
