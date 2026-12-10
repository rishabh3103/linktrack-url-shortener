package com.linktrack.linktrack.service;

import com.linktrack.linktrack.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;

/**
 * Periodically deactivates expired short URLs without deleting historical click analytics.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkExpirationScheduler {

    private final UrlRepository urlRepository;
    private final ShortUrlCacheService shortUrlCacheService;

    @Scheduled(fixedDelayString = "${app.scheduler.expiration-check-ms:60000}")
    @Transactional
    public int deactivateExpiredLinks() {
        Instant now = Instant.now();
        List<String> expiredCodes = urlRepository.findExpiredActiveShortCodes(now);
        if (expiredCodes.isEmpty()) {
            return 0;
        }
        int updated = urlRepository.deactivateExpiredUrls(now);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    expiredCodes.forEach(shortUrlCacheService::evict);
                }
            });
        } else {
            expiredCodes.forEach(shortUrlCacheService::evict);
        }
        if (updated > 0) {
            log.info("Deactivated {} expired short URL(s)", updated);
        }
        return updated;
    }
}
