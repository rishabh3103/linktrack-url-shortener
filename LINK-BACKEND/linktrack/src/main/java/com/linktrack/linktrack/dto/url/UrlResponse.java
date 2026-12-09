package com.linktrack.linktrack.dto.url;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Public API representation of a shortened URL without internal owner credentials.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UrlResponse {

    private Long id;
    private String originalUrl;
    private String shortCode;
    private String shortUrl;
    private String customAlias;
    private String title;
    private String description;
    private long totalClicks;
    private boolean active;
    private boolean expired;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant updatedAt;
}
