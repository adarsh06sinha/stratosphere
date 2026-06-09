package com.stratosphere.application.dto;

import java.time.Instant;
import java.util.List;

public record DashboardMetrics(
        long totalUsers,
        long activeUsers,
        long totalOrganizations,
        long activeOrganizations,
        double monthlyGrowthPct,
        List<RecentActivity> recentActivities,
        Instant generatedAt
) {
    public record RecentActivity(
            String userEmail,
            String action,
            String resourceType,
            String resourceId,
            Instant occurredAt
    ) {}
}
