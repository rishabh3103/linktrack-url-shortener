package com.linktrack.linktrack.repository;

import com.linktrack.linktrack.dto.analytics.BreakdownItem;
import com.linktrack.linktrack.entity.ClickAnalytics;
import com.linktrack.linktrack.entity.Role;
import com.linktrack.linktrack.entity.Url;
import com.linktrack.linktrack.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ClickAnalyticsRepositoryTest {

    @Autowired
    private ClickAnalyticsRepository clickAnalyticsRepository;

    @Autowired
    private UrlRepository urlRepository;

    @Autowired
    private UserRepository userRepository;

    private User user;
    private Url url;
    private Instant now;

    @BeforeEach
    void setUp() {
        now = Instant.parse("2026-12-09T12:00:00Z");

        user = userRepository.saveAndFlush(User.builder()
                .name("Analytics User")
                .email("analytics@example.com")
                .password("$2a$10$abcdefghijklmnopqrstuv")
                .role(Role.USER)
                .build());

        url = urlRepository.saveAndFlush(Url.builder()
                .user(user)
                .originalUrl("https://example.com/landing")
                .shortCode("anl123")
                .build());

        clickAnalyticsRepository.saveAndFlush(ClickAnalytics.builder()
                .url(url)
                .clickedAt(now.minus(1, ChronoUnit.DAYS))
                .referrer("github.com")
                .browser("Chrome")
                .operatingSystem("macOS")
                .deviceType("Desktop")
                .country("India")
                .anonymizedIpHash("visitor-a")
                .build());

        clickAnalyticsRepository.saveAndFlush(ClickAnalytics.builder()
                .url(url)
                .clickedAt(now.minus(2, ChronoUnit.HOURS))
                .referrer("github.com")
                .browser("Chrome")
                .operatingSystem("Windows")
                .deviceType("Desktop")
                .country("United States")
                .anonymizedIpHash("visitor-a")
                .build());

        clickAnalyticsRepository.saveAndFlush(ClickAnalytics.builder()
                .url(url)
                .clickedAt(now.minus(1, ChronoUnit.HOURS))
                .referrer(null)
                .browser("Safari")
                .operatingSystem("iOS")
                .deviceType("Mobile")
                .country(null)
                .anonymizedIpHash("visitor-b")
                .build());
    }

    @Test
    void shouldAggregateClicksUniqueVisitorsAndBreakdowns() {
        Instant start = now.minus(7, ChronoUnit.DAYS);
        Instant end = now.plus(1, ChronoUnit.MINUTES);

        assertThat(clickAnalyticsRepository.countByUrlId(url.getId())).isEqualTo(3L);
        assertThat(clickAnalyticsRepository.countDistinctVisitorsByUrlIdAndRange(url.getId(), start, end))
                .isEqualTo(2L);
        assertThat(clickAnalyticsRepository.countClicksByUserIdAndRange(user.getId(), start, end))
                .isEqualTo(3L);
        assertThat(clickAnalyticsRepository.countDistinctVisitorsByUserIdAndRange(user.getId(), start, end))
                .isEqualTo(2L);

        assertThat(clickAnalyticsRepository.findByUrlIdOrderByClickedAtDesc(url.getId(), PageRequest.of(0, 2))
                .getContent()).hasSize(2);

        List<BreakdownItem> referrers = clickAnalyticsRepository.findReferrerBreakdownByUrl(url.getId(), start, end);
        assertThat(referrers).containsExactly(
                new BreakdownItem("github.com", 2L),
                new BreakdownItem("Direct", 1L)
        );

        List<BreakdownItem> browsers = clickAnalyticsRepository.findBrowserBreakdownByUrl(url.getId(), start, end);
        assertThat(browsers).containsExactly(
                new BreakdownItem("Chrome", 2L),
                new BreakdownItem("Safari", 1L)
        );

        List<BreakdownItem> devices = clickAnalyticsRepository.findDeviceBreakdownByUser(user.getId(), start, end);
        assertThat(devices).containsExactly(
                new BreakdownItem("Desktop", 2L),
                new BreakdownItem("Mobile", 1L)
        );

        List<BreakdownItem> countries = clickAnalyticsRepository.findCountryBreakdownByUrl(url.getId(), start, end);
        assertThat(countries).hasSize(2);
    }

    @Test
    void shouldGroupDailyClickCounts() {
        Instant start = now.minus(7, ChronoUnit.DAYS);
        Instant end = now.plus(1, ChronoUnit.MINUTES);

        List<Object[]> urlDaily = clickAnalyticsRepository.findDailyClickCountsByUrl(url.getId(), start, end);
        List<Object[]> userDaily = clickAnalyticsRepository.findDailyClickCountsByUser(user.getId(), start, end);

        assertThat(urlDaily).hasSize(2);
        assertThat(((Number) urlDaily.get(0)[3]).longValue()).isEqualTo(1L);
        assertThat(((Number) urlDaily.get(1)[3]).longValue()).isEqualTo(2L);
        assertThat(userDaily).hasSize(2);
    }
}
