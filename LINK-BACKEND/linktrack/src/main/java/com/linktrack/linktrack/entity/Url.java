package com.linktrack.linktrack.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

/**
 * Represents a shortened URL owned by a user, including lifecycle status and click summary.
 */
@Entity
@Table(
        name = "urls",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_urls_short_code", columnNames = "short_code"),
                @UniqueConstraint(name = "uk_urls_custom_alias", columnNames = "custom_alias")
        },
        indexes = {
                @Index(name = "idx_urls_user_deleted_created", columnList = "user_id, is_deleted, created_at"),
                @Index(name = "idx_urls_active_deleted_expires", columnList = "is_active, is_deleted, expires_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Url {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Owner user is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_urls_user")
    )
    @ToString.Exclude
    private User user;

    @NotBlank(message = "Original URL is required")
    @Size(max = 2048, message = "Original URL must not exceed 2048 characters")
    @Column(name = "original_url", nullable = false, length = 2048)
    private String originalUrl;

    @NotBlank(message = "Short code is required")
    @Size(min = 3, max = 64, message = "Short code must be between 3 and 64 characters")
    @Column(name = "short_code", nullable = false, length = 64)
    private String shortCode;

    @Size(min = 3, max = 64, message = "Custom alias must be between 3 and 64 characters")
    @Column(name = "custom_alias", length = 64)
    private String customAlias;

    @Size(max = 150, message = "Title must not exceed 150 characters")
    @Column(length = 150)
    private String title;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(length = 500)
    private String description;

    @Min(value = 0, message = "Total clicks cannot be negative")
    @Builder.Default
    @Column(name = "total_clicks", nullable = false)
    private long totalClicks = 0L;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Builder.Default
    @Column(name = "is_deleted", nullable = false)
    private boolean deleted = false;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    /**
     * Checks whether this link has passed its configured expiration timestamp.
     */
    public boolean isExpiredAt(Instant now) {
        return this.expiresAt != null && !this.expiresAt.isAfter(now);
    }

    /**
     * Marks this URL as soft-deleted while preserving historical click analytics records.
     */
    public void softDelete(Instant now) {
        this.deleted = true;
        this.active = false;
        this.deletedAt = now;
    }
}
