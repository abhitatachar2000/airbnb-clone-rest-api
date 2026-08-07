package com.clone.airbnb.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UpdateUsernameDTO {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String currentEmailAddress;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String newEmailAddress;

    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$",
            message = "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character (@$!%*?&)"
    )
    private String password;
}
