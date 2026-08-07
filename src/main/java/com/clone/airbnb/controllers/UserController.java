package com.clone.airbnb.controllers;
import com.clone.airbnb.controllers.helper.ErrorResponse;
import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.dto.UpdatePasswordDTO;
import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.auth.UnauthorisedResourceAccess;
import com.clone.airbnb.exceptions.users.CredentialsMismatchException;
import com.clone.airbnb.services.interfaces.UserServiceInterface;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("api/v1/users")
public class UserController {
    private final UserServiceInterface userService;
    private final Logger logger = LoggerFactory.getLogger(getClass());

    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fetches the user details", content = @Content(schema = @Schema(implementation = MinimalUserDTO.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorised access of resource", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/me")
    public ResponseEntity<?> getMyDetails() {
        try {
            UserEntity user = (UserEntity) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            logger.info("Received request for fetching user info for user with id {}", user.getId());
            MinimalUserDTO verifiedUser = userService.getUserDetails(user.getId());
            return ResponseEntity.status(HttpStatus.OK).body(verifiedUser);
        } catch (NullPointerException e) {
            throw new UnauthorisedResourceAccess("Missing security context.");
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Updates record successfully", content = @Content(schema = @Schema(implementation = MinimalUserDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request body passed", content = @Content(schema = @Schema(implementation = MinimalUserDTO.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorised access of resource", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PatchMapping("/me/username")
    public ResponseEntity<?> updateMyDetails(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Updated Login Credentials", required = true, content = @Content(schema = @Schema(implementation = UpdateUsernameDTO.class))) @RequestBody @Valid UpdateUsernameDTO updateUsernameDTO
    ) {
        try {
            UserEntity authenticatedUser = (UserEntity) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            logger.info("Received request for updating username for user {}. The new username given is {}", authenticatedUser.getUsername(), updateUsernameDTO.getNewEmailAddress());
            if (!authenticatedUser.getUsername().equals(updateUsernameDTO.getCurrentEmailAddress())) {
                throw new CredentialsMismatchException("Could not verify user identity. Provided credentials do not match with that of the authorized user");
            }
            MinimalUserDTO minimalUser = userService.updateUserEmail(updateUsernameDTO);
            return ResponseEntity.status(HttpStatus.OK).body(minimalUser);
        } catch (NullPointerException e) {
            throw new UnauthorisedResourceAccess("Missing security context.");
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Updates record successfully", content = @Content(schema = @Schema(implementation = MinimalUserDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request body passed", content = @Content(schema = @Schema(implementation = MinimalUserDTO.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorised access of resource", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PatchMapping("/me/password")
    public ResponseEntity<?> updatePassword(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Updated Login Credentials", required = true, content = @Content(schema = @Schema(implementation = UpdatePasswordDTO.class))) @RequestBody @Valid UpdatePasswordDTO passwordUpdateDTO
    ) {
        try {
            UserEntity userEntity = (UserEntity) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            logger.info("Received request for updating passwaord for user {}", userEntity.getUsername());
            if (!userEntity.getUsername().equals(passwordUpdateDTO.getEmailAddress())) {
                throw new CredentialsMismatchException("Could not verify user identity. Provided credentials do not match with that of the authorized user");
            }
            MinimalUserDTO minimalUser = userService.updateUserPassword(passwordUpdateDTO);
            return ResponseEntity.status(HttpStatus.OK).body(minimalUser);
        } catch (NullPointerException e) {
            throw new UnauthorisedResourceAccess("Missing security context.");
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User soft-deleted successfully successfully", content = @Content(schema = @Schema(implementation = MinimalUserDTO.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorised access of resource", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/me")
    public ResponseEntity<?> deleteUser() {
        try {
            UserEntity user = (UserEntity) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            logger.info("Received request to delete user {}", user.getUsername());
            MinimalUserDTO minimalUserDTO = userService.deleteUser(user);
            return ResponseEntity.status(HttpStatus.OK).body(minimalUserDTO);
        } catch (NullPointerException ex) {
            throw new UnauthorisedResourceAccess("Missing security context.");
        }
    }
}
