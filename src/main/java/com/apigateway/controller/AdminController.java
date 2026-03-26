package com.apigateway.controller;

import com.apigateway.domain.entity.AuditLog;
import com.apigateway.dto.ApiResponse;
import com.apigateway.service.AuditLogService;
import com.apigateway.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Administrative operations — ADMIN role required")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final AuditLogService auditLogService;
    private final UserService userService;

    @GetMapping("/audit-logs")
    @Operation(summary = "Paginated audit log with optional filters")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> getAuditLogs(
        @Parameter(description = "Filter by user ID") @RequestParam(required = false) Long userId,
        @Parameter(description = "Filter by action string") @RequestParam(required = false) String action,
        @Parameter(description = "From timestamp (ISO-8601)") @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
        @Parameter(description = "To timestamp (ISO-8601)") @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
        @ParameterObject @PageableDefault(size = 50) Pageable pageable
    ) {
        Instant effectiveFrom = (from != null) ? from : Instant.EPOCH;
        Instant effectiveTo = (to != null) ? to : Instant.now();
        Page<AuditLog> logs = auditLogService.search(userId, action, effectiveFrom, effectiveTo, pageable);
        return ResponseEntity.ok(ApiResponse.ok(logs));
    }

    @PostMapping("/users/{userId}/roles/{roleName}")
    @Operation(summary = "Assign a role to a user")
    public ResponseEntity<ApiResponse<Void>> assignRole(
        @PathVariable Long userId,
        @PathVariable String roleName
    ) {
        userService.assignRole(userId, roleName);
        return ResponseEntity.ok(ApiResponse.ok("Role assigned", null));
    }

    @DeleteMapping("/users/{userId}/roles/{roleName}")
    @Operation(summary = "Revoke a role from a user")
    public ResponseEntity<ApiResponse<Void>> revokeRole(
        @PathVariable Long userId,
        @PathVariable String roleName
    ) {
        userService.revokeRole(userId, roleName);
        return ResponseEntity.ok(ApiResponse.ok("Role revoked", null));
    }
}
