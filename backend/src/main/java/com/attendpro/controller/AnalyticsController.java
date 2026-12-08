package com.attendpro.controller;

import com.attendpro.dto.AnalyticsDtos.AnalyticsDashboardResponse;
import com.attendpro.security.UserPrincipal;
import com.attendpro.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AnalyticsDashboardResponse> dashboard(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) Long classId,
        @RequestParam(required = false) Long studentId
    ) {
        return ResponseEntity.ok(analyticsService.getDashboardAnalytics(principal, classId, studentId));
    }
}
