package com.apigateway.integration;

import com.apigateway.domain.entity.Role;
import com.apigateway.domain.repository.RoleRepository;
import com.apigateway.dto.AuthRequest;
import com.apigateway.dto.RegisterRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Auth Integration")
class AuthIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired RoleRepository roleRepository;

    @BeforeEach
    void seedRoles() {
        if (roleRepository.findByName(Role.RoleName.ROLE_USER).isEmpty()) {
            roleRepository.save(Role.builder().name(Role.RoleName.ROLE_USER).build());
        }
        if (roleRepository.findByName(Role.RoleName.ROLE_ADMIN).isEmpty()) {
            roleRepository.save(Role.builder().name(Role.RoleName.ROLE_ADMIN).build());
        }
    }

    @Test
    @DisplayName("Full register → login flow returns JWT token")
    void registerAndLogin_fullFlow() throws Exception {
        RegisterRequest reg = new RegisterRequest();
        reg.setUsername("testuser");
        reg.setEmail("testuser@example.com");
        reg.setPassword("P@ssw0rd1!");

        // register
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        // login
        AuthRequest login = new AuthRequest();
        login.setUsername("testuser");
        login.setPassword("P@ssw0rd1!");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.user.username").value("testuser"));
    }

    @Test
    @DisplayName("Login with wrong password returns 401")
    void login_wrongPassword_returns401() throws Exception {
        // Register first
        RegisterRequest reg = new RegisterRequest();
        reg.setUsername("bobuser");
        reg.setEmail("bob@example.com");
        reg.setPassword("P@ssw0rd1!");

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
            .andExpect(status().isCreated());

        // Wrong password
        AuthRequest login = new AuthRequest();
        login.setUsername("bobuser");
        login.setPassword("WrongP@ss1!");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Register with duplicate username returns 409")
    void register_duplicateUsername_returns409() throws Exception {
        RegisterRequest reg = new RegisterRequest();
        reg.setUsername("dupuser");
        reg.setEmail("dup1@example.com");
        reg.setPassword("P@ssw0rd1!");

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
            .andExpect(status().isCreated());

        RegisterRequest dup = new RegisterRequest();
        dup.setUsername("dupuser");
        dup.setEmail("dup2@example.com");
        dup.setPassword("P@ssw0rd1!");

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dup)))
            .andExpect(status().isConflict());
    }
}
