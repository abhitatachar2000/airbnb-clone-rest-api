package com.clone.airbnb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RefreshTokenDTO {
    @NotNull(message = "Refresh token cannot be null")
    @NotEmpty(message = "Refresh token cannot be empty")
    @NotBlank(message = "Refresh token cannot be blank")
    private String refreshToken;
}
