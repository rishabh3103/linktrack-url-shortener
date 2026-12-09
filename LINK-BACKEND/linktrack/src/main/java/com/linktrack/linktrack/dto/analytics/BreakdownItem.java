package com.linktrack.linktrack.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a grouped count for analytics dimensions such as browser, device, or referrer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BreakdownItem {

    private String label;
    private long count;
}
