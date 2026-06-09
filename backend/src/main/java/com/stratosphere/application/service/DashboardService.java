package com.stratosphere.application.service;

import com.stratosphere.application.dto.DashboardMetrics;
import com.stratosphere.config.CacheConfig;
import com.stratosphere.domain.common.Status;
import com.stratosphere.infrastructure.persistence.repository.AuditLogRepository;
import com.stratosphere.infrastructure.persistence.repository.OrganizationRepository;
import com.stratosphere.infrastructure.persistence.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final AuditLogRepository auditLogRepository;

    @Cacheable(value = CacheConfig.CACHE_DASHBOARD_METRICS, key = "'global'")
    @Transactional(readOnly = true)
    public DashboardMetrics metrics() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByStatus(Status.ACTIVE);
        long totalOrgs = organizationRepository.count();
        long activeOrgs = organizationRepository.countByStatus(Status.ACTIVE);

        // Monthly growth — placeholder math; replace with proper time-bucketed query in V2.
        double monthlyGrowthPct = totalUsers == 0 ? 0.0 : Math.min(100.0, (activeUsers * 100.0) / totalUsers);

        List<DashboardMetrics.RecentActivity> recent = auditLogRepository
                .findAllByOrderByOccurredAtDesc(PageRequest.of(0, 10, Sort.unsorted()))
                .stream()
                .map(a -> new DashboardMetrics.RecentActivity(
                        a.getUserEmail(),
                        a.getAction(),
                        a.getResourceType(),
                        a.getResourceId(),
                        a.getOccurredAt()))
                .collect(Collectors.toList());

        return new DashboardMetrics(
                totalUsers, activeUsers, totalOrgs, activeOrgs,
                Math.round(monthlyGrowthPct * 100.0) / 100.0,
                recent,
                Instant.now()
        );
    }
}
