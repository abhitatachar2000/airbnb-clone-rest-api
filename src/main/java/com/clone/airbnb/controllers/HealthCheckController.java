package com.clone.airbnb.controllers;

import com.clone.airbnb.dto.HealthConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

@Tag(name = "Application Health Check")
@RestController
@RequestMapping("/api/v1/health")
public class HealthCheckController {
    private final Logger logger = LoggerFactory.getLogger(getClass());
    private final ObjectMapper om = new ObjectMapper();
    @Operation(summary = "Check the application health.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Application health status is displayed.",
                    content = {
                            @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = HealthConfig.class)
                            )
                    }
            ),
            @ApiResponse(responseCode = "404",
                description = "Application is down",
                    content = @Content
            )
    })
    @GetMapping
    public ResponseEntity<?> checkHealth() {
        HealthConfig healthConfig = new HealthConfig();
        healthConfig.setApplicationStaus("running");
        logger.info("Health info published.");
        return ResponseEntity.status(HttpStatus.OK).body(om.convertValue(healthConfig, HealthConfig.class));
    }
}