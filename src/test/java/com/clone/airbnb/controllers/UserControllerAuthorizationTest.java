package com.clone.airbnb.controllers;

import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.dto.UpdatePasswordDTO;
import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.services.interfaces.UserServiceInterface;
import com.clone.airbnb.utils.AbstractPostgresContainerTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerAuthorizationTest extends AbstractPostgresContainerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    private UserServiceInterface userService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void getMyDetailsReturnsUnauthorizedWhenUserDoesNotHaveRequiredAuthorities() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of()
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of());

        mockMvc.perform(get("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyDetailsReturnsUnauthorizedWhenUserDoesNotHaveIncorrectAuthorities() throws Exception {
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_DUMMY")));

        mockMvc.perform(get("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyDetailsReturnsOkWhenUserHasRequiredUserRole() throws Exception {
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        MinimalUserDTO expected = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), user.getUsername());
        when(userService.getUserDetails(1L)).thenReturn(expected);

        mockMvc.perform(get("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isOk());
    }

    @Test
    void getMyDetailsReturnsOkWhenUserHasRequiredAdminRole() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.ADMIN)
        );

        user.setId(1L);

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        MinimalUserDTO expected = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), user.getUsername());
        when(userService.getUserDetails(1L)).thenReturn(expected);

        mockMvc.perform(get("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isOk());
    }

    @Test
    void updateUsernameThrowsUnAuthorizedWhenUserDoesNotHaveRequiredAuthorities() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of()
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of());

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("user@example.com");
        updatedUsername.setPassword("TestPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername))
                        .with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateUsernameThrowsUnAuthorizedWhenUserHasIncorrectAuthorities() throws Exception {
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_DUMMY")));

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("user@example.com");
        updatedUsername.setPassword("TestPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername))
                        .with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateUsernameReturnsOkWhenUserIsAdmin() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.ADMIN)
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("user@example.com");
        updatedUsername.setPassword("TestPassword@123");

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), updatedUsername.getNewEmailAddress());

        when(userService.updateUserEmail(updatedUsername)).thenReturn(response);

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername))
                        .with(authentication(auth)))
                .andExpect(status().isOk());
    }

    @Test
    void updateUsernameReturnsOkWhenUserIsUser() throws Exception {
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        UpdateUsernameDTO updatedUsername = new UpdateUsernameDTO();
        updatedUsername.setCurrentEmailAddress("user@example.com");
        updatedUsername.setNewEmailAddress("user@example.com");
        updatedUsername.setPassword("TestPassword@123");

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), updatedUsername.getNewEmailAddress());

        when(userService.updateUserEmail(updatedUsername)).thenReturn(response);

        mockMvc.perform(patch("/api/v1/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUsername))
                        .with(authentication(auth)))
                .andExpect(status().isOk());
    }

    @Test
    void updatePasswordThrowsUnAuthorizedWhenUserDoesNotHaveRequiredAuthorities() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of()
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of());

        UpdatePasswordDTO updatePassword = new UpdatePasswordDTO();
        updatePassword.setEmailAddress("user@example.com");
        updatePassword.setCurrentPassword("Password@123");
        updatePassword.setNewPassword("NewPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePassword))
                        .with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updatePasswordThrowsUnAuthorizedWhenUserHasIncorrectAuthorities() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of()
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_DUMMY")));

        UpdatePasswordDTO updatePassword = new UpdatePasswordDTO();
        updatePassword.setEmailAddress("user@example.com");
        updatePassword.setCurrentPassword("Password@123");
        updatePassword.setNewPassword("NewPassword@123");

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePassword))
                        .with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updatePasswordReturnsOkForAdmin() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.ADMIN)
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        UpdatePasswordDTO updatePassword = new UpdatePasswordDTO();
        updatePassword.setEmailAddress("user@example.com");
        updatePassword.setCurrentPassword("TestPassword@123");
        updatePassword.setNewPassword("NewPassword@123");

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), user.getUsername());

        when(userService.updateUserPassword(updatePassword)).thenReturn(response);

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePassword))
                        .with(authentication(auth)))
                .andExpect(status().isOk());
    }

    @Test
    void updatePasswordReturnsOkForUser() throws Exception {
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        UpdatePasswordDTO updatePassword = new UpdatePasswordDTO();
        updatePassword.setEmailAddress("user@example.com");
        updatePassword.setCurrentPassword("TestPassword@123");
        updatePassword.setNewPassword("NewPassword@123");

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), user.getUsername());

        when(userService.updateUserPassword(updatePassword)).thenReturn(response);

        mockMvc.perform(patch("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePassword))
                        .with(authentication(auth)))
                .andExpect(status().isOk());
    }

    @Test
    public void deleteReturnsUnauthorizedForUserWithNoAuthorities() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of()
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of());

        mockMvc.perform(delete("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void deleteReturnsUnauthorizedForUserWithIncorrectAuthorities() throws Exception {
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_DUMMY")));

        mockMvc.perform(delete("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void deleteReturnsOkForAdmin() throws Exception {
        UserEntity user = new UserEntity(
                "FirstName",
                "LastName",
                LocalDate.of(1990, 1, 1),
                Gender.M,
                "user@example.com",
                "TestPassword@123",
                Instant.now().toString(),
                Set.of(Roles.ADMIN)
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), user.getUsername());
        when(userService.deleteUser(any(UserEntity.class))).thenReturn(response);
        mockMvc.perform(delete("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));
    }

    @Test
    public void deleteReturnsOkForUser() throws Exception {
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        MinimalUserDTO response = new MinimalUserDTO(user.getFirstName(), user.getLastName(), user.getDateOfBirth(), user.getGender(), user.getUsername());

        when(userService.deleteUser(any(UserEntity.class))).thenReturn(response);

        mockMvc.perform(delete("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));
    }
}