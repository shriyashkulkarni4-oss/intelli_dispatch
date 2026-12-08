package com.intellidispatch.service;

import com.intellidispatch.model.NotificationRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Generates realistic simulated platform payloads so the entire ingestion and prioritization
 * pipeline runs end-to-end with zero external credentials.
 */
@Service
public class SimulatorPayloadService {

    public static final Set<String> SUPPORTED_PLATFORMS =
            Set.of("telegram", "github", "gmail", "whatsapp", "instagram", "x", "linkedin");

    public List<NotificationRequest> generatePayloads(String platform, int count) {
        String normalized = platform == null ? "" : platform.trim().toLowerCase(Locale.ROOT);
        int boundedCount = Math.max(1, Math.min(100, count));

        if ("all".equals(normalized)) {
            List<String> platforms = List.of("telegram", "github", "gmail", "whatsapp", "instagram", "x");
            List<NotificationRequest> all = new ArrayList<>(boundedCount * platforms.size());
            for (String p : platforms) {
                for (int i = 0; i < boundedCount; i++) {
                    all.add(buildSample(p, i));
                }
            }
            return all;
        }

        if (!SUPPORTED_PLATFORMS.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported simulator platform '" + platform + "'. Supported: telegram, github, gmail, whatsapp, instagram, x, all");
        }

        List<NotificationRequest> list = new ArrayList<>(boundedCount);
        for (int i = 0; i < boundedCount; i++) {
            list.add(buildSample(normalized, i));
        }
        return list;
    }

    private static NotificationRequest buildSample(String platform, int index) {
        String uid = UUID.randomUUID().toString().substring(0, 8);
        NotificationRequest req = new NotificationRequest();
        req.setPlatform(platform);
        req.setExternalId("sim-" + platform + "-" + uid + "-" + index);
        req.setChannel(platform);
        req.setRecipientUser("student-demo");
        req.setCreatedAt(Instant.now());

        switch (platform) {
            case "telegram" -> {
                req.setSender(index % 2 == 0 ? "Prof. Sharma (DAA)" : "Project Teammate");
                req.setSenderType(index % 2 == 0 ? "Professor" : "Teammate");
                req.setSourceType("Chat");
                req.setCategory("Academic");
                req.setMessage(index % 2 == 0
                        ? "Urgent: DAA viva schedule updated, submit Phase A report within 2 hours."
                        : "Hey, pushed the latest heap comparator fixes—can you review today?");
                req.setUrgency(index % 2 == 0 ? 5 : 3);
                req.setBaseImportance(index % 2 == 0 ? 5 : 3);
                req.setDeadlineHours(index % 2 == 0 ? 2.0 : 10.0);
            }
            case "github" -> {
                req.setSender("github-actions[bot]");
                req.setSenderType("Automated");
                req.setSourceType("GitHub");
                req.setCategory("Development");
                req.setMessage(index % 2 == 0
                        ? "Critical CI failed on PR #42 (main): unit tests broken, fix immediately."
                        : "New review requested on PR #45: Implement CustomBinaryHeap siftDown.");
                req.setUrgency(index % 2 == 0 ? 5 : 3);
                req.setBaseImportance(4);
                req.setDeadlineHours(index % 2 == 0 ? 1.0 : 12.0);
            }
            case "gmail" -> {
                req.setSender(index % 2 == 0 ? "accounts-security@university.edu" : "dean-office@university.edu");
                req.setSenderType(index % 2 == 0 ? "Automated" : "Professor");
                req.setSourceType("Email");
                req.setCategory(index % 2 == 0 ? "System" : "Academic");
                req.setMessage(index % 2 == 0
                        ? "Security alert: new OAuth sign-in detected, action required within 1 hour."
                        : "Reminder: CS3212 assignment deadline is tomorrow at 11:59 PM.");
                req.setUrgency(index % 2 == 0 ? 5 : 4);
                req.setBaseImportance(index % 2 == 0 ? 5 : 4);
                req.setDeadlineHours(index % 2 == 0 ? 1.0 : 24.0);
            }
            case "whatsapp" -> {
                req.setSender("Campus Placement Cell (Business)");
                req.setSenderType("Automated");
                req.setSourceType("Chat");
                req.setCategory("General");
                req.setMessage("Deadline reminder: confirm interview slot within 3 hours.");
                req.setUrgency(4);
                req.setBaseImportance(4);
                req.setDeadlineHours(3.0);
            }
            case "instagram" -> {
                req.setSender("techclub_official");
                req.setSenderType("User");
                req.setSourceType("Social");
                req.setCategory("General");
                req.setMessage("Mentioned your handle in a hackathon recap post.");
                req.setUrgency(2);
                req.setBaseImportance(2);
                req.setDeadlineHours(48.0);
            }
            case "x" -> {
                req.setSender("@springcentral");
                req.setSenderType("User");
                req.setSourceType("Social");
                req.setCategory("Development");
                req.setMessage("Mention: Spring Boot 3.4 release notes and security advisory.");
                req.setUrgency(3);
                req.setBaseImportance(3);
                req.setDeadlineHours(24.0);
            }
            case "linkedin" -> {
                req.setSender("Tech Recruiter (LinkedIn)");
                req.setSenderType("Client");
                req.setSourceType("Social");
                req.setCategory("General");
                req.setMessage("Interview invite: confirm summer internship slot within 4 hours.");
                req.setUrgency(4);
                req.setBaseImportance(4);
                req.setDeadlineHours(4.0);
            }
            default -> throw new IllegalArgumentException("Unsupported platform: " + platform);
        }
        return req;
    }
}
