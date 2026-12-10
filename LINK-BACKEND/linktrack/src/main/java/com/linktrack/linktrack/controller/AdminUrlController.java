package com.linktrack.linktrack.controller;

import com.linktrack.linktrack.dto.common.ApiResponse;
import com.linktrack.linktrack.service.UrlService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrative moderation endpoints for taking down abusive or phishing short links.
 */
@RestController
@RequestMapping("/api/admin/urls")
@RequiredArgsConstructor
public class AdminUrlController {

    private final UrlService urlService;

    @PatchMapping("/{id}/takedown")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> takedownUrl(@PathVariable Long id) {
        urlService.takedownUrl(id);
        return ResponseEntity.ok(ApiResponse.message("Short URL taken down successfully"));
    }
}
