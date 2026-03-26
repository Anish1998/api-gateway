package com.apigateway.service;

import com.apigateway.domain.entity.Role;
import com.apigateway.domain.entity.User;
import com.apigateway.domain.repository.RoleRepository;
import com.apigateway.domain.repository.UserRepository;
import com.apigateway.dto.UpdateUserRequest;
import com.apigateway.dto.UserDto;
import com.apigateway.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService")
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks UserService userService;

    private User alice;
    private Role userRole;

    @BeforeEach
    void setUp() {
        userRole = Role.builder().id(1L).name(Role.RoleName.ROLE_USER).build();
        alice = User.builder()
            .id(1L)
            .username("alice")
            .email("alice@example.com")
            .passwordHash("hash")
            .enabled(true)
            .accountNonLocked(true)
            .roles(new HashSet<>(Set.of(userRole)))
            .build();

        // authenticate as alice (no admin role)
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("alice", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")))
        );
    }

    @Test
    @DisplayName("listUsers returns page of UserDto")
    void listUsers_returnsPage() {
        when(userRepository.findAllActive(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(alice)));

        var page = userService.listUsers(Pageable.unpaged());
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getUsername()).isEqualTo("alice");
    }

    @Test
    @DisplayName("getUser returns UserDto for existing ID")
    void getUser_found() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        UserDto dto = userService.getUser(1L);
        assertThat(dto.getEmail()).isEqualTo("alice@example.com");
    }

    @Test
    @DisplayName("getUser throws ResourceNotFoundException for unknown ID")
    void getUser_notFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> userService.getUser(99L))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("getMe returns currently authenticated user")
    void getMe_returnsCurrentUser() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        UserDto dto = userService.getMe();
        assertThat(dto.getUsername()).isEqualTo("alice");
    }

    @Test
    @DisplayName("updateUser changes email when caller owns the account")
    void updateUser_selfUpdate_changesEmail() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(userRepository.save(any(User.class))).thenReturn(alice);

        UpdateUserRequest req = new UpdateUserRequest();
        req.setEmail("newalice@example.com");

        UserDto dto = userService.updateUser(1L, req);
        assertThat(alice.getEmail()).isEqualTo("newalice@example.com");
    }

    @Test
    @DisplayName("deleteUser soft-deletes by setting enabled=false")
    void deleteUser_setsEnabledFalse() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(userRepository.save(any(User.class))).thenReturn(alice);

        userService.deleteUser(1L);

        assertThat(alice.isEnabled()).isFalse();
        verify(userRepository).save(alice);
    }

    @Test
    @DisplayName("assignRole adds role to user")
    void assignRole_addsRole() {
        Role adminRole = Role.builder().id(2L).name(Role.RoleName.ROLE_ADMIN).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(roleRepository.findByName(Role.RoleName.ROLE_ADMIN)).thenReturn(Optional.of(adminRole));
        when(userRepository.save(any(User.class))).thenReturn(alice);

        userService.assignRole(1L, "ROLE_ADMIN");

        assertThat(alice.getRoles()).contains(adminRole);
    }

    @Test
    @DisplayName("revokeRole removes role from user")
    void revokeRole_removesRole() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(roleRepository.findByName(Role.RoleName.ROLE_USER)).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class))).thenReturn(alice);

        userService.revokeRole(1L, "ROLE_USER");

        assertThat(alice.getRoles()).doesNotContain(userRole);
    }
}
