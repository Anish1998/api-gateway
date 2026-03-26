package com.apigateway.domain.repository;

import com.apigateway.domain.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findByUserId(Long userId, Pageable pageable);

    Page<AuditLog> findByCreatedAtBetween(Instant from, Instant to, Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.statusCode >= 400 ORDER BY a.createdAt DESC")
    Page<AuditLog> findErrors(Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE (:userId IS NULL OR a.userId = :userId) " +
           "AND (:action IS NULL OR a.action = :action) " +
           "AND a.createdAt BETWEEN :from AND :to")
    Page<AuditLog> search(
        @Param("userId") Long userId,
        @Param("action") String action,
        @Param("from") Instant from,
        @Param("to") Instant to,
        Pageable pageable
    );
}
