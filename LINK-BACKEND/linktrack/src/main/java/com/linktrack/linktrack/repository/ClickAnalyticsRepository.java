package com.linktrack.linktrack.repository;

import com.linktrack.linktrack.dto.analytics.BreakdownItem;
import com.linktrack.linktrack.entity.ClickAnalytics;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

/**
 * Persistence and analytical aggregation queries for {@link ClickAnalytics} events.
 */
public interface ClickAnalyticsRepository extends JpaRepository<ClickAnalytics, Long> {

    Page<ClickAnalytics> findByUrlIdOrderByClickedAtDesc(Long urlId, Pageable pageable);

    long countByUrlId(Long urlId);

    long countByUrlIdAndClickedAtBetween(Long urlId, Instant start, Instant end);

    @Query("""
            SELECT COUNT(DISTINCT c.anonymizedIpHash) FROM ClickAnalytics c
            WHERE c.url.id = :urlId
              AND c.anonymizedIpHash IS NOT NULL
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            """)
    long countDistinctVisitorsByUrlIdAndRange(
            @Param("urlId") Long urlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT COUNT(c) FROM ClickAnalytics c
            WHERE c.url.user.id = :userId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            """)
    long countClicksByUserIdAndRange(
            @Param("userId") Long userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT COUNT(DISTINCT c.anonymizedIpHash) FROM ClickAnalytics c
            WHERE c.url.user.id = :userId
              AND c.anonymizedIpHash IS NOT NULL
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            """)
    long countDistinctVisitorsByUserIdAndRange(
            @Param("userId") Long userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                COALESCE(c.referrer, 'Direct'), COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.id = :urlId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY COALESCE(c.referrer, 'Direct')
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findReferrerBreakdownByUrl(
            @Param("urlId") Long urlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                COALESCE(c.browser, 'Unknown'), COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.id = :urlId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY COALESCE(c.browser, 'Unknown')
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findBrowserBreakdownByUrl(
            @Param("urlId") Long urlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                COALESCE(c.operatingSystem, 'Unknown'), COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.id = :urlId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY COALESCE(c.operatingSystem, 'Unknown')
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findOperatingSystemBreakdownByUrl(
            @Param("urlId") Long urlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                COALESCE(c.deviceType, 'Unknown'), COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.id = :urlId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY COALESCE(c.deviceType, 'Unknown')
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findDeviceBreakdownByUrl(
            @Param("urlId") Long urlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                c.country, COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.id = :urlId
              AND c.country IS NOT NULL
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY c.country
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findCountryBreakdownByUrl(
            @Param("urlId") Long urlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                COALESCE(c.referrer, 'Direct'), COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.user.id = :userId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY COALESCE(c.referrer, 'Direct')
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findReferrerBreakdownByUser(
            @Param("userId") Long userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                COALESCE(c.browser, 'Unknown'), COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.user.id = :userId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY COALESCE(c.browser, 'Unknown')
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findBrowserBreakdownByUser(
            @Param("userId") Long userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                COALESCE(c.deviceType, 'Unknown'), COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.user.id = :userId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY COALESCE(c.deviceType, 'Unknown')
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findDeviceBreakdownByUser(
            @Param("userId") Long userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.linktrack.linktrack.dto.analytics.BreakdownItem(
                c.country, COUNT(c)
            )
            FROM ClickAnalytics c
            WHERE c.url.user.id = :userId
              AND c.country IS NOT NULL
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY c.country
            ORDER BY COUNT(c) DESC
            """)
    List<BreakdownItem> findCountryBreakdownByUser(
            @Param("userId") Long userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT EXTRACT(YEAR FROM c.clickedAt),
                   EXTRACT(MONTH FROM c.clickedAt),
                   EXTRACT(DAY FROM c.clickedAt),
                   COUNT(c)
            FROM ClickAnalytics c
            WHERE c.url.id = :urlId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY EXTRACT(YEAR FROM c.clickedAt),
                     EXTRACT(MONTH FROM c.clickedAt),
                     EXTRACT(DAY FROM c.clickedAt)
            ORDER BY EXTRACT(YEAR FROM c.clickedAt) ASC,
                     EXTRACT(MONTH FROM c.clickedAt) ASC,
                     EXTRACT(DAY FROM c.clickedAt) ASC
            """)
    List<Object[]> findDailyClickCountsByUrl(
            @Param("urlId") Long urlId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT EXTRACT(YEAR FROM c.clickedAt),
                   EXTRACT(MONTH FROM c.clickedAt),
                   EXTRACT(DAY FROM c.clickedAt),
                   COUNT(c)
            FROM ClickAnalytics c
            WHERE c.url.user.id = :userId
              AND c.clickedAt >= :start
              AND c.clickedAt < :end
            GROUP BY EXTRACT(YEAR FROM c.clickedAt),
                     EXTRACT(MONTH FROM c.clickedAt),
                     EXTRACT(DAY FROM c.clickedAt)
            ORDER BY EXTRACT(YEAR FROM c.clickedAt) ASC,
                     EXTRACT(MONTH FROM c.clickedAt) ASC,
                     EXTRACT(DAY FROM c.clickedAt) ASC
            """)
    List<Object[]> findDailyClickCountsByUser(
            @Param("userId") Long userId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );
}
