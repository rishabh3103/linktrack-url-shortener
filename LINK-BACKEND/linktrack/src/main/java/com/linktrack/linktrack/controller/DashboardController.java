package com.linktrack.linktrack.controller;

import com.linktrack.linktrack.dto.analytics.BreakdownItem;
import com.linktrack.linktrack.dto.analytics.ClickTimeSeriesPoint;
import com.linktrack.linktrack.dto.analytics.DashboardSummaryResponse;
import com.linktrack.linktrack.dto.analytics.TopLinkResponse;
import com.linktrack.linktrack.dto.common.ApiResponse;
import com.linktrack.linktrack.security.UserPrincipal;
import com.linktrack.linktrack.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Authenticated REST endpoints powering dashboard KPI cards and aggregated analytics charts.
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> summary(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardSummary(principal)));
    }

    @GetMapping("/clicks")
    public ResponseEntity<ApiResponse<List<ClickTimeSeriesPoint>>> clicks(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30d") String range,
            @RequestParam(defaultValue = "daily") String granularity
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardClicks(principal, range, granularity)));
    }

    @GetMapping("/top-links")
    public ResponseEntity<ApiResponse<List<TopLinkResponse>>> topLinks(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getTopLinks(principal, limit)));
    }

    @GetMapping("/referrers")
    public ResponseEntity<ApiResponse<List<BreakdownItem>>> referrers(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30d") String range
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardReferrers(principal, range)));
    }

    @GetMapping("/devices")
    public ResponseEntity<ApiResponse<List<BreakdownItem>>> devices(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30d") String range
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardDevices(principal, range)));
    }

    @GetMapping("/browsers")
    public ResponseEntity<ApiResponse<List<BreakdownItem>>> browsers(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30d") String range
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardBrowsers(principal, range)));
    }

    @GetMapping("/countries")
    public ResponseEntity<ApiResponse<List<BreakdownItem>>> countries(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30d") String range
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardCountries(principal, range)));
    }
}
