package com.clone.airbnb.controllers;


import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.security.interfaces.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserAuthController.class)
public class UserAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void signUpReturnsCreatedUserWhenServiceSucceeds() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("test@example.com");
        requestUser.setPassword("password123");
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
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(responseUser)));
    }

    @Test
    public void signUpReturnsInternalServerErrorWhenServiceThrows() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("error@example.com");
        requestUser.setPassword("password123");

        when(authService.signUp(any(UserDTO.class), eq(Boolean.FALSE)))
                .thenThrow(new RuntimeException("unexpected failure"));

        mockMvc.perform(post("/api/v1/auth/signup")
                        .param("isAdmin", "false")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestUser)))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Creating a new user failed due to an internal error. Following error occurred: unexpected failure"));
    }

    @Test
    public void signUpReturnsBadRequestErrorWhenIncorrectQueryParam() throws Exception {
        UserDTO requestUser = new UserDTO();
        requestUser.setEmail("error@example.com");
        requestUser.setPassword("password123");

        mockMvc.perform(post("/api/v1/auth/signup")
                .param("isAdmin", "dummy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestUser))).andExpect(status().isBadRequest());
    }

}