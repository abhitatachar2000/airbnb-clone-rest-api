package com.clone.airbnb.controllers;


import java.util.HashMap;
import java.util.Map;

import com.clone.airbnb.dto.RefreshTokenDTO;
import com.clone.airbnb.exceptions.auth.TokenRefreshClientException;
import com.clone.airbnb.exceptions.auth.TokenRefreshException;
import com.clone.airbnb.exceptions.auth.UserExistsException;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.exceptions.auth.UnauthorisedLoginException;
import com.clone.airbnb.security.interfaces.AuthService;
import com.clone.airbnb.security.interfaces.JWTService;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(UserAuthController.class)
public class UserAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JWTService jwtService;

    @MockitoBean
    private com.clone.airbnb.repositories.UserRepository userRepository;

    @MockitoBean
    private AuthService authService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void signUpReturnsCreatedUserWhenServiceSucceeds() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("test@example.com");
        requestUser.setPassword("Password@12345");
        requestUser.setFirstName("Test");
        requestUser.setLastName("User");

        UserDTO responseUser = new UserDTO();
        responseUser.setEmail("test@example.com");
        responseUser.setFirstName("Test");
        responseUser.setLastName("User");

        when(authService.signUp(any(UserDTO.class), eq(Boolean.TRUE))).thenReturn(responseUser);

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(responseUser)));
    }

    @Test
    public void signUpReturnsInternalServerErrorWhenServiceThrows() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("error@example.com");
        requestUser.setPassword("Password@12345");

        when(authService.signUp(any(UserDTO.class), eq(Boolean.FALSE)))
                .thenThrow(new RuntimeException("unexpected failure"));

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("An internal error occurred"));
    }

    @Test
    public void signUpReturnsBadRequestErrorWhenIncorrectQueryParam() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("error@example.com");
        requestUser.setPassword("Password@12345");

        mockMvc.perform(post("/api/v1/auth/signup")
                .param("isAdmin", "dummy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestUser))).andExpect(status().isBadRequest());
    }

    @Test
    public void signUpReturnsBadRequestWhenRequestBodyHasInvalidEmail() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("invalid-email");
        requestUser.setPassword("Password@12345");
        requestUser.setFirstName("Test");
        requestUser.setLastName("User");

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void signUpReturnsBadRequestWhenRequestBodyHasWeakPassword() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("test@example.com");
        requestUser.setPassword("weakpass");
        requestUser.setFirstName("Test");
        requestUser.setLastName("User");

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void signUpReturnsConflictWhenDuplicateUserIsBeingCreated() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("test@example.com");
        requestUser.setPassword("TestPassword@1234");
        requestUser.setFirstName("Test");
        requestUser.setLastName("User");

        when(authService.signUp(requestUser, false)).thenThrow(UserExistsException.class);

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isConflict());
    }

    @Test
    public void signUpReturnsBadRequestWhenUserPersistenceFails() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("test@example.com");
        requestUser.setPassword("TestPassword@1234");
        requestUser.setFirstName("Test");
        requestUser.setLastName("User");

        when(authService.signUp(requestUser, false)).thenThrow(PersistenceException.class);

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isBadRequest());
    }

    @Test void signUpReturnsInternalServerErrorWhenCreatingNewUserFails() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("test@example.com");
        requestUser.setPassword("TestPassword@1234");
        requestUser.setFirstName("Test");
        requestUser.setLastName("User");

        when(authService.signUp(requestUser, false)).thenThrow(UserCreationException.class);

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    public void loginReturnsBadRequestWhenRequestBodyHasInvalidEmail() throws Exception {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail("invalid-email");
        loginDTO.setPassword("Password@12345");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void loginReturnsBadRequestWhenRequestBodyHasWeakPassword() throws Exception {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail("test@example.com");
        loginDTO.setPassword("weakpass");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void loginReturnsTokensWhenServiceSucceeds() throws Exception {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail("test@example.com");
        loginDTO.setPassword("Password@12345");

        Map<String, String> tokens = Map.of("access_token", "token123", "refresh_token", "refresh123");

        when(authService.login(any(LoginDTO.class))).thenReturn(tokens);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(tokens)));
    }

    @Test
    public void loginReturnsInternalServerErrorWhenServiceThrows() throws Exception {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail("error@example.com");
        loginDTO.setPassword("Password@12345");

        when(authService.login(any(LoginDTO.class)))
                .thenThrow(new RuntimeException("login failed"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("An internal error occurred"));
    }

    @Test
    public void loginReturnsUnauthorizedWhenLoginAttemptedWithInvalidCredentials() throws Exception {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail("notfound@example.com");
        loginDTO.setPassword("Password@12345");

        when(authService.login(any(LoginDTO.class)))
                .thenThrow(new UnauthorisedLoginException("Unauthorized access. Please check credentials."));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized access. Please check credentials."));
    }

    @Test
    public void refreshesTokenSucessfully() throws Exception {
        RefreshTokenDTO refreshTokenDTO = new RefreshTokenDTO();
        refreshTokenDTO.setRefreshToken("test-refresh-token");
        Map<String, String> accessTokenPayload = new HashMap<>();
        accessTokenPayload.put("accessToken", "test-access-token");
        when(authService.refreshToken(any(String.class))).thenReturn(accessTokenPayload);

        mockMvc.perform(post("/api/v1/auth/tokenRefresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshTokenDTO)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").value("test-access-token"));
    }

    @Test
    public void throwsUnauthorizedWhenTokenRefreshFailsBecauseOfClientSideIssue() throws Exception {
        RefreshTokenDTO refreshTokenDTO = new RefreshTokenDTO();
        refreshTokenDTO.setRefreshToken("test-refresh-token");
        when(authService.refreshToken(any(String.class))).thenThrow(TokenRefreshClientException.class);
        mockMvc.perform(post("/api/v1/auth/tokenRefresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshTokenDTO)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void throwsInternalServerErrorWhenTokenRefreshFailsBecauseOfServerError() throws Exception {
        RefreshTokenDTO refreshTokenDTO = new RefreshTokenDTO();
        refreshTokenDTO.setRefreshToken("test-refresh-token");
        when(authService.refreshToken(any(String.class))).thenThrow(TokenRefreshException.class);
        mockMvc.perform(post("/api/v1/auth/tokenRefresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshTokenDTO)))
                .andExpect(status().isInternalServerError());
    }
}