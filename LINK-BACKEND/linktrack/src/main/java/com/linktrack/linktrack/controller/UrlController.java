package com.linktrack.linktrack.controller;

import com.linktrack.linktrack.dto.analytics.UrlAnalyticsResponse;
import com.linktrack.linktrack.dto.common.ApiResponse;
import com.linktrack.linktrack.dto.common.PageResponse;
import com.linktrack.linktrack.dto.url.CreateUrlRequest;
import com.linktrack.linktrack.dto.url.UpdateUrlRequest;
import com.linktrack.linktrack.dto.url.UrlResponse;
import com.linktrack.linktrack.dto.url.UrlStatusUpdateRequest;
import com.linktrack.linktrack.security.UserPrincipal;
import com.linktrack.linktrack.service.AnalyticsService;
import com.linktrack.linktrack.service.QrCodeService;
import com.linktrack.linktrack.service.UrlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated REST endpoints for managing shortened URLs, link analytics, and QR codes.
 */
@RestController
@RequestMapping("/api/urls")
@RequiredArgsConstructor
public class UrlController {

    private final UrlService urlService;
    private final AnalyticsService analyticsService;
    private final QrCodeService qrCodeService;

    @PostMapping
    public ResponseEntity<ApiResponse<UrlResponse>> createUrl(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateUrlRequest request
    ) {
        UrlResponse response = urlService.createUrl(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Short URL created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<UrlResponse>>> listUrls(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                urlService.getUserUrls(principal, search, status, sortBy, sortDir, page, size)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UrlResponse>> getUrl(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(urlService.getUrlById(principal, id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UrlResponse>> updateUrl(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUrlRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Short URL updated successfully",
                urlService.updateUrl(principal, id, request)
        ));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UrlResponse>> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UrlStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Short URL status updated",
                urlService.updateUrlStatus(principal, id, request.getActive())
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUrl(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        urlService.deleteUrl(principal, id);
        return ResponseEntity.ok(ApiResponse.message("Short URL deleted successfully"));
    }

    @GetMapping("/{id}/analytics")
    public ResponseEntity<ApiResponse<UrlAnalyticsResponse>> getUrlAnalytics(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "30d") String range
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getUrlAnalytics(principal, id, range)));
    }

    @GetMapping("/{id}/qr")
    public ResponseEntity<byte[]> getUrlQrCode(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "300") int size,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        UrlResponse url = urlService.getUrlById(principal, id);
        byte[] pngBytes = qrCodeService.generatePng(url.getShortUrl(), size);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        ContentDisposition disposition = download
                ? ContentDisposition.attachment().filename("linktrack-" + url.getShortCode() + ".png").build()
                : ContentDisposition.inline().filename("linktrack-" + url.getShortCode() + ".png").build();
        headers.setContentDisposition(disposition);
        return new ResponseEntity<>(pngBytes, headers, HttpStatus.OK);
    }
}
