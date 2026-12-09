package com.linktrack.linktrack.dto.url;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for activating or deactivating a shortened URL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UrlStatusUpdateRequest {

    @NotNull(message = "Active status is required")
    private Boolean active;
}
