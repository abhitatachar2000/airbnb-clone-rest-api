package com.clone.airbnb.controllers;

import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.dto.UpdatePasswordDTO;
import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.exceptions.auth.UnauthorisedLoginException;
import com.clone.airbnb.exceptions.users.*;
import com.clone.airbnb.services.interfaces.UserServiceInterface;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserServiceInterface userService;

    @MockitoBean
    private com.clone.airbnb.security.interfaces.JWTService jwtService;

    @MockitoBean
    private com.clone.airbnb.repositories.UserRepository userRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void getMyDetailsReturnsInternalServerErrorWhenAuthenticationIsMissingInSecurityContext() throws Exception {
        SecurityContextHolder.clearContext();

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Missing security context."));
    }

    @Test
    public void getMyDetailsThrowsNotFoundWhenUserInContextIsNotFound() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
        user.setId(1L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );
        when(userService.getUserDetails(any(Long.class))).thenThrow(UserNotFoundException.class);

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void getMyDetailsThrowsInternalServerErrorWhenUserFetchFails() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
        user.setId(1L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );
        when(userService.getUserDetails(any(Long.class))).thenThrow(UserFetchException.class);

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    public void getMyDetailsThrowsInternalServerErrorWhenAnyExceptionOccursFails() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
        user.setId(1L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );
        when(userService.getUserDetails(any(Long.class))).thenThrow(RuntimeException.class);

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    public void getMyDetailsReturnsOkWhenAuthenticatedAndUserIsFound() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
        user.setId(1L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        MinimalUserDTO expected = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), user.getUsername());
        when(userService.getUserDetails(1L)).thenReturn(expected);

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(expected)));
    }

    @Test
    public void updateUsernameReturnsBadRequestWhenRequestBodyHasInvalidEmail() throws Exception {
        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("invalid-email");
        updatedUsername.setNewEmailAddress("new@example.com");
        updatedUsername.setPassword("TestPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void updateUsernameReturnsUnauthorizedWhenSecurityContextIsMissing() throws Exception {
        SecurityContextHolder.clearContext();

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("new@example.com");
        updatedUsername.setPassword("TestPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Missing security context."));
    }

    @Test
    public void updateUsernameReturnsBadRequestWhenRequestBodyHasNotMatchingEmail() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("userOther@example.com");
        updatedUsername.setNewEmailAddress("new@example.com");
        updatedUsername.setPassword("TestPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void updateUsernameReturnsUnauthorizedWhenTheUserIsEitherSoftOrHardDeleted() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("new@example.com");
        updatedUsername.setPassword("TestPassword@123");

        when(userService.updateUserEmail(any(UpdateUsernameDTO.class))).thenThrow(UnauthorisedLoginException.class);

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void updateUsernameReturnsBadRequestWhenUsernameIsNotChanged() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("user@example.com");
        updatedUsername.setPassword("TestPassword@123");

        when(userService.updateUserEmail(any(UpdateUsernameDTO.class))).thenThrow(CredentialsUnchangedException.class);

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void updateUsernameReturnsInternalServerErrorWhenUpdatingUsernameFails() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("user@example.com");
        updatedUsername.setPassword("TestPassword@123");

        when(userService.updateUserEmail(any(UpdateUsernameDTO.class))).thenThrow(UserUpdateException.class);

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    public void updateUsernameReturnsOkWhenCredentialsMatchAndServiceSucceeds() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdateUsernameDTO updateUsernameDTO = new UpdateUsernameDTO();
        updateUsernameDTO.setCurrentEmailAddress("user@example.com");
        updateUsernameDTO.setNewEmailAddress("new@example.com");
        updateUsernameDTO.setPassword("TestPassword@123");

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), "new@example.com");

        when(userService.updateUserEmail(any(UpdateUsernameDTO.class))).thenReturn(response);

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateUsernameDTO)))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));
    }

    @Test
    public void updatePasswordReturnsBadRequestWhenRequestBodyHasInvalidEmail() throws Exception {
        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("invalid-email");
        updatePasswordDto.setCurrentPassword("Password@123");
        updatePasswordDto.setNewPassword("NewPass@123");

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void updatePasswordReturnsBadRequestWhenRequestBodyHasInvalidFormattedOldPassword() throws Exception {
        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("testUser@example.com");
        updatePasswordDto.setCurrentPassword("dummy");
        updatePasswordDto.setNewPassword("NewPass@123");

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void updatePasswordReturnsBadRequestWhenRequestBodyHasInvalidFormattedNewPassword() throws Exception {
        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("testUser@example.com");
        updatePasswordDto.setCurrentPassword("OldPass@123");
        updatePasswordDto.setNewPassword("dummy");

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void updatePasswordReturnsUnauthorizedWhenSecurityContextIsMissing() throws Exception {
        SecurityContextHolder.clearContext();



        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("userOther@example.com");
        updatePasswordDto.setCurrentPassword("TestPassword@123");
        updatePasswordDto.setNewPassword("NewTestPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Missing security context."));
    }

    @Test
    public void updatePasswordReturnsBadRequestWhenBodyHasNonMatchingEmail() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("userOther@example.com");
        updatePasswordDto.setCurrentPassword("TestPassword@123");
        updatePasswordDto.setNewPassword("NewTestPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isBadRequest());

    }

    @Test
    public void updatePasswordReturnsUnauthorizedWhenAuthenticationWithGivenCredentialsFails() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("user@example.com");
        updatePasswordDto.setCurrentPassword("TestPassword@123");
        updatePasswordDto.setNewPassword("NewTestPassword@123");

        when(userService.updateUserPassword(any(UpdatePasswordDTO.class))).thenThrow(UnauthorisedLoginException.class);

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isUnauthorized());

    }

    @Test
    public void updatePasswordReturnsBadRequestWhenNewPasswordAndOldPasswordMatch() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("user@example.com");
        updatePasswordDto.setCurrentPassword("TestPassword@123");
        updatePasswordDto.setNewPassword("NewTestPassword@123");

        when(userService.updateUserPassword(any(UpdatePasswordDTO.class))).thenThrow(CredentialsUnchangedException.class);

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isBadRequest());

    }

    @Test
    public void updatePasswordReturnsInternalServerErrorWhenUpdatingPasswordFails() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("user@example.com");
        updatePasswordDto.setCurrentPassword("TestPassword@123");
        updatePasswordDto.setNewPassword("NewTestPassword@123");

        when(userService.updateUserPassword(any(UpdatePasswordDTO.class))).thenThrow(UserUpdateException.class);

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isInternalServerError());

    }

    @Test
    public void updatePasswordReturnsOkWhenCredentialsMatchAndServiceSucceeds() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );

        UpdatePasswordDTO updatePasswordDto = new UpdatePasswordDTO();
        updatePasswordDto.setEmailAddress("user@example.com");
        updatePasswordDto.setCurrentPassword("Password@123");
        updatePasswordDto.setNewPassword("NewPassword@123");

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), "user@example.com");

        when(userService.updateUserPassword(any(UpdatePasswordDTO.class))).thenReturn(response);

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePasswordDto)))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));
    }

    @Test
    public void deleteUserReturnsInternalServerErrorWhenSecurityContextMissing() throws Exception {
        SecurityContextHolder.clearContext();

        mockMvc.perform(delete("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Missing security context."));
    }

    @Test
    public void deleteThrowsNotFoundWhenUserToDeleteIsNotFound() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );
        when(userService.deleteUser(any(UserEntity.class))).thenThrow(UserNotFoundException.class);
        mockMvc.perform(delete("/api/v1/users/me"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void deleteThrowsInternalServerErrorWhenSoftDeletionOfUserFails() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );
        when(userService.deleteUser(any(UserEntity.class))).thenThrow(UserDeletionException.class);
        mockMvc.perform(delete("/api/v1/users/me"))
                .andExpect(status().isInternalServerError());
    }



    @Test
    public void deleteUserReturnsOkWhenServiceSucceeds() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER)
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())
        );
        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), "user@example.com");
        when(userService.deleteUser(any(UserEntity.class))).thenReturn(response);
        mockMvc.perform(delete("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));
    }

}
