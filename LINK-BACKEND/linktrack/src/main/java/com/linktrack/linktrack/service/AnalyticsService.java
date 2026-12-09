package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.dto.analytics.BreakdownItem;
import com.linktrack.linktrack.dto.analytics.ClickTimeSeriesPoint;
import com.linktrack.linktrack.dto.analytics.DashboardSummaryResponse;
import com.linktrack.linktrack.dto.analytics.TopLinkResponse;
import com.linktrack.linktrack.dto.analytics.UrlAnalyticsResponse;
import com.linktrack.linktrack.entity.ClickAnalytics;
import com.linktrack.linktrack.entity.Url;
import com.linktrack.linktrack.exception.ResourceNotFoundException;
import com.linktrack.linktrack.repository.ClickAnalyticsRepository;
import com.linktrack.linktrack.repository.UrlRepository;
import com.linktrack.linktrack.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Records click events with privacy-preserving metadata and builds aggregated analytics views.
 */
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final ClickAnalyticsRepository clickAnalyticsRepository;
    private final UrlRepository urlRepository;
    private final UserAgentParser userAgentParser;
    private final ClickMetadataExtractor metadataExtractor;
    private final AppProperties appProperties;

    @Transactional
    public void recordClick(
            Long urlId,
            String clientIp,
            String userAgent,
            String refererHeader,
            String countryHeader
    ) {
        UserAgentParser.ClientInfo clientInfo = userAgentParser.parse(userAgent);
        ClickAnalytics click = ClickAnalytics.builder()
                .url(urlRepository.getReferenceById(urlId))
                .clickedAt(Instant.now())
                .referrer(metadataExtractor.extractReferrerHost(refererHeader))
                .browser(clientInfo.browser())
                .operatingSystem(clientInfo.operatingSystem())
                .deviceType(clientInfo.deviceType())
                .country(metadataExtractor.extractTrustedCountry(countryHeader))
                .anonymizedIpHash(metadataExtractor.anonymizeIp(clientIp))
                .build();

        clickAnalyticsRepository.save(click);
        urlRepository.incrementTotalClicks(urlId);
    }

    @Transactional(readOnly = true)
    public UrlAnalyticsResponse getUrlAnalytics(UserPrincipal principal, Long urlId, String range) {
        Url url = urlRepository.findByIdAndUserIdAndDeletedFalse(urlId, principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("URL not found"));

        Instant now = Instant.now();
        Instant start = resolveRangeStart(range, now, url.getCreatedAt());
        Instant end = now.plusSeconds(1);
        Instant todayStart = startOfUtcDay(now);

        long rangeClicks = clickAnalyticsRepository.countByUrlIdAndClickedAtBetween(urlId, start, end);
        long uniqueVisitors = clickAnalyticsRepository.countDistinctVisitorsByUrlIdAndRange(urlId, start, end);
        long clicksToday = clickAnalyticsRepository.countByUrlIdAndClickedAtBetween(urlId, todayStart, end);

        List<Object[]> dailyRows = clickAnalyticsRepository.findDailyClickCountsByUrl(urlId, start, end);
        List<ClickTimeSeriesPoint> timeSeries = buildTimeSeries(dailyRows, start, now, range, "daily");

        return UrlAnalyticsResponse.builder()
                .urlId(url.getId())
                .shortCode(url.getShortCode())
                .shortUrl(buildShortUrl(url.getShortCode()))
                .originalUrl(url.getOriginalUrl())
                .totalClicks(url.getTotalClicks())
                .rangeClicks(rangeClicks)
                .uniqueVisitors(uniqueVisitors)
                .clicksToday(clicksToday)
                .clicksOverTime(timeSeries)
                .referrers(clickAnalyticsRepository.findReferrerBreakdownByUrl(urlId, start, end))
                .browsers(clickAnalyticsRepository.findBrowserBreakdownByUrl(urlId, start, end))
                .operatingSystems(clickAnalyticsRepository.findOperatingSystemBreakdownByUrl(urlId, start, end))
                .devices(clickAnalyticsRepository.findDeviceBreakdownByUrl(urlId, start, end))
                .countries(clickAnalyticsRepository.findCountryBreakdownByUrl(urlId, start, end))
                .build();
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(UserPrincipal principal) {
        Long userId = principal.getId();
        Instant now = Instant.now();
        Instant todayStart = startOfUtcDay(now);
        Instant end = now.plusSeconds(1);

        long totalLinks = urlRepository.countByUserIdAndDeletedFalse(userId);
        long activeLinks = urlRepository.countActiveUrlsByUserId(userId, now);
        long totalClicks = urlRepository.sumTotalClicksByUserId(userId);
        long clicksToday = clickAnalyticsRepository.countClicksByUserIdAndRange(userId, todayStart, end);
        long uniqueVisitors = clickAnalyticsRepository.countDistinctVisitorsByUserIdAndRange(userId, Instant.EPOCH, end);

        return DashboardSummaryResponse.builder()
                .totalLinks(totalLinks)
                .activeLinks(activeLinks)
                .totalClicks(totalClicks)
                .clicksToday(clicksToday)
                .uniqueVisitors(uniqueVisitors)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ClickTimeSeriesPoint> getDashboardClicks(
            UserPrincipal principal,
            String range,
            String granularity
    ) {
        Instant now = Instant.now();
        Instant start = resolveRangeStart(range, now, now.minus(30, ChronoUnit.DAYS));
        Instant end = now.plusSeconds(1);
        List<Object[]> dailyRows = clickAnalyticsRepository.findDailyClickCountsByUser(principal.getId(), start, end);
        return buildTimeSeries(dailyRows, start, now, range, granularity);
    }

    @Transactional(readOnly = true)
    public List<TopLinkResponse> getTopLinks(UserPrincipal principal, int limit) {
        int boundedLimit = Math.max(1, Math.min(limit, 25));
        Instant now = Instant.now();
        return urlRepository.findTopUrlsByUserId(principal.getId(), PageRequest.of(0, boundedLimit))
                .stream()
                .map(url -> TopLinkResponse.builder()
                        .id(url.getId())
                        .shortCode(url.getShortCode())
                        .shortUrl(buildShortUrl(url.getShortCode()))
                        .originalUrl(url.getOriginalUrl())
                        .title(url.getTitle())
                        .totalClicks(url.getTotalClicks())
                        .active(url.isActive())
                        .expired(url.isExpiredAt(now))
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BreakdownItem> getDashboardReferrers(UserPrincipal principal, String range) {
        Instant now = Instant.now();
        Instant start = resolveRangeStart(range, now, Instant.EPOCH);
        return clickAnalyticsRepository.findReferrerBreakdownByUser(principal.getId(), start, now.plusSeconds(1));
    }

    @Transactional(readOnly = true)
    public List<BreakdownItem> getDashboardDevices(UserPrincipal principal, String range) {
        Instant now = Instant.now();
        Instant start = resolveRangeStart(range, now, Instant.EPOCH);
        return clickAnalyticsRepository.findDeviceBreakdownByUser(principal.getId(), start, now.plusSeconds(1));
    }

    @Transactional(readOnly = true)
    public List<BreakdownItem> getDashboardBrowsers(UserPrincipal principal, String range) {
        Instant now = Instant.now();
        Instant start = resolveRangeStart(range, now, Instant.EPOCH);
        return clickAnalyticsRepository.findBrowserBreakdownByUser(principal.getId(), start, now.plusSeconds(1));
    }

    @Transactional(readOnly = true)
    public List<BreakdownItem> getDashboardCountries(UserPrincipal principal, String range) {
        Instant now = Instant.now();
        Instant start = resolveRangeStart(range, now, Instant.EPOCH);
        return clickAnalyticsRepository.findCountryBreakdownByUser(principal.getId(), start, now.plusSeconds(1));
    }

    private Instant resolveRangeStart(String range, Instant now, Instant fallbackForAll) {
        String normalized = range == null ? "30d" : range.trim().toLowerCase(Locale.ROOT);
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        return switch (normalized) {
            case "7d" -> today.minusDays(6).atStartOfDay(ZoneOffset.UTC).toInstant();
            case "30d" -> today.minusDays(29).atStartOfDay(ZoneOffset.UTC).toInstant();
            case "90d" -> today.minusDays(89).atStartOfDay(ZoneOffset.UTC).toInstant();
            case "all" -> fallbackForAll != null ? startOfUtcDay(fallbackForAll) : Instant.EPOCH;
            default -> today.minusDays(29).atStartOfDay(ZoneOffset.UTC).toInstant();
        };
    }

    private Instant startOfUtcDay(Instant instant) {
        return instant.atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private List<ClickTimeSeriesPoint> buildTimeSeries(
            List<Object[]> dailyRows,
            Instant start,
            Instant now,
            String range,
            String granularity
    ) {
        boolean monthly = "monthly".equalsIgnoreCase(granularity)
                || ("all".equalsIgnoreCase(range) && ChronoUnit.DAYS.between(start, now) > 120);

        if (monthly) {
            Map<YearMonth, Long> byMonth = new LinkedHashMap<>();
            YearMonth startMonth = YearMonth.from(start.atZone(ZoneOffset.UTC));
            YearMonth endMonth = YearMonth.from(now.atZone(ZoneOffset.UTC));
            if (ChronoUnit.MONTHS.between(startMonth, endMonth) <= 36) {
                for (YearMonth cursor = startMonth; !cursor.isAfter(endMonth); cursor = cursor.plusMonths(1)) {
                    byMonth.put(cursor, 0L);
                }
            }
            for (Object[] row : dailyRows) {
                int year = ((Number) row[0]).intValue();
                int month = ((Number) row[1]).intValue();
                long count = ((Number) row[3]).longValue();
                YearMonth ym = YearMonth.of(year, month);
                byMonth.merge(ym, count, Long::sum);
            }
            return byMonth.entrySet().stream()
                    .map(entry -> new ClickTimeSeriesPoint(entry.getKey().toString(), entry.getValue()))
                    .toList();
        }

        Map<LocalDate, Long> byDate = new LinkedHashMap<>();
        LocalDate startDate = start.atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate endDate = now.atZone(ZoneOffset.UTC).toLocalDate();
        if (ChronoUnit.DAYS.between(startDate, endDate) <= 120) {
            for (LocalDate cursor = startDate; !cursor.isAfter(endDate); cursor = cursor.plusDays(1)) {
                byDate.put(cursor, 0L);
            }
        }
        for (Object[] row : dailyRows) {
            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            int day = ((Number) row[2]).intValue();
            long count = ((Number) row[3]).longValue();
            byDate.merge(LocalDate.of(year, month, day), count, Long::sum);
        }

        List<ClickTimeSeriesPoint> points = new ArrayList<>(byDate.size());
        for (Map.Entry<LocalDate, Long> entry : byDate.entrySet()) {
            points.add(new ClickTimeSeriesPoint(entry.getKey().toString(), entry.getValue()));
        }
        return points;
    }

    private String buildShortUrl(String shortCode) {
        String base = appProperties.getBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + shortCode;
    }
}
