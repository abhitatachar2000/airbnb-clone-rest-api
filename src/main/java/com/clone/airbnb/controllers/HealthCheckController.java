package com.clone.airbnb.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthCheckController {
    private final Logger logger = LoggerFactory.getLogger(getClass());

    @GetMapping
    public ResponseEntity<?> checkHealth() {
        Map<String, String> healthData = new HashMap<String, String>();
        healthData.put("application_status", "running");
        logger.info("Health info published.");
        return ResponseEntity.status(HttpStatus.OK).body(healthData);
    }
}