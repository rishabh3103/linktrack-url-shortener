package com.linktrack.linktrack.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Aggregated analytics payload for an individual shortened URL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UrlAnalyticsResponse {

    private Long urlId;
    private String shortCode;
    private String shortUrl;
    private String originalUrl;
    private long totalClicks;
    private long rangeClicks;
    private long uniqueVisitors;
    private long clicksToday;
    private List<ClickTimeSeriesPoint> clicksOverTime;
    private List<BreakdownItem> referrers;
    private List<BreakdownItem> browsers;
    private List<BreakdownItem> operatingSystems;
    private List<BreakdownItem> devices;
    private List<BreakdownItem> countries;
}
