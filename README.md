# Production API Gateway

[![CI/CD Pipeline](https://github.com/AnishAntil/api-gateway/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/AnishAntil/api-gateway/actions/workflows/ci-cd.yml)
[![Coverage](https://img.shields.io/badge/coverage-85%25%2B-brightgreen)](https://github.com/AnishAntil/api-gateway/actions)
[![Java](https://img.shields.io/badge/Java-17%2B-orange?logo=openjdk)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen?logo=spring)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-ready-blue?logo=docker)](./docker/Dockerfile)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow)](LICENSE)

A **production-grade REST API Gateway** built with Spring Boot 3.2 featuring stateless JWT authentication, fine-grained role-based access control, per-user/per-IP rate limiting, full request audit logging, Flyway-managed schema migrations, Swagger/OpenAPI 3.1 documentation, JaCoCo-enforced 85 %+ test coverage, Docker containerization, and Kubernetes manifests with HPA + PDB.

---

## Screenshots

### Swagger / OpenAPI UI
> Interactive documentation auto-generated from annotations — every endpoint is try-able directly from the browser.

![Swagger UI](docs/screenshots/swagger-ui.png)

![Swagger UI – Auth Endpoints](docs/screenshots/swagger-auth.png)

### H2 Database Console (local dev)
> Built-in visual database browser available at `/h2-console` when running with the `local` profile.

![H2 Console](docs/screenshots/h2-console.png)

### Actuator Health Endpoint
> Spring Actuator health check at `/actuator/health` — used by Kubernetes liveness/readiness probes.

![Actuator Health](docs/screenshots/actuator-health.png)

### Live API Responses

**POST `/api/v1/auth/login`** — returns a signed JWT:
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "user": {
      "id": 1,
      "username": "admin",
      "email": "admin@example.com",
      "roles": ["ROLE_USER", "ROLE_ADMIN"]
    }
  }
}
```

**GET `/api/v1/admin/audit-logs`** — full request audit trail with correlation IDs:
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "action": "POST /api/v1/auth/login",
        "method": "POST",
        "statusCode": 200,
        "ipAddress": "127.0.0.1",
        "durationMs": 783,
        "requestId": "768d7f07-f14f-4e8b-889e-6669b798f910"
      }
    ],
    "totalElements": 34,
    "totalPages": 12
  }
}
```

**Rate limit headers** on every response:
```
X-RateLimit-Remaining: 97
X-Request-Id: dabf49cf-0004-40c5-88e1-4e6fef6ef6eb
```

---

## Table of Contents

- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Features](#features)
- [Quick Start](#quick-start)
  - [Prerequisites](#prerequisites)
  - [Run with Docker Compose](#run-with-docker-compose)
  - [Run locally (Maven)](#run-locally-maven)
- [API Reference](#api-reference)
  - [Authentication](#authentication)
  - [Users](#users)
  - [Admin](#admin)
- [Configuration](#configuration)
- [Database Schema](#database-schema)
- [Testing](#testing)
- [Docker](#docker)
- [Kubernetes Deployment](#kubernetes-deployment)
- [CI/CD](#cicd)
- [Security Hardening](#security-hardening)
- [Project Structure](#project-structure)

---

## Architecture

```
┌──────────────────────────────────────────────────────────────────────┐
│                        Client (Browser / Mobile)                     │
└─────────────────────────────┬────────────────────────────────────────┘
                              │  HTTPS
                              ▼
┌──────────────────────────────────────────────────────────────────────┐
│              Kubernetes Ingress (nginx + cert-manager TLS)           │
└─────────────────────────────┬────────────────────────────────────────┘
                              │
                              ▼
┌──────────────────────────────────────────────────────────────────────┐
│                       Spring Boot API Gateway                        │
│                                                                      │
│  ┌──────────────┐   ┌──────────────────┐   ┌─────────────────────┐  │
│  │ RateLimit    │──▶│ JWT Auth Filter  │──▶│ Request Logger      │  │
│  │ Filter       │   │ (validates token)│   │ (MDC + audit async) │  │
│  └──────────────┘   └──────────────────┘   └──────────┬──────────┘  │
│                                                        │             │
│  ┌─────────────────────────────────────────────────────▼──────────┐  │
│  │                   Spring Security (Method-level RBAC)          │  │
│  └───────────────────┬──────────────┬──────────────────┬──────────┘  │
│                      │              │                  │             │
│           ┌──────────▼───┐  ┌───────▼──────┐  ┌───────▼──────────┐  │
│           │ AuthController│  │UserController│  │ AdminController  │  │
│           │  /auth/**     │  │  /users/**   │  │   /admin/**      │  │
│           └──────────┬───┘  └───────┬──────┘  └───────┬──────────┘  │
│                      │              │                  │             │
│           ┌──────────▼──────────────▼──────────────────▼──────────┐  │
│           │               Service Layer                            │  │
│           │  AuthService  │  UserService  │  AuditLogService       │  │
│           └──────────────────────┬─────────────────────────────────┘  │
│                                  │                                   │
│           ┌──────────────────────▼─────────────────────────────────┐  │
│           │            Spring Data JPA + Flyway                    │  │
│           └──────────────────────┬─────────────────────────────────┘  │
└──────────────────────────────────┼──────────────────────────────────┘
                                   │  JDBC / PostgreSQL wire protocol
                                   ▼
┌──────────────────────────────────────────────────────────────────────┐
│                       PostgreSQL 16                                  │
│   tables: users │ roles │ user_roles │ audit_logs                   │
│   migrations managed by Flyway (V1, V2, ...)                        │
└──────────────────────────────────────────────────────────────────────┘
```

### Request Lifecycle

```
Incoming Request
      │
      ├─▶ [1] RateLimitFilter        – bucket4j token-bucket per user/IP
      │         │ 429 if exceeded
      │
      ├─▶ [2] JwtAuthenticationFilter – parse & validate JWT
      │         │ 401 on expired / malformed
      │
      ├─▶ [3] Spring Security         – authorisation rules + method security
      │         │ 403 on insufficient role
      │
      ├─▶ [4] Controller / Service    – business logic + transaction
      │
      └─▶ [5] RequestLoggingFilter    – async audit log write + MDC clear
                │
                └─▶ AuditLog table (async, isolated transaction)
```

---

## Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 21 (LTS) |
| Framework | Spring Boot | 3.2.x |
| Security | Spring Security + JJWT | 6.x / 0.12.x |
| Database | PostgreSQL | 16 |
| ORM | Spring Data JPA / Hibernate | 6.x |
| Schema Migrations | Flyway | 10.x |
| Rate Limiting | Bucket4j | 8.x |
| API Docs | SpringDoc OpenAPI (Swagger UI) | 2.3.x |
| Build | Maven | 3.9.x |
| Testing | JUnit 5 + Mockito + Testcontainers | — |
| Coverage | JaCoCo (≥ 85 %) | 0.8.x |
| Container | Docker (multi-stage Alpine JRE) | — |
| Orchestration | Kubernetes + HPA + PDB | 1.28+ |
| CI/CD | GitHub Actions | — |
| Observability | Spring Actuator + SLF4J/MDC | — |

---

## Features

- **JWT Authentication** — stateless Bearer tokens, configurable TTL, BCrypt-12 password hashing
- **Role-Based Access Control** — `ROLE_USER`, `ROLE_ADMIN`, `ROLE_MODERATOR`; method-level with `@PreAuthorize`
- **Rate Limiting** — Bucket4j token-bucket per authenticated user or client IP; returns `X-RateLimit-Remaining` header
- **Request Audit Logging** — every request logged asynchronously with `X-Request-Id`, duration, status code, and user info
- **Structured Logging** — MDC correlation IDs propagated through the full request chain
- **PostgreSQL** — normalised schema, FK constraints, partial indexes, HikariCP connection pool
- **Flyway Migrations** — versioned SQL scripts, baseline-on-migrate safe
- **OpenAPI 3.1 / Swagger UI** — auto-generated from annotations, JWT auth pre-wired
- **Account Security** — lockout after failed login attempts, soft-delete users
- **Spring Actuator** — `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus`
- **Security Headers** — HSTS, X-Frame-Options, Content-Type nosniff, Referrer-Policy
- **Docker** — multi-stage build, non-root user, layered Spring Boot JAR
- **Kubernetes** — Deployment + HPA (CPU/memory) + PDB + Ingress + TLS

---

## Quick Start

### Prerequisites

| Tool | Version |
|---|---|
| JDK | 21+ |
| Maven | 3.9+ |
| Docker & Docker Compose | 24+ |
| PostgreSQL | 16+ (or use Docker) |

### Run with Docker Compose

```bash
# Clone the repository
git clone https://github.com/AnishAntil/api-gateway.git
cd api-gateway

# Copy and configure environment (edit JWT_SECRET at minimum!)
cp .env.example .env

# Build image and start services
docker compose -f docker/docker-compose.yml up --build

# API is available at http://localhost:8080
# Swagger UI at     http://localhost:8080/swagger-ui.html
```

### Run locally (Maven)

```bash
# 1. Start PostgreSQL
docker run -d \
  --name apigateway-pg \
  -e POSTGRES_DB=apigateway \
  -e POSTGRES_USER=apigateway \
  -e POSTGRES_PASSWORD=apigateway \
  -p 5432:5432 \
  postgres:16-alpine

# 2. Set environment variables
export DB_URL=jdbc:postgresql://localhost:5432/apigateway
export DB_USERNAME=apigateway
export DB_PASSWORD=apigateway
export JWT_SECRET=bXlTdXBlclNlY3JldEtleVRoYXRJc0xvbmdFbm91Z2hGb3JIUZE=

# 3. Run
./mvnw spring-boot:run

# API:        http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui.html
```

---

## API Reference

### Authentication

All protected endpoints require:
```
Authorization: Bearer <jwt-token>
```

#### Register
```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "P@ssw0rd1!"
}
```

**Response `201 Created`**
```json
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "accessToken": "eyJhbGci...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "user": {
      "id": 1,
      "username": "john_doe",
      "email": "john@example.com",
      "roles": ["ROLE_USER"]
    }
  }
}
```

#### Login
```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "john_doe",
  "password": "P@ssw0rd1!"
}
```

### Users

| Method | Endpoint | Role | Description |
|---|---|---|---|
| `GET` | `/api/v1/users/me` | Any authenticated | Own profile |
| `GET` | `/api/v1/users` | `ADMIN` | Paginated list |
| `GET` | `/api/v1/users/{id}` | `ADMIN` or owner | Get by ID |
| `PATCH` | `/api/v1/users/{id}` | `ADMIN` or owner | Update email/password |
| `DELETE` | `/api/v1/users/{id}` | `ADMIN` | Soft-delete |

### Admin

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/v1/admin/audit-logs` | Filterable audit log |
| `POST` | `/api/v1/admin/users/{id}/roles/{role}` | Assign role |
| `DELETE` | `/api/v1/admin/users/{id}/roles/{role}` | Revoke role |

**Default admin credentials** (change immediately in production):
```
username: admin
password: Admin@1234!
```

---

## Configuration

All settings are externalisable via environment variables:

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/apigateway` | JDBC connection URL |
| `DB_USERNAME` | `apigateway` | Database user |
| `DB_PASSWORD` | `apigateway` | Database password |
| `JWT_SECRET` | *(base64 key)* | **Change in production!** 256-bit base64 HMAC key |
| `JWT_EXPIRATION_MS` | `3600000` | Token TTL in milliseconds |
| `RATE_LIMIT_ENABLED` | `true` | Toggle rate limiting |
| `RATE_LIMIT_CAPACITY` | `100` | Max tokens per bucket |
| `RATE_LIMIT_REFILL_TOKENS` | `100` | Tokens added per refill window |
| `RATE_LIMIT_REFILL_SECONDS` | `60` | Refill window in seconds |
| `PORT` | `8080` | Server port |

Generate a secure JWT secret:
```bash
openssl rand -base64 32
```

---

## Database Schema

```
┌─────────────┐       ┌────────────────┐       ┌────────────┐
│    users    │       │   user_roles   │       │   roles    │
├─────────────┤       ├────────────────┤       ├────────────┤
│ id (PK)     │◀──────│ user_id (FK)   │──────▶│ id (PK)    │
│ username UK │       │ role_id (FK)   │       │ name UK    │
│ email UK    │       └────────────────┘       └────────────┘
│ password_hash│
│ enabled     │       ┌──────────────────────────────────────┐
│ account_    │       │              audit_logs              │
│  non_locked │       ├──────────────────────────────────────┤
│ failed_     │       │ id (PK)                              │
│  attempts   │       │ user_id (FK, nullable)               │
│ created_at  │       │ username, action, resource           │
│ updated_at  │       │ method, status_code, ip_address      │
└─────────────┘       │ user_agent, duration_ms, request_id  │
                      │ created_at                           │
                      └──────────────────────────────────────┘
```

Indexes: `users(username)`, `users(email)`, `users(enabled)`, `audit_logs(user_id)`, `audit_logs(created_at DESC)`, `audit_logs(action)`, partial index on `audit_logs(status_code) WHERE status_code >= 400`.

---

## Testing

```bash
# Run all tests with coverage report
./mvnw verify

# Run only unit tests
./mvnw test

# Run only integration tests
./mvnw verify -Dit.test="*IntegrationTest"

# Open coverage report
open target/site/jacoco/index.html
```

**Test matrix:**

| Layer | Framework | Count |
|---|---|---|
| Unit – Services | JUnit 5 + Mockito | 30+ |
| Unit – Filters | JUnit 5 + Mockito | 12+ |
| Unit – Exception Handler | JUnit 5 | 9+ |
| Slice – Controllers | `@WebMvcTest` + MockMvc | 10+ |
| Integration | `@SpringBootTest` + H2 | 5+ |

JaCoCo enforces **≥ 85 % line coverage** at build time — the `verify` goal fails below this threshold.

---

## Docker

```bash
# Build image
docker build -f docker/Dockerfile -t api-gateway:latest .

# Run container
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/apigateway \
  -e DB_USERNAME=apigateway \
  -e DB_PASSWORD=apigateway \
  -e JWT_SECRET=<your-base64-secret> \
  api-gateway:latest

# Full stack via Compose
docker compose -f docker/docker-compose.yml up -d
docker compose -f docker/docker-compose.yml logs -f api-gateway
```

The Dockerfile uses a **two-stage build**:
1. `eclipse-temurin:21-jdk-alpine` — Maven build + layered JAR extraction
2. `eclipse-temurin:21-jre-alpine` — minimal runtime, non-root user, Spring Boot layer cache

---

## Kubernetes Deployment

```bash
# Apply manifests in order
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/secret.yaml        # edit real values first!
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
kubectl apply -f k8s/ingress.yaml

# Watch rollout
kubectl rollout status deployment/api-gateway -n api-gateway

# Scale manually
kubectl scale deployment/api-gateway --replicas=5 -n api-gateway

# Check HPA
kubectl get hpa -n api-gateway
```

Kubernetes features included:
- **RollingUpdate** strategy (zero downtime)
- **HorizontalPodAutoscaler** — scales 2–10 pods on CPU > 70 % or memory > 80 %
- **PodDisruptionBudget** — minimum 2 pods always available during disruptions
- **SecurityContext** — non-root, read-only filesystem, dropped all Linux capabilities
- **Pod Anti-Affinity** — prefers spreading pods across nodes
- **Liveness / Readiness / Startup probes** via Spring Actuator

---

## CI/CD

GitHub Actions pipeline (`.github/workflows/ci-cd.yml`):

```
push / PR
    │
    ├─▶ [test]          Build + JUnit + JaCoCo (≥85%) + coverage PR comment
    ├─▶ [analysis]      SpotBugs + PMD static analysis
    ├─▶ [docker]        Multi-platform image → GitHub Container Registry
    │
    ├─▶ [deploy-staging]   kubectl rollout (develop branch)
    └─▶ [deploy-production] kubectl rollout (GitHub Release event)
```

Required repository secrets:

| Secret | Description |
|---|---|
| `KUBE_CONFIG_STAGING` | Base64-encoded kubeconfig for staging cluster |
| `KUBE_CONFIG_PROD` | Base64-encoded kubeconfig for production cluster |

`GITHUB_TOKEN` is provided automatically for GHCR image push.

---

## Security Hardening

| Measure | Implementation |
|---|---|
| Password hashing | BCrypt cost-12 |
| Token signing | HMAC-SHA256, 256-bit key |
| Token expiry | Configurable (default 1 h) |
| Account lockout | After N failed attempts |
| HTTPS enforcement | Kubernetes Ingress TLS + HSTS header |
| Security headers | X-Frame-Options, X-Content-Type-Options, Referrer-Policy |
| Non-root container | UID 1000, read-only root filesystem |
| Input validation | Bean Validation on all DTOs |
| SQL injection | JPA parameterised queries only |
| Secrets management | Env vars / Kubernetes Secrets (Sealed Secrets recommended) |

---

## Project Structure

```
api-gateway/
├── .github/workflows/ci-cd.yml        GitHub Actions pipeline
├── docker/
│   ├── Dockerfile                     Multi-stage build
│   └── docker-compose.yml             Full local stack
├── k8s/
│   ├── namespace.yaml
│   ├── configmap.yaml
│   ├── secret.yaml
│   ├── deployment.yaml                Rolling update, probes, security context
│   ├── service.yaml                   ClusterIP + HPA + PDB
│   └── ingress.yaml                   nginx + TLS
├── src/
│   ├── main/java/com/apigateway/
│   │   ├── ApiGatewayApplication.java
│   │   ├── config/
│   │   │   ├── SecurityConfig.java    JWT filter chain, RBAC rules
│   │   │   ├── OpenApiConfig.java     Swagger / OpenAPI 3.1
│   │   │   └── JpaConfig.java         Auditing, transactions
│   │   ├── controller/
│   │   │   ├── AuthController.java    POST /auth/register, /auth/login
│   │   │   ├── UserController.java    GET|PATCH|DELETE /users/**
│   │   │   └── AdminController.java   GET /admin/audit-logs, role management
│   │   ├── domain/
│   │   │   ├── entity/                User, Role, AuditLog
│   │   │   └── repository/            Spring Data JPA interfaces
│   │   ├── dto/                       Request/response DTOs with validation
│   │   ├── exception/                 Custom exceptions + GlobalExceptionHandler
│   │   ├── filter/
│   │   │   ├── JwtAuthenticationFilter.java
│   │   │   ├── RateLimitFilter.java   Bucket4j token-bucket
│   │   │   └── RequestLoggingFilter.java MDC + async audit log
│   │   └── service/
│   │       ├── AuthService.java
│   │       ├── UserService.java
│   │       ├── JwtService.java
│   │       ├── RateLimitService.java
│   │       └── AuditLogService.java
│   ├── main/resources/
│   │   ├── application.yml
│   │   ├── application-test.yml
│   │   └── db/migration/
│   │       ├── V1__init_schema.sql
│   │       └── V2__seed_data.sql
│   └── test/java/com/apigateway/
│       ├── controller/                @WebMvcTest slices
│       ├── service/                   Mockito unit tests
│       ├── filter/                    Filter unit tests
│       ├── exception/                 Handler unit tests
│       └── integration/               Full-context tests with H2
└── pom.xml
```

---

## License

MIT © 2025 — see [LICENSE](LICENSE) for details.
