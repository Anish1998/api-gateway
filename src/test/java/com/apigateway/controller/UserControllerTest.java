package com.apigateway.controller;

import com.apigateway.config.SecurityConfig;
import com.apigateway.dto.UserDto;
import com.apigateway.exception.ResourceNotFoundException;
import com.apigateway.filter.JwtAuthenticationFilter;
import com.apigateway.filter.RateLimitFilter;
import com.apigateway.filter.RequestLoggingFilter;
import com.apigateway.service.JwtService;
import com.apigateway.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class,
         RateLimitFilter.class, RequestLoggingFilter.class})
@DisplayName("UserController")
class UserControllerTest {

    @Autowired MockMvc mockMvc;

    @MockBean UserService userService;
    @MockBean JwtService jwtService;
    @MockBean com.apigateway.service.UserDetailsServiceImpl userDetailsService;
    @MockBean com.apigateway.service.RateLimitService rateLimitService;
    @MockBean com.apigateway.service.AuditLogService auditLogService;

    private UserDto sampleUser() {
        return UserDto.builder()
            .id(1L).username("alice").email("alice@example.com")
            .enabled(true).accountNonLocked(true)
            .roles(Set.of("ROLE_USER"))
            .createdAt(Instant.now()).updatedAt(Instant.now())
            .build();
    }

    @Test
    @DisplayName("GET /api/v1/users/me – 401 when unauthenticated")
    void getMe_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    @DisplayName("GET /api/v1/users/me – 200 returns current user")
    void getMe_authenticated_returns200() throws Exception {
        when(rateLimitService.tryConsume(any())).thenReturn(true);
        when(rateLimitService.getAvailableTokens(any())).thenReturn(99L);
        when(userService.getMe()).thenReturn(sampleUser());

        mockMvc.perform(get("/api/v1/users/me"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.username").value("alice"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    @DisplayName("GET /api/v1/users – 403 for non-admin")
    void listUsers_nonAdmin_returns403() throws Exception {
        when(rateLimitService.tryConsume(any())).thenReturn(true);
        when(rateLimitService.getAvailableTokens(any())).thenReturn(99L);

        mockMvc.perform(get("/api/v1/users"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("GET /api/v1/users/{id} – 404 for unknown user")
    void getUser_notFound_returns404() throws Exception {
        when(rateLimitService.tryConsume(any())).thenReturn(true);
        when(rateLimitService.getAvailableTokens(any())).thenReturn(99L);
        when(userService.getUser(99L)).thenThrow(new ResourceNotFoundException("User not found: 99"));

        mockMvc.perform(get("/api/v1/users/99"))
            .andExpect(status().isNotFound());
    }
}
