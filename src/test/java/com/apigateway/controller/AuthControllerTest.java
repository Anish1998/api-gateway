package com.apigateway.controller;

import com.apigateway.config.SecurityConfig;
import com.apigateway.dto.AuthRequest;
import com.apigateway.dto.AuthResponse;
import com.apigateway.dto.RegisterRequest;
import com.apigateway.exception.UserAlreadyExistsException;
import com.apigateway.filter.JwtAuthenticationFilter;
import com.apigateway.filter.RateLimitFilter;
import com.apigateway.filter.RequestLoggingFilter;
import com.apigateway.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class,
         RateLimitFilter.class, RequestLoggingFilter.class})
@DisplayName("AuthController")
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean AuthService authService;
    @MockBean com.apigateway.service.JwtService jwtService;
    @MockBean com.apigateway.service.UserDetailsServiceImpl userDetailsService;
    @MockBean com.apigateway.service.RateLimitService rateLimitService;
    @MockBean com.apigateway.service.AuditLogService auditLogService;

    private AuthResponse sampleResponse() {
        return AuthResponse.builder()
            .accessToken("sample.jwt.token")
            .expiresIn(3600)
            .user(AuthResponse.UserDto.builder()
                .id(1L).username("alice").email("alice@example.com")
                .roles(Set.of("ROLE_USER")).build())
            .build();
    }

    @Test
    @DisplayName("POST /api/v1/auth/register – 201 on valid payload")
    void register_valid_returns201() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setEmail("alice@example.com");
        req.setPassword("P@ssw0rd1!");

        when(authService.register(any())).thenReturn(sampleResponse());
        when(rateLimitService.tryConsume(any())).thenReturn(true);
        when(rateLimitService.getAvailableTokens(any())).thenReturn(99L);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.accessToken").value("sample.jwt.token"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/register – 400 on blank username")
    void register_blankUsername_returns400() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("");
        req.setEmail("alice@example.com");
        req.setPassword("P@ssw0rd1!");

        when(rateLimitService.tryConsume(any())).thenReturn(true);
        when(rateLimitService.getAvailableTokens(any())).thenReturn(99L);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /api/v1/auth/register – 409 on duplicate username")
    void register_duplicate_returns409() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setEmail("alice@example.com");
        req.setPassword("P@ssw0rd1!");

        when(rateLimitService.tryConsume(any())).thenReturn(true);
        when(rateLimitService.getAvailableTokens(any())).thenReturn(99L);
        when(authService.register(any())).thenThrow(new UserAlreadyExistsException("alice taken"));

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /api/v1/auth/login – 200 on valid credentials")
    void login_valid_returns200() throws Exception {
        AuthRequest req = new AuthRequest();
        req.setUsername("alice");
        req.setPassword("P@ssw0rd1!");

        when(authService.login(any())).thenReturn(sampleResponse());
        when(rateLimitService.tryConsume(any())).thenReturn(true);
        when(rateLimitService.getAvailableTokens(any())).thenReturn(99L);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").value("sample.jwt.token"));
    }
}
