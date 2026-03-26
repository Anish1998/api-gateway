package com.apigateway.filter;

import com.apigateway.domain.entity.AuditLog;
import com.apigateway.service.AuditLogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Order(2)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private final AuditLogService auditLogService;

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String requestId = UUID.randomUUID().toString();
        long startTime = System.currentTimeMillis();

        MDC.put("requestId", requestId);
        MDC.put("method", request.getMethod());
        MDC.put("uri", request.getRequestURI());

        response.setHeader("X-Request-Id", requestId);

        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);

        try {
            filterChain.doFilter(request, responseWrapper);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            int status = responseWrapper.getStatus();

            log.info("[{}] {} {} -> {} ({}ms)",
                requestId, request.getMethod(), request.getRequestURI(), status, duration);

            persistAuditLog(request, requestId, status, duration);

            responseWrapper.copyBodyToResponse();
            MDC.clear();
        }
    }

    private void persistAuditLog(HttpServletRequest request, String requestId, int status, long duration) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = (auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getPrincipal()))
                ? auth.getName() : null;

            AuditLog entry = AuditLog.builder()
                .username(username)
                .action(request.getMethod() + " " + request.getRequestURI())
                .resource(request.getRequestURI())
                .method(request.getMethod())
                .statusCode(status)
                .ipAddress(getClientIp(request))
                .userAgent(request.getHeader("User-Agent"))
                .durationMs(duration)
                .requestId(requestId)
                .build();

            auditLogService.log(entry);
        } catch (Exception ex) {
            log.error("Failed to create audit log entry: {}", ex.getMessage());
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
