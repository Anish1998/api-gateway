package com.apigateway.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standard API envelope")
public class ApiResponse<T> {

    @Schema(description = "Whether the request succeeded")
    private boolean success;

    @Schema(description = "Human-readable message")
    private String message;

    @Schema(description = "Response payload")
    private T data;

    @Schema(description = "Error details (only on failure)")
    private ErrorDetail error;

    @Builder.Default
    @Schema(description = "Server timestamp of the response")
    private Instant timestamp = Instant.now();

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder().success(true).data(data).build();
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return ApiResponse.<T>builder().success(true).message(message).data(data).build();
    }

    public static <T> ApiResponse<T> fail(String message, String code) {
        return ApiResponse.<T>builder()
            .success(false)
            .message(message)
            .error(ErrorDetail.builder().code(code).build())
            .build();
    }

    @Data
    @Builder
    @Schema(description = "Structured error detail")
    public static class ErrorDetail {
        private String code;
        private String detail;
    }
}
