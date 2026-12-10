package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.dto.common.PageResponse;
import com.linktrack.linktrack.dto.url.CreateUrlRequest;
import com.linktrack.linktrack.dto.url.UpdateUrlRequest;
import com.linktrack.linktrack.dto.url.UrlResponse;
import com.linktrack.linktrack.entity.Url;
import com.linktrack.linktrack.entity.User;
import com.linktrack.linktrack.exception.DuplicateResourceException;
import com.linktrack.linktrack.exception.LinkUnavailableException;
import com.linktrack.linktrack.exception.ResourceNotFoundException;
import com.linktrack.linktrack.repository.UrlRepository;
import com.linktrack.linktrack.repository.UserRepository;
import com.linktrack.linktrack.security.ClientRequestUtils;
import com.linktrack.linktrack.security.RateLimiterService;
import com.linktrack.linktrack.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Manages shortened URL lifecycle, ownership enforcement, caching, and public redirect resolution.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UrlService {

    private static final int MAX_GENERATION_ATTEMPTS = 8;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "totalClicks", "expiresAt");
    private static final Set<String> ALLOWED_STATUS_FILTERS = Set.of("ALL", "ACTIVE", "INACTIVE", "EXPIRED");

    private final UrlRepository urlRepository;
    private final UserRepository userRepository;
    private final ShortCodeGenerator shortCodeGenerator;
    private final UrlValidator urlValidator;
    private final SafeBrowsingService safeBrowsingService;
    private final ShortUrlCacheService shortUrlCacheService;
    private final AnalyticsService analyticsService;
    private final RateLimiterService rateLimiterService;
    private final AppProperties appProperties;

    @Transactional
    public UrlResponse createUrl(UserPrincipal principal, CreateUrlRequest request) {
        rateLimiterService.checkRateLimit(
                "url:create",
                "user:" + principal.getId(),
                appProperties.getRateLimit().getUrlCreateMaxRequests(),
                appProperties.getRateLimit().getUrlCreateWindowSeconds()
        );

        String normalizedDestination = urlValidator.validateAndNormalizeDestination(request.getOriginalUrl());
        safeBrowsingService.verifySafeUrl(normalizedDestination);
        String customAlias = urlValidator.validateCustomAlias(request.getCustomAlias());

        User owner = userRepository.getReferenceById(principal.getId());
        String shortCode;
        if (customAlias != null) {
            if (urlRepository.existsByShortCodeOrCustomAlias(customAlias, customAlias)) {
                throw new DuplicateResourceException("Custom alias '" + customAlias + "' is already in use");
            }
            shortCode = customAlias;
        } else {
            shortCode = generateUniqueShortCode();
        }

        boolean active = request.getActive() == null || request.getActive();
        Url url = Url.builder()
                .user(owner)
                .originalUrl(normalizedDestination)
                .shortCode(shortCode)
                .customAlias(customAlias)
                .title(trimToNull(request.getTitle()))
                .description(trimToNull(request.getDescription()))
                .active(active)
                .expiresAt(request.getExpiresAt())
                .build();

        try {
            Url saved = urlRepository.saveAndFlush(url);
            runAfterCommit(() -> cacheIfRedirectable(saved));
            log.info("Created short URL id={} code={} for user={}", saved.getId(), saved.getShortCode(), principal.getId());
            return toResponse(saved, Instant.now());
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("Short code or custom alias is already in use");
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<UrlResponse> getUserUrls(
            UserPrincipal principal,
            String search,
            String status,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        String safeSortField = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortField));
        String normalizedStatus = normalizeStatusFilter(status);
        String trimmedSearch = search != null ? search.trim() : null;
        Instant now = Instant.now();

        Page<Url> resultPage = urlRepository.searchUserUrls(
                principal.getId(),
                trimmedSearch,
                normalizedStatus,
                now,
                pageable
        );
        return PageResponse.from(resultPage.map(url -> toResponse(url, now)));
    }

    @Transactional(readOnly = true)
    public UrlResponse getUrlById(UserPrincipal principal, Long id) {
        Url url = findOwnedUrl(principal.getId(), id);
        return toResponse(url, Instant.now());
    }

    @Transactional
    public UrlResponse updateUrl(UserPrincipal principal, Long id, UpdateUrlRequest request) {
        Url url = findOwnedUrl(principal.getId(), id);

        if (request.getOriginalUrl() != null && !request.getOriginalUrl().isBlank()) {
            String validated = urlValidator.validateAndNormalizeDestination(request.getOriginalUrl());
            safeBrowsingService.verifySafeUrl(validated);
            url.setOriginalUrl(validated);
        }
        if (request.getTitle() != null) {
            url.setTitle(trimToNull(request.getTitle()));
        }
        if (request.getDescription() != null) {
            url.setDescription(trimToNull(request.getDescription()));
        }
        if (Boolean.TRUE.equals(request.getClearExpiration())) {
            url.setExpiresAt(null);
        } else if (request.getExpiresAt() != null) {
            url.setExpiresAt(request.getExpiresAt());
        }
        if (request.getActive() != null) {
            url.setActive(request.getActive());
        }

        Url updated = urlRepository.saveAndFlush(url);
        runAfterCommit(() -> {
            shortUrlCacheService.evict(updated.getShortCode());
            cacheIfRedirectable(updated);
        });
        return toResponse(updated, Instant.now());
    }

    @Transactional
    public UrlResponse updateUrlStatus(UserPrincipal principal, Long id, boolean active) {
        Url url = findOwnedUrl(principal.getId(), id);
        url.setActive(active);
        Url updated = urlRepository.saveAndFlush(url);
        runAfterCommit(() -> {
            shortUrlCacheService.evict(updated.getShortCode());
            cacheIfRedirectable(updated);
        });
        return toResponse(updated, Instant.now());
    }

    @Transactional
    public void deleteUrl(UserPrincipal principal, Long id) {
        Url url = findOwnedUrl(principal.getId(), id);
        url.softDelete(Instant.now());
        urlRepository.saveAndFlush(url);
        String code = url.getShortCode();
        runAfterCommit(() -> shortUrlCacheService.evict(code));
        log.info("Soft-deleted URL id={} code={} by user={}", url.getId(), code, principal.getId());
    }

    @Transactional
    public void takedownUrl(Long id) {
        Url url = urlRepository.findById(id)
                .filter(existing -> !existing.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("URL not found"));
        url.softDelete(Instant.now());
        urlRepository.saveAndFlush(url);
        String code = url.getShortCode();
        runAfterCommit(() -> shortUrlCacheService.evict(code));
        log.warn("Admin takedown applied to URL id={} code={}", url.getId(), code);
    }

    /**
     * Resolves a public short code, validates link availability and destination safety,
     * records click analytics, and returns the redirect target URL.
     */
    @Transactional
    public String resolveAndTrackRedirect(String shortCode, HttpServletRequest request) {
        if (shortCode == null || !shortCode.matches("^[a-zA-Z0-9_-]{3,64}$")) {
            throw new ResourceNotFoundException("Short link not found");
        }

        String clientIp = ClientRequestUtils.extractClientIp(request);
        rateLimiterService.checkRateLimit(
                "url:redirect",
                clientIp,
                appProperties.getRateLimit().getRedirectMaxRequests(),
                appProperties.getRateLimit().getRedirectWindowSeconds()
        );

        Instant now = Instant.now();
        Optional<ShortUrlCacheService.CachedShortUrl> cachedOpt = shortUrlCacheService.get(shortCode);

        Long urlId;
        String destination;
        if (cachedOpt.isPresent()) {
            ShortUrlCacheService.CachedShortUrl cached = cachedOpt.get();
            if (!cached.active()) {
                shortUrlCacheService.evict(shortCode);
                throw new LinkUnavailableException("This short link is currently disabled");
            }
            if (cached.isExpiredAt(now)) {
                shortUrlCacheService.evict(shortCode);
                throw new LinkUnavailableException("This short link has expired");
            }
            if (!urlValidator.isSafeRedirectTarget(cached.originalUrl())) {
                shortUrlCacheService.evict(shortCode);
                throw new LinkUnavailableException("This short link destination is invalid");
            }
            urlId = cached.id();
            destination = cached.originalUrl();
        } else {
            Url url = urlRepository.findByShortCode(shortCode)
                    .orElseThrow(() -> new ResourceNotFoundException("Short link not found"));

            if (url.isDeleted()) {
                throw new LinkUnavailableException("This short link has been deleted");
            }
            if (!url.isActive()) {
                throw new LinkUnavailableException("This short link is currently disabled");
            }
            if (url.isExpiredAt(now)) {
                throw new LinkUnavailableException("This short link has expired");
            }
            if (!urlValidator.isSafeRedirectTarget(url.getOriginalUrl())) {
                throw new LinkUnavailableException("This short link destination is invalid");
            }

            cacheIfRedirectable(url);
            urlId = url.getId();
            destination = url.getOriginalUrl();
        }

        analyticsService.recordClick(
                urlId,
                clientIp,
                request.getHeader(HttpHeaders.USER_AGENT),
                request.getHeader(HttpHeaders.REFERER),
                resolveCountryHeader(request)
        );
        return destination;
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private Url findOwnedUrl(Long userId, Long urlId) {
        return urlRepository.findByIdAndUserIdAndDeletedFalse(urlId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("URL not found"));
    }

    private String generateUniqueShortCode() {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String candidate = shortCodeGenerator.generateCode();
            if (!urlRepository.existsByShortCodeOrCustomAlias(candidate, candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique short code after retries");
    }

    private void cacheIfRedirectable(Url url) {
        if (!url.isDeleted() && url.isActive() && !url.isExpiredAt(Instant.now())) {
            shortUrlCacheService.put(new ShortUrlCacheService.CachedShortUrl(
                    url.getId(),
                    url.getShortCode(),
                    url.getOriginalUrl(),
                    url.isActive(),
                    url.getExpiresAt()
            ));
        }
    }

    private String resolveCountryHeader(HttpServletRequest request) {
        String cfCountry = request.getHeader("CF-IPCountry");
        if (cfCountry != null && !cfCountry.isBlank()) {
            return cfCountry;
        }
        String cloudFrontCountry = request.getHeader("CloudFront-Viewer-Country");
        if (cloudFrontCountry != null && !cloudFrontCountry.isBlank()) {
            return cloudFrontCountry;
        }
        return request.getHeader("X-Country-Code");
    }

    private String normalizeStatusFilter(String status) {
        if (status == null || status.isBlank()) {
            return "ALL";
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        return ALLOWED_STATUS_FILTERS.contains(upper) ? upper : "ALL";
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private UrlResponse toResponse(Url url, Instant now) {
        return UrlResponse.builder()
                .id(url.getId())
                .originalUrl(url.getOriginalUrl())
                .shortCode(url.getShortCode())
                .shortUrl(buildShortUrl(url.getShortCode()))
                .customAlias(url.getCustomAlias())
                .title(url.getTitle())
                .description(url.getDescription())
                .totalClicks(url.getTotalClicks())
                .active(url.isActive())
                .expired(url.isExpiredAt(now))
                .expiresAt(url.getExpiresAt())
                .createdAt(url.getCreatedAt())
                .updatedAt(url.getUpdatedAt())
                .build();
    }

    private String buildShortUrl(String shortCode) {
        String base = appProperties.getBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + shortCode;
    }
}
