package com.clone.airbnb.controllers;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.utils.AbstractPostgresContainerTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
                Set.of()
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

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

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
                Set.of(Roles.USER)
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        mockMvc.perform(get("/api/v1/users/me").with(authentication(auth)))
                .andExpect(status().isOk());
    }
}