package com.apigateway.service;

import com.apigateway.domain.entity.Role;
import com.apigateway.domain.entity.User;
import com.apigateway.domain.repository.RoleRepository;
import com.apigateway.domain.repository.UserRepository;
import com.apigateway.dto.AuthRequest;
import com.apigateway.dto.AuthResponse;
import com.apigateway.dto.RegisterRequest;
import com.apigateway.exception.UserAlreadyExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock AuthenticationManager authenticationManager;
    @Mock UserDetailsService userDetailsService;

    @InjectMocks AuthService authService;

    private Role userRole;
    private User savedUser;

    @BeforeEach
    void setUp() {
        userRole = Role.builder().id(1L).name(Role.RoleName.ROLE_USER).build();
        savedUser = User.builder()
            .id(1L)
            .username("alice")
            .email("alice@example.com")
            .passwordHash("hashed")
            .roles(Set.of(userRole))
            .build();
    }

    // ── register ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("register – success creates user and returns token")
    void register_success() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setEmail("alice@example.com");
        req.setPassword("P@ssw0rd1!");

        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(roleRepository.findByName(Role.RoleName.ROLE_USER)).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserDetails ud = mock(UserDetails.class);
        when(userDetailsService.loadUserByUsername("alice")).thenReturn(ud);
        when(jwtService.generateToken(ud)).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.register(req);

        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getUser().getUsername()).isEqualTo("alice");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("register – duplicate username throws UserAlreadyExistsException")
    void register_duplicateUsername_throws() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setEmail("alice@example.com");
        req.setPassword("P@ssw0rd1!");

        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(UserAlreadyExistsException.class)
            .hasMessageContaining("alice");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register – duplicate email throws UserAlreadyExistsException")
    void register_duplicateEmail_throws() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setEmail("alice@example.com");
        req.setPassword("P@ssw0rd1!");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(UserAlreadyExistsException.class);
    }

    // ── login ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("login – valid credentials returns token")
    void login_success() {
        AuthRequest req = new AuthRequest();
        req.setUsername("alice");
        req.setPassword("P@ssw0rd1!");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
            .thenReturn(null);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(savedUser));

        UserDetails ud = mock(UserDetails.class);
        when(userDetailsService.loadUserByUsername("alice")).thenReturn(ud);
        when(jwtService.generateToken(ud)).thenReturn("login-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.login(req);

        assertThat(response.getAccessToken()).isEqualTo("login-token");
        verify(userRepository).resetFailedAttempts("alice");
    }
}
