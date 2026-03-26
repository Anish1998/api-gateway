package com.apigateway.exception;

import com.apigateway.dto.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("BadCredentialsException → 401")
    void badCredentials_returns401() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleBadCredentials(new BadCredentialsException("bad"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().isSuccess()).isFalse();
    }

    @Test
    @DisplayName("AccessDeniedException → 403")
    void accessDenied_returns403() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleAccessDenied(new AccessDeniedException("denied"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("ResourceNotFoundException → 404")
    void notFound_returns404() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleNotFound(new ResourceNotFoundException("missing"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("UserAlreadyExistsException → 409")
    void conflict_returns409() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleConflict(new UserAlreadyExistsException("dup"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("RateLimitException → 429")
    void rateLimit_returns429() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleRateLimit(new RateLimitException("slow down"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    @DisplayName("DisabledException → 403")
    void disabled_returns403() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleDisabled(new DisabledException("disabled"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("LockedException → 403")
    void locked_returns403() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleLocked(new LockedException("locked"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("Generic exception → 500")
    void generic_returns500() {
        ResponseEntity<ApiResponse<Void>> res = handler.handleGeneric(new RuntimeException("boom"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    @DisplayName("MethodArgumentNotValidException → 400 with detail")
    void validation_returns400() throws Exception {
        BeanPropertyBindingResult bindingResult =
            new BeanPropertyBindingResult(new Object(), "req");
        bindingResult.addError(new FieldError("req", "username", "Username is required"));

        MethodArgumentNotValidException ex =
            new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<ApiResponse<Void>> res = handler.handleValidation(ex);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().getError().getDetail()).contains("Username is required");
    }
}
