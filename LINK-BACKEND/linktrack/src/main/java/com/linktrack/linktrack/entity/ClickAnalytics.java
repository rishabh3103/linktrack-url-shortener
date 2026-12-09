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
import jakarta.persistence.Table;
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
 * Records an individual click event for a shortened URL using privacy-preserving IP hashing.
 */
@Entity
@Table(
        name = "click_analytics",
        indexes = {
                @Index(name = "idx_click_url_clicked_at", columnList = "url_id, clicked_at"),
                @Index(name = "idx_click_clicked_at", columnList = "clicked_at"),
                @Index(name = "idx_click_url_ip_hash", columnList = "url_id, anonymized_ip_hash")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ClickAnalytics {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Target URL is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "url_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_click_analytics_url")
    )
    @ToString.Exclude
    private Url url;

    @Column(name = "clicked_at", nullable = false, updatable = false)
    private Instant clickedAt;

    @Size(max = 512, message = "Referrer must not exceed 512 characters")
    @Column(length = 512)
    private String referrer;

    @Size(max = 100, message = "Browser must not exceed 100 characters")
    @Column(length = 100)
    private String browser;

    @Size(max = 100, message = "Operating system must not exceed 100 characters")
    @Column(name = "operating_system", length = 100)
    private String operatingSystem;

    @Size(max = 50, message = "Device type must not exceed 50 characters")
    @Column(name = "device_type", length = 50)
    private String deviceType;

    @Size(max = 100, message = "Country must not exceed 100 characters")
    @Column(length = 100)
    private String country;

    @Size(max = 64, message = "Anonymized IP hash must not exceed 64 characters")
    @Column(name = "anonymized_ip_hash", length = 64)
    private String anonymizedIpHash;

    @PrePersist
    void onCreate() {
        if (this.clickedAt == null) {
            this.clickedAt = Instant.now();
        }
    }
}
