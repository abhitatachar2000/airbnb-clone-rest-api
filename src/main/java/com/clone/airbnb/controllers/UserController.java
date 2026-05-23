package com.clone.airbnb.controllers;
import com.clone.airbnb.controllers.helper.ErrorResponse;
import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.services.interfaces.UserServiceInterface;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("api/v1/users")
public class UserController {
    private final UserServiceInterface userService;
    private final ObjectMapper om = new ObjectMapper();
    private final Logger logger = LoggerFactory.getLogger(getClass());

    @PreAuthorize("hasRole('ADMIN')")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lists all users", content = @Content(schema = @Schema(implementation = List.class))),
            @ApiResponse(responseCode = "401", description = "Restricted to ADMIN access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping()
    public ResponseEntity<?> getAllUsers() throws JsonProcessingException {
        try {
            List<MinimalUserDTO> allUsers = userService.retrieveAllUsers();
            return ResponseEntity.status(HttpStatus.OK).body(om.writeValueAsString(allUsers));
        } catch (Exception e) {
            String errorMsg = String.format("Fetching all users failed. Following error occurred: %s", e.getMessage());
            logger.error(errorMsg);
            ErrorResponse error = new ErrorResponse();
            error.setTimestamp(Instant.now().toString());
            error.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.toString());
            error.setError(errorMsg);
            error.setPath("/api/v1/users");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(om.writeValueAsString(error));
        }
    }
}
