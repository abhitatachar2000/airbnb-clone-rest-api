package com.clone.airbnb.controllers.helper;

import lombok.Data;

@Data
public class ErrorResponse {
    private String timestamp;
    private String status;
    private String error;
    private String path;
}
