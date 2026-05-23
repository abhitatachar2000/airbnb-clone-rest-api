package com.clone.airbnb.controllers;


import java.util.Map;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.web.servlet.MockMvc;

import com.clone.airbnb.repositories.UserRepository;
import com.clone.airbnb.security.interfaces.JWTService;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.security.interfaces.AuthService;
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
                .andExpect(jsonPath("$.error").value("Creating a new user failed due to an internal error. Following error occurred: unexpected failure"));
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
                .andExpect(jsonPath("$.error").value("Failed to login user with username error@example.com. Following error occurred: login failed"));
    }

    @Test
    public void loginReturnsUnauthorizedWhenBadCredentials() throws Exception {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail("bad@example.com");
        loginDTO.setPassword("WrongPassword@12345");

        when(authService.login(any(LoginDTO.class)))
                .thenThrow(new BadCredentialsException("bad credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized access. Please check the username or password"));
    }

    @Test
    public void loginReturnsUnauthorizedWhenUsernameNotFound() throws Exception {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail("notfound@example.com");
        loginDTO.setPassword("Password@12345");

        when(authService.login(any(LoginDTO.class)))
                .thenThrow(new UsernameNotFoundException("user not found"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized access. Please check the username or password"));
    }
}