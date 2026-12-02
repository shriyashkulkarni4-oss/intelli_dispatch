package com.intellidispatch.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.intellidispatch.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeduplicationServiceTest {

    private NotificationRepository repository;
    private DeduplicationService deduplicationService;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        deduplicationService = new DeduplicationService(repository);
    }

    @Test
    void rejectsDuplicateWithinSamePlatform() {
        when(repository.existsByPlatformAndExternalId("telegram", "msg-101")).thenReturn(false);

        assertTrue(deduplicationService.registerIfUnique("Telegram", "msg-101"));
        assertFalse(deduplicationService.registerIfUnique("telegram", " msg-101 "));
    }

    @Test
    void allowsSameExternalIdAcrossDifferentPlatforms() {
        when(repository.existsByPlatformAndExternalId("telegram", "42")).thenReturn(false);
        when(repository.existsByPlatformAndExternalId("github", "42")).thenReturn(false);

        assertTrue(deduplicationService.registerIfUnique("telegram", "42"));
        assertTrue(deduplicationService.registerIfUnique("github", "42"));
    }

    @Test
    void allowsNullOrBlankExternalIdRepeatedly() {
        assertTrue(deduplicationService.registerIfUnique("manual", null));
        assertTrue(deduplicationService.registerIfUnique("manual", "   "));
        assertTrue(deduplicationService.registerIfUnique("manual", null));
    }

    @Test
    void detectsPersistedDuplicateAfterCacheClear() {
        when(repository.existsByPlatformAndExternalId("github", "issue-7")).thenReturn(true);

        deduplicationService.clearCache();
        assertFalse(deduplicationService.registerIfUnique("github", "issue-7"));
    }
}
