package com.stratosphere.api.controller;

import com.stratosphere.api.wrapper.ApiResponse;
import com.stratosphere.application.dto.DashboardMetrics;
import com.stratosphere.application.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "Aggregate platform metrics")
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Returns counts, growth and recent activity")
    @GetMapping("/metrics")
    public ResponseEntity<ApiResponse<DashboardMetrics>> metrics() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.metrics()));
    }
}
