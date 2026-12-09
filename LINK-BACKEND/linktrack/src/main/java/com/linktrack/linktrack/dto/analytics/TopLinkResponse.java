package com.linktrack.linktrack.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Summary metrics for top-performing shortened links on the user's dashboard.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopLinkResponse {

    private Long id;
    private String shortCode;
    private String shortUrl;
    private String originalUrl;
    private String title;
    private long totalClicks;
    private boolean active;
    private boolean expired;
}
