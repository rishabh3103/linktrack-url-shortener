package com.linktrack.linktrack.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * High-level KPI metrics displayed on the authenticated user's dashboard.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {

    private long totalLinks;
    private long activeLinks;
    private long totalClicks;
    private long clicksToday;
    private long uniqueVisitors;
}
