package com.intellidispatch.service;

import com.intellidispatch.repository.NotificationRepository;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Stage 2 deduplication filter on {@code (platform, externalId)}.
 *
 * <p>Uses a thread-safe hash set for O(1) average duplicate detection, backed by a repository
 * lookup so uniqueness holds across application restarts as well.
 *
 * <p>Complexity: O(1) average time per lookup/insert, O(U) space for U unique keys.
 */
@Service
public class DeduplicationService {

    private final NotificationRepository notificationRepository;
    private final Set<String> seenKeys = ConcurrentHashMap.newKeySet();

    public DeduplicationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    /**
     * Checks whether {@code (platform, externalId)} has not been seen before and registers it.
     *
     * @param platform normalized or raw platform name
     * @param externalId platform-specific message identifier; null/blank items are never deduplicated
     * @return {@code true} if unique and registered, {@code false} if duplicate
     */
    public boolean registerIfUnique(String platform, String externalId) {
        if (externalId == null || externalId.isBlank()) {
            return true;
        }
        String normalizedPlatform = normalizePlatform(platform);
        String trimmedExternalId = externalId.trim();
        String key = buildKey(normalizedPlatform, trimmedExternalId);

        if (!seenKeys.add(key)) {
            return false;
        }
        if (notificationRepository.existsByPlatformAndExternalId(normalizedPlatform, trimmedExternalId)) {
            return false;
        }
        return true;
    }

    /**
     * Removes a key from the in-memory set (e.g., if persistence rolls back).
     */
    public void evict(String platform, String externalId) {
        if (externalId == null || externalId.isBlank()) {
            return;
        }
        seenKeys.remove(buildKey(normalizePlatform(platform), externalId.trim()));
    }

    public int cachedKeyCount() {
        return seenKeys.size();
    }

    public void clearCache() {
        seenKeys.clear();
    }

    static String normalizePlatform(String platform) {
        if (platform == null || platform.isBlank()) {
            return "manual";
        }
        return platform.trim().toLowerCase(Locale.ROOT);
    }

    private static String buildKey(String normalizedPlatform, String trimmedExternalId) {
        return normalizedPlatform + ":" + trimmedExternalId;
    }
}
