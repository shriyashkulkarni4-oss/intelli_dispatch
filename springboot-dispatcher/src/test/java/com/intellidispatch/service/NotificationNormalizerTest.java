package com.intellidispatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationStatus;
import org.junit.jupiter.api.Test;

class NotificationNormalizerTest {

    private final NotificationNormalizer normalizer = new NotificationNormalizer();

    @Test
    void normalizesDefaultsAndDerivesUrgencyAndDeadlineFromMessage() {
        NotificationRequest req = new NotificationRequest();
        req.setPlatform("  GitHub ");
        req.setSender("  github-actions[bot] ");
        req.setMessage("Critical build failure on PR #12, fix within 2 hours");

        Notification n = normalizer.normalize(req);

        assertEquals("github", n.getPlatform());
        assertEquals("GitHub", n.getSourceType());
        assertEquals("Automated", n.getSenderType());
        assertEquals("Development", n.getCategory());
        assertEquals(5, n.getUrgency());
        assertEquals(2.0, n.getDeadlineHours(), 0.001);
        assertEquals(NotificationStatus.RECEIVED, n.getStatus());
        assertNotNull(n.getCreatedAt());
    }

    @Test
    void parsesMinutesAndTodayDeadlinePhrases() {
        NotificationRequest minsReq = new NotificationRequest();
        minsReq.setPlatform("telegram");
        minsReq.setSender("Prof. Rao");
        minsReq.setMessage("Urgent assignment due in 30 minutes");

        Notification minsNotif = normalizer.normalize(minsReq);
        assertEquals("Professor", minsNotif.getSenderType());
        assertEquals("Academic", minsNotif.getCategory());
        assertTrue(minsNotif.getUrgency() >= 4);
        assertEquals(0.5, minsNotif.getDeadlineHours(), 0.01);

        NotificationRequest todayReq = new NotificationRequest();
        todayReq.setPlatform("gmail");
        todayReq.setSender("teammate@example.com");
        todayReq.setMessage("Please review the draft today");

        Notification todayNotif = normalizer.normalize(todayReq);
        assertEquals("Email", todayNotif.getSourceType());
        assertEquals(6.0, todayNotif.getDeadlineHours(), 0.01);
    }
}
