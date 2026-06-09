package com.stratosphere.application.service;

import com.stratosphere.infrastructure.persistence.entity.AuditLogEntity;
import com.stratosphere.infrastructure.persistence.repository.AuditLogRepository;
import com.stratosphere.security.SecurityUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.UUID;

/**
 * Records audit events asynchronously. Failures here must never fail the
 * triggering business operation; we swallow them and log loudly.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;

    @Async
    public void record(String action, String resourceType, String resourceId, String details) {
        try {
            HttpServletRequest req = currentRequest();
            String ip = req != null ? req.getRemoteAddr() : null;
            String ua = req != null ? req.getHeader("User-Agent") : null;

            AuditLogEntity entity = AuditLogEntity.builder()
                    .userId(SecurityUtil.currentUserId().orElse(null))
                    .userEmail(SecurityUtil.currentEmail().orElse("anonymous"))
                    .action(action)
                    .resourceType(resourceType)
                    .resourceId(resourceId)
                    .details(details)
                    .ipAddress(ip)
                    .userAgent(ua)
                    .occurredAt(Instant.now())
                    .build();
            repository.save(entity);
        } catch (Exception ex) {
            log.warn("Audit log write failed (action={}): {}", action, ex.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes sra) {
            return sra.getRequest();
        }
        return null;
    }

    // Useful when the caller wants to reserve an ID for correlation; not used by callers yet.
    public String newCorrelationStub() {
        return UUID.randomUUID().toString();
    }
}
