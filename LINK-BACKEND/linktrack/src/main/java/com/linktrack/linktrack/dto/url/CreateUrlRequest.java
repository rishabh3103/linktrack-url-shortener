package com.linktrack.linktrack.dto.url;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Request payload for creating a shortened URL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUrlRequest {

    @NotBlank(message = "Original URL is required")
    @Size(max = 2048, message = "Original URL must not exceed 2048 characters")
    private String originalUrl;

    @Pattern(
            regexp = "^[a-zA-Z0-9_-]{3,64}$",
            message = "Custom alias must be 3-64 characters using only letters, numbers, hyphens, and underscores"
    )
    private String customAlias;

    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Future(message = "Expiration date must be in the future")
    private Instant expiresAt;

    @Builder.Default
    private Boolean active = true;
}
