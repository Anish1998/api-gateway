package com.apigateway.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Set;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "JWT authentication response")
public class AuthResponse {

    @Schema(description = "JWT access token")
    private String accessToken;

    @Schema(description = "Token type", example = "Bearer")
    @Builder.Default
    private String tokenType = "Bearer";

    @Schema(description = "Token expiry in seconds", example = "3600")
    private long expiresIn;

    @Schema(description = "Authenticated user details")
    private UserDto user;

    @Data
    @Builder
    @Schema(description = "Embedded user summary")
    public static class UserDto {
        private Long id;
        private String username;
        private String email;
        private Set<String> roles;
    }
}
