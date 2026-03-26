package com.apigateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "Payload for updating user profile")
public class UpdateUserRequest {

    @Email(message = "Must be a valid email address")
    @Schema(example = "newemail@example.com")
    private String email;

    @Size(min = 8, max = 128)
    @Schema(description = "New password (optional)", example = "NewP@ss123!")
    private String password;
}
