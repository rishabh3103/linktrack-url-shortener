package com.linktrack.linktrack.repository;

import com.linktrack.linktrack.entity.Url;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Persistence and query operations for {@link Url} records.
 */
public interface UrlRepository extends JpaRepository<Url, Long> {

    Optional<Url> findByShortCode(String shortCode);

    Optional<Url> findByShortCodeAndDeletedFalse(String shortCode);

    boolean existsByShortCode(String shortCode);

    boolean existsByCustomAlias(String customAlias);

    boolean existsByShortCodeOrCustomAlias(String shortCode, String customAlias);

    Optional<Url> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);

    Page<Url> findByUserIdAndDeletedFalse(Long userId, Pageable pageable);

    @Query("""
            SELECT u FROM Url u
            WHERE u.user.id = :userId
              AND u.deleted = false
              AND (:search IS NULL OR :search = '' OR
                   LOWER(u.originalUrl) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(u.shortCode) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(COALESCE(u.customAlias, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(COALESCE(u.title, '')) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:status IS NULL OR :status = 'ALL' OR
                   (:status = 'ACTIVE' AND u.active = true AND (u.expiresAt IS NULL OR u.expiresAt > :now)) OR
                   (:status = 'INACTIVE' AND u.active = false AND (u.expiresAt IS NULL OR u.expiresAt > :now)) OR
                   (:status = 'EXPIRED' AND u.expiresAt IS NOT NULL AND u.expiresAt <= :now))
            """)
    Page<Url> searchUserUrls(
            @Param("userId") Long userId,
            @Param("search") String search,
            @Param("status") String status,
            @Param("now") Instant now,
            Pageable pageable
    );

    long countByUserIdAndDeletedFalse(Long userId);

    @Query("""
            SELECT COUNT(u) FROM Url u
            WHERE u.user.id = :userId
              AND u.deleted = false
              AND u.active = true
              AND (u.expiresAt IS NULL OR u.expiresAt > :now)
            """)
    long countActiveUrlsByUserId(@Param("userId") Long userId, @Param("now") Instant now);

    @Query("""
            SELECT COALESCE(SUM(u.totalClicks), 0) FROM Url u
            WHERE u.user.id = :userId
              AND u.deleted = false
            """)
    long sumTotalClicksByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT u FROM Url u
            WHERE u.user.id = :userId
              AND u.deleted = false
            ORDER BY u.totalClicks DESC, u.createdAt DESC
            """)
    List<Url> findTopUrlsByUserId(@Param("userId") Long userId, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Url u SET u.totalClicks = u.totalClicks + 1 WHERE u.id = :urlId AND u.deleted = false")
    int incrementTotalClicks(@Param("urlId") Long urlId);

    @Query("""
            SELECT u.shortCode FROM Url u
            WHERE u.deleted = false
              AND u.active = true
              AND u.expiresAt IS NOT NULL
              AND u.expiresAt <= :now
            """)
    List<String> findExpiredActiveShortCodes(@Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Url u
            SET u.active = false, u.updatedAt = :now
            WHERE u.deleted = false
              AND u.active = true
              AND u.expiresAt IS NOT NULL
              AND u.expiresAt <= :now
            """)
    int deactivateExpiredUrls(@Param("now") Instant now);
}
