package com.linktrack.linktrack.dto.url;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Request payload for updating editable metadata of an existing shortened URL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUrlRequest {

    @Size(min = 1, max = 2048, message = "Original URL must be between 1 and 2048 characters")
    private String originalUrl;

    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Future(message = "Expiration date must be in the future")
    private Instant expiresAt;

    private Boolean clearExpiration;

    private Boolean active;
}
