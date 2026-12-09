package com.linktrack.linktrack.repository;

import com.linktrack.linktrack.entity.ClickAnalytics;
import com.linktrack.linktrack.entity.Role;
import com.linktrack.linktrack.entity.Url;
import com.linktrack.linktrack.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class UrlRepositoryTest {

    @Autowired
    private UrlRepository urlRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ClickAnalyticsRepository clickAnalyticsRepository;

    @Autowired
    private TestEntityManager entityManager;

    private User owner;
    private User otherUser;

    @BeforeEach
    void setUp() {
        owner = userRepository.saveAndFlush(User.builder()
                .name("Owner User")
                .email("owner@example.com")
                .password("$2a$10$abcdefghijklmnopqrstuv")
                .role(Role.USER)
                .build());

        otherUser = userRepository.saveAndFlush(User.builder()
                .name("Other User")
                .email("other@example.com")
                .password("$2a$10$abcdefghijklmnopqrstuv")
                .role(Role.USER)
                .build());
    }

    @Test
    void shouldEnforceGloballyUniqueShortCodeAndAllowMultipleNullAliases() {
        Url first = urlRepository.saveAndFlush(Url.builder()
                .user(owner)
                .originalUrl("https://example.com/one")
                .shortCode("abc123")
                .build());

        Url second = urlRepository.saveAndFlush(Url.builder()
                .user(otherUser)
                .originalUrl("https://example.com/two")
                .shortCode("xyz789")
                .build());

        assertThat(first.getId()).isNotNull();
        assertThat(second.getId()).isNotNull();

        Url duplicateShortCode = Url.builder()
                .user(otherUser)
                .originalUrl("https://example.com/three")
                .shortCode("abc123")
                .build();

        assertThatThrownBy(() -> urlRepository.saveAndFlush(duplicateShortCode))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldPreserveAnalyticsWhenUrlIsSoftDeleted() {
        Url url = urlRepository.saveAndFlush(Url.builder()
                .user(owner)
                .originalUrl("https://example.com/keep-analytics")
                .shortCode("keep01")
                .customAlias("keep01")
                .totalClicks(1L)
                .build());

        clickAnalyticsRepository.saveAndFlush(ClickAnalytics.builder()
                .url(url)
                .browser("Chrome")
                .deviceType("Desktop")
                .anonymizedIpHash("hash-1")
                .build());

        url.softDelete(Instant.now());
        urlRepository.saveAndFlush(url);
        entityManager.clear();

        assertThat(urlRepository.findByShortCodeAndDeletedFalse("keep01")).isEmpty();
        assertThat(urlRepository.findByShortCode("keep01"))
                .isPresent()
                .get()
                .satisfies(found -> {
                    assertThat(found.isDeleted()).isTrue();
                    assertThat(found.isActive()).isFalse();
                    assertThat(found.getDeletedAt()).isNotNull();
                });
        assertThat(clickAnalyticsRepository.countByUrlId(url.getId())).isEqualTo(1L);
    }

    @Test
    void shouldFilterAndSearchUserUrlsWithOwnershipIsolation() {
        Instant now = Instant.now();

        urlRepository.saveAndFlush(Url.builder()
                .user(owner)
                .originalUrl("https://shop.example.com/shoes")
                .shortCode("shop01")
                .customAlias("my-shop")
                .title("Shoe Store")
                .totalClicks(15L)
                .active(true)
                .expiresAt(now.plus(5, ChronoUnit.DAYS))
                .build());

        urlRepository.saveAndFlush(Url.builder()
                .user(owner)
                .originalUrl("https://blog.example.com/post")
                .shortCode("blog01")
                .title("Tech Blog")
                .totalClicks(5L)
                .active(false)
                .build());

        urlRepository.saveAndFlush(Url.builder()
                .user(owner)
                .originalUrl("https://promo.example.com/old")
                .shortCode("old001")
                .title("Expired Promo")
                .totalClicks(40L)
                .active(true)
                .expiresAt(now.minus(1, ChronoUnit.DAYS))
                .build());

        urlRepository.saveAndFlush(Url.builder()
                .user(otherUser)
                .originalUrl("https://other.example.com")
                .shortCode("oth001")
                .totalClicks(99L)
                .build());

        Page<Url> activePage = urlRepository.searchUserUrls(
                owner.getId(), "", "ACTIVE", now, PageRequest.of(0, 10));
        assertThat(activePage.getContent()).extracting(Url::getShortCode).containsExactly("shop01");

        Page<Url> inactivePage = urlRepository.searchUserUrls(
                owner.getId(), null, "INACTIVE", now, PageRequest.of(0, 10));
        assertThat(inactivePage.getContent()).extracting(Url::getShortCode).containsExactly("blog01");

        Page<Url> expiredPage = urlRepository.searchUserUrls(
                owner.getId(), null, "EXPIRED", now, PageRequest.of(0, 10));
        assertThat(expiredPage.getContent()).extracting(Url::getShortCode).containsExactly("old001");

        Page<Url> searchAlias = urlRepository.searchUserUrls(
                owner.getId(), "my-shop", "ALL", now, PageRequest.of(0, 10));
        assertThat(searchAlias.getContent()).extracting(Url::getShortCode).containsExactly("shop01");

        assertThat(urlRepository.countByUserIdAndDeletedFalse(owner.getId())).isEqualTo(3L);
        assertThat(urlRepository.countActiveUrlsByUserId(owner.getId(), now)).isEqualTo(1L);
        assertThat(urlRepository.sumTotalClicksByUserId(owner.getId())).isEqualTo(60L);

        List<Url> topUrls = urlRepository.findTopUrlsByUserId(owner.getId(), PageRequest.of(0, 2));
        assertThat(topUrls).extracting(Url::getShortCode).containsExactly("old001", "shop01");
    }

    @Test
    void shouldIncrementClicksAndDeactivateExpiredUrlsAtomically() {
        Instant now = Instant.now();
        Url expiredUrl = urlRepository.saveAndFlush(Url.builder()
                .user(owner)
                .originalUrl("https://example.com/expired")
                .shortCode("exp123")
                .active(true)
                .expiresAt(now.minus(10, ChronoUnit.MINUTES))
                .build());

        urlRepository.incrementTotalClicks(expiredUrl.getId());
        int deactivated = urlRepository.deactivateExpiredUrls(now);
        entityManager.clear();

        Url reloaded = urlRepository.findById(expiredUrl.getId()).orElseThrow();
        assertThat(deactivated).isEqualTo(1);
        assertThat(reloaded.getTotalClicks()).isEqualTo(1L);
        assertThat(reloaded.isActive()).isFalse();
    }
}
