package com.apigateway.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Bean
    public OpenAPI openAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
            .info(new Info()
                .title("Production API Gateway")
                .version("1.0.0")
                .description("""
                    Production-grade API Gateway with:
                    - **JWT Authentication** — stateless Bearer token auth
                    - **Role-Based Access Control** — USER, ADMIN, MODERATOR roles
                    - **Rate Limiting** — per-user and per-IP with Bucket4j
                    - **Request Logging** — full audit trail with MDC correlation IDs
                    - **Observability** — Spring Actuator + structured logs
                    """)
                .contact(new Contact()
                    .name("API Gateway Team")
                    .email("api-gateway@example.com"))
                .license(new License()
                    .name("MIT")
                    .url("https://opensource.org/licenses/MIT")))
            .servers(List.of(
                new Server().url(baseUrl).description("Current environment"),
                new Server().url("http://localhost:8080").description("Local development")
            ))
            .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
            .components(new Components()
                .addSecuritySchemes(securitySchemeName,
                    new SecurityScheme()
                        .name(securitySchemeName)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Provide the JWT token obtained from POST /api/v1/auth/login")));
    }
}
