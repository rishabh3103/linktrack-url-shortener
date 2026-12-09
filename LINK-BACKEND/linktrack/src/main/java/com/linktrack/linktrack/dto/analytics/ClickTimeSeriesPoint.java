package com.linktrack.linktrack.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents aggregated click count for a calendar date or time bucket.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClickTimeSeriesPoint {

    private String period;
    private long clicks;
}
