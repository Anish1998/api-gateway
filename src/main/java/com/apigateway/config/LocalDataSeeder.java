package com.apigateway.config;

import com.apigateway.domain.entity.Role;
import com.apigateway.domain.entity.User;
import com.apigateway.domain.repository.RoleRepository;
import com.apigateway.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Profile("local")
@RequiredArgsConstructor
@Slf4j
public class LocalDataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seedRoles();
        seedAdmin();
    }

    private void seedRoles() {
        for (Role.RoleName name : Role.RoleName.values()) {
            if (roleRepository.findByName(name).isEmpty()) {
                roleRepository.save(Role.builder().name(name).build());
                log.info("Seeded role: {}", name);
            }
        }
    }

    private void seedAdmin() {
        if (userRepository.existsByUsername("admin")) return;

        Role adminRole = roleRepository.findByName(Role.RoleName.ROLE_ADMIN).orElseThrow();
        Role userRole  = roleRepository.findByName(Role.RoleName.ROLE_USER).orElseThrow();

        User admin = User.builder()
            .username("admin")
            .email("admin@example.com")
            .passwordHash(passwordEncoder.encode("Admin@1234!"))
            .roles(Set.of(adminRole, userRole))
            .build();

        userRepository.save(admin);
        log.info("Seeded admin user  →  username: admin  |  password: Admin@1234!");
        log.info("Swagger UI         →  http://localhost:8080/swagger-ui.html");
        log.info("H2 Console         →  http://localhost:8080/h2-console");
    }
}
