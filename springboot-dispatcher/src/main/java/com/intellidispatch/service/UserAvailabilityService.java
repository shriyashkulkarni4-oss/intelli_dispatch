package com.intellidispatch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.analysis.BatchSelector.BatchCandidate;
import com.intellidispatch.analysis.BatchSelector.BatchSelectionResult;
import com.intellidispatch.analysis.DeadlineScheduler.DeadlineJob;
import com.intellidispatch.analysis.DeadlineScheduler.DeadlineScheduleResult;
import com.intellidispatch.analysis.EarliestDeadlineFirst;
import com.intellidispatch.analysis.KnapsackDpBatchSelector;
import com.intellidispatch.analysis.MergeSortBulk;
import com.intellidispatch.analysis.MergeSortInversionCounter;
import com.intellidispatch.analysis.QuickselectTopK;
import com.intellidispatch.model.Notification;
import com.intellidispatch.queue.CustomBinaryHeap;
import com.intellidispatch.queue.PriorityComparators;
import com.intellidispatch.queue.QueueItem;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Tracks recipient availability, VIP rules, configurable platform weights,
 * and orchestrates pure-Java DAA algorithms directly on live notifications.
 */
@Service
public class UserAvailabilityService {

    public enum AvailabilityMode {
        AVAILABLE,
        BUSY,
        FOCUS_MODE,
        DND
    }

    public record AvailabilityState(
            AvailabilityMode mode,
            String statusNote,
            int busyThreshold,
            int focusThreshold,
            int dndThreshold,
            List<String> vipSenders,
            Map<String, Double> platformWeights,
            Instant updatedAt
    ) {
    }

    public record PriorityBreakdown(
            double baseScore,
            double effectiveScore,
            double urgencyPoints,
            double senderPoints,
            double deadlinePoints,
            double platformPoints,
            double availabilityAdjustment,
            boolean vipSender,
            boolean deferredByAvailability,
            String availabilityDecision,
            List<String> reasons
    ) {
    }

    public record RankedNotificationResponse(
            Long id,
            String platform,
            String externalId,
            String sender,
            String message,
            String sourceType,
            String senderType,
            String category,
            int urgency,
            int baseImportance,
            double deadlineHours,
            double priorityScore,
            String status,
            int attempts,
            String failureReason,
            int processingCostMs,
            String channel,
            String recipientUser,
            Instant createdAt,
            Instant prioritizedAt,
            Instant processedAt,
            String ratingSource,
            String aiReason,
            PriorityBreakdown breakdown
    ) {
    }

    public record DaaInsightsReport(
            int itemCount,
            Long heapTopId,
            double heapTopScore,
            long priorityInversions,
            List<Long> quickselectTopKIds,
            long edfMaxLatenessMs,
            int edfMissedDeadlines,
            int knapsackBudgetMs,
            List<Long> knapsackSelectedIds,
            double knapsackTotalValue,
            int knapsackTotalCostMs
    ) {
    }

    private final ContactRoleService contactRoleService;
    private static final class UserProfile {
        volatile AvailabilityMode mode = AvailabilityMode.AVAILABLE;
        volatile String statusNote = "Ready for incoming messages";
        volatile int busyThreshold = 58;
        volatile int focusThreshold = 70;
        volatile int dndThreshold = 88;
        volatile Instant updatedAt = Instant.now();
        final Set<String> vipSenders = new CopyOnWriteArraySet<>(
                List.of("Prof.", "Dr.", "Dean", "Placement", "Security", "Manager", "Client"));
        final Map<String, Double> platformWeights = new ConcurrentHashMap<>(defaultPlatformWeights());
    }

    private final ContactRoleService contactRoleService;
    private final FirebaseSyncService firebaseSyncService;
    private final Map<String, UserProfile> profilesByOwner = new ConcurrentHashMap<>();

    @Autowired
    public UserAvailabilityService(
            ContactRoleService contactRoleService,
            FirebaseSyncService firebaseSyncService) {
        this.contactRoleService = contactRoleService;
        this.firebaseSyncService = firebaseSyncService;
    }

    @PostConstruct
    public void restoreFromFirebase() {
        getProfile("default");
    }

    private static String normalizeOwner(String ownerEmail) {
        if (ownerEmail == null || ownerEmail.isBlank()) {
            return "default";
        }
        return ownerEmail.trim().toLowerCase(Locale.ROOT);
    }

    private UserProfile getProfile(String ownerEmail) {
        String key = normalizeOwner(ownerEmail);
        return profilesByOwner.computeIfAbsent(key, k -> {
            UserProfile profile = new UserProfile();
            loadProfileFromFirebase(k, profile);
            return profile;
        });
    }

    private void loadProfileFromFirebase(String ownerKey, UserProfile profile) {
        if (!firebaseSyncService.isConfigured()) {
            return;
        }
        JsonNode node = firebaseSyncService.fetchAvailabilityState(ownerKey);
        if (node == null || !node.isObject()) {
            return;
        }
        try {
            if (node.hasNonNull("mode")) {
                profile.mode = AvailabilityMode.valueOf(node.get("mode").asText());
            }
            if (node.hasNonNull("statusNote")) {
                profile.statusNote = node.get("statusNote").asText();
            }
            if (node.has("busyThreshold")) {
                profile.busyThreshold = node.get("busyThreshold").asInt(58);
            }
            if (node.has("focusThreshold")) {
                profile.focusThreshold = node.get("focusThreshold").asInt(70);
            }
            if (node.has("dndThreshold")) {
                profile.dndThreshold = node.get("dndThreshold").asInt(88);
            }
            if (node.has("vipSenders") && node.get("vipSenders").isArray()) {
                List<String> restoredVips = new ArrayList<>();
                for (JsonNode v : node.get("vipSenders")) {
                    if (!v.asText("").isBlank()) restoredVips.add(v.asText().trim());
                }
                profile.vipSenders.clear();
                profile.vipSenders.addAll(restoredVips);
            }
            if (node.has("platformWeights") && node.get("platformWeights").isObject()) {
                node.get("platformWeights").fields().forEachRemaining(e ->
                        profile.platformWeights.put(e.getKey().toLowerCase(Locale.ROOT), e.getValue().asDouble()));
            }
        } catch (Exception ignored) {
            // keep defaults if Firebase state is partial
        }
    }

    public static Map<String, Double> defaultPlatformWeights() {
        Map<String, Double> defaults = new LinkedHashMap<>();
        defaults.put("gmail", 8.0);
        defaults.put("linkedin", 6.0);
        defaults.put("github", 5.0);
        defaults.put("whatsapp", 2.0);
        defaults.put("telegram", 0.0);
        defaults.put("x", -3.0);
        defaults.put("instagram", -5.0);
        return defaults;
    }

    public AvailabilityState getState() {
        return getState(null);
    }

    public AvailabilityState getState(String ownerEmail) {
        UserProfile profile = getProfile(ownerEmail);
        Map<String, Double> orderedWeights = new LinkedHashMap<>();
        for (String key : List.of("gmail", "linkedin", "github", "whatsapp", "telegram", "x", "instagram")) {
            orderedWeights.put(key, profile.platformWeights.getOrDefault(key, 0.0));
        }
        return new AvailabilityState(
                profile.mode,
                profile.statusNote,
                profile.busyThreshold,
                profile.focusThreshold,
                profile.dndThreshold,
                new ArrayList<>(profile.vipSenders),
                orderedWeights,
                profile.updatedAt
        );
    }

    public synchronized AvailabilityState updateState(
            AvailabilityMode newMode,
            String newNote,
            Integer newFocusThreshold,
            Integer newDndThreshold,
            List<String> newVipSenders) {
        return updateState(null, newMode, newNote, null, newFocusThreshold, newDndThreshold, newVipSenders, null);
    }

    public synchronized AvailabilityState updateState(
            AvailabilityMode newMode,
            String newNote,
            Integer newBusyThreshold,
            Integer newFocusThreshold,
            Integer newDndThreshold,
            List<String> newVipSenders,
            Map<String, Double> newPlatformWeights) {
        return updateState(null, newMode, newNote, newBusyThreshold, newFocusThreshold, newDndThreshold, newVipSenders, newPlatformWeights);
    }

    public synchronized AvailabilityState updateState(
            String ownerEmail,
            AvailabilityMode newMode,
            String newNote,
            Integer newBusyThreshold,
            Integer newFocusThreshold,
            Integer newDndThreshold,
            List<String> newVipSenders,
            Map<String, Double> newPlatformWeights) {
        String key = normalizeOwner(ownerEmail);
        UserProfile profile = getProfile(key);
        if (newMode != null) {
            profile.mode = newMode;
        }
        if (newNote != null) {
            profile.statusNote = newNote.trim().isEmpty() ? defaultNoteFor(profile.mode) : newNote.trim();
        } else if (newMode != null) {
            profile.statusNote = defaultNoteFor(profile.mode);
        }
        if (newBusyThreshold != null) {
            profile.busyThreshold = Math.max(0, Math.min(100, newBusyThreshold));
        }
        if (newFocusThreshold != null) {
            profile.focusThreshold = Math.max(0, Math.min(100, newFocusThreshold));
        }
        if (newDndThreshold != null) {
            profile.dndThreshold = Math.max(0, Math.min(100, newDndThreshold));
        }
        if (newVipSenders != null) {
            Set<String> cleaned = new LinkedHashSet<>();
            for (String s : newVipSenders) {
                if (s != null && !s.isBlank()) {
                    cleaned.add(s.trim());
                }
            }
            profile.vipSenders.clear();
            profile.vipSenders.addAll(cleaned);
        }
        if (newPlatformWeights != null) {
            for (Map.Entry<String, Double> entry : newPlatformWeights.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    double clamped = Math.max(-20.0, Math.min(25.0, entry.getValue()));
                    profile.platformWeights.put(entry.getKey().trim().toLowerCase(Locale.ROOT), round2(clamped));
                }
            }
        }
        profile.updatedAt = Instant.now();
        AvailabilityState state = getState(key);
        firebaseSyncService.saveAvailabilityState(key, state);
        return state;
    }

    public PriorityBreakdown evaluate(Notification n) {
        return evaluate(n, null);
    }

    public PriorityBreakdown evaluate(Notification n, String ownerEmail) {
        UserProfile profile = getProfile(ownerEmail);
        String assignedRole = contactRoleService.resolveRoleForSender(ownerEmail, n.getSender());
        String effectiveSenderType = !assignedRole.isBlank() ? assignedRole : n.getSenderType();
        int effectiveImportance = !assignedRole.isBlank()
                ? ContactRoleService.importanceForRole(assignedRole)
                : n.getBaseImportance();

        double urgencyPts = round2((Math.max(1, Math.min(5, n.getUrgency())) / 5.0) * 35.0);
        double senderPts = round2((Math.max(1, Math.min(5, effectiveImportance)) / 5.0) * 35.0);

        double liveDeadline = remainingDeadlineHours(n);
        double deadlinePts = round2(computeDeadlinePoints(liveDeadline));
        double staticDeadlinePts = round2(computeDeadlinePoints(n.getDeadlineHours()));
        double deadlineDecayBoost = Math.max(0.0, deadlinePts - staticDeadlinePts);

        double storedSenderPts = round2((Math.max(1, Math.min(5, n.getBaseImportance())) / 5.0) * 35.0);
        double roleDelta = round2(senderPts - storedSenderPts);

        boolean vip = isVipSender(profile, n.getSender(), effectiveSenderType)
                || "VIP".equalsIgnoreCase(effectiveSenderType);
        double platformPts = round2(computePlatformPoints(profile, n.getPlatform()));
        double baseScore = round2(n.getPriorityScore() + roleDelta);
        double preModeScore = baseScore + platformPts + deadlineDecayBoost;
        double adjustment = deadlineDecayBoost;

        List<String> reasons = new ArrayList<>();
        if (n.getRatingSource() != null && n.getRatingSource().startsWith("AI:")) {
            reasons.add(n.getAiReason() != null && !n.getAiReason().isBlank()
                    ? "AI: " + n.getAiReason()
                    : "AI Urgency " + n.getUrgency() + "/5");
        } else {
            reasons.add("Urgency " + n.getUrgency() + "/5");
        }
        reasons.add(platformReason(n.getPlatform(), platformPts));

        if (!assignedRole.isBlank()) {
            reasons.add("Assigned Role: " + assignedRole);
        }

        if (liveDeadline <= 1.0) {
            reasons.add("Critical deadline <= 1h");
        } else if (liveDeadline <= 4.0) {
            reasons.add("Tight deadline <= 4h");
        } else if (liveDeadline <= 12.0) {
            reasons.add("Due within 12h");
        }

        if (vip) {
            reasons.add("VIP / Key Sender (" + effectiveSenderType + ")");
            adjustment += 6.0;
            preModeScore += 6.0;
        } else if ("Professor".equalsIgnoreCase(effectiveSenderType)
                || "Family".equalsIgnoreCase(effectiveSenderType)
                || "Manager".equalsIgnoreCase(effectiveSenderType)
                || "Client".equalsIgnoreCase(effectiveSenderType)
                || "Recruiter".equalsIgnoreCase(effectiveSenderType)) {
            reasons.add("Key Sender (" + effectiveSenderType + ")");
            adjustment += 4.0;
            preModeScore += 4.0;
        }

        AvailabilityMode currentMode = profile.mode;
        int busyThreshold = profile.busyThreshold;
        int focusThreshold = profile.focusThreshold;
        int dndThreshold = profile.dndThreshold;
        boolean deferred = false;
        String decision = "Immediate";

        switch (currentMode) {
            case AVAILABLE -> decision = "Immediate (Available)";
            case BUSY -> {
                boolean passesBusy = preModeScore >= busyThreshold
                        || vip
                        || liveDeadline <= 4.0
                        || n.getUrgency() >= 4;
                if (passesBusy) {
                    adjustment += 4.0;
                    decision = "Allowed in Busy (Urgent / >= " + busyThreshold + ")";
                    reasons.add("Passes Busy cutoff");
                } else {
                    deferred = true;
                    adjustment -= 15.0;
                    decision = "Held in Busy (< " + busyThreshold + ")";
                    reasons.add("Held by Busy Mode");
                }
            }
            case FOCUS_MODE -> {
                boolean breaksThrough = preModeScore >= focusThreshold
                        || vip
                        || liveDeadline <= 2.0
                        || "System".equalsIgnoreCase(n.getCategory());
                if (breaksThrough) {
                    adjustment += 5.0;
                    decision = "Breakthrough (Focus Allowed)";
                    reasons.add("Breaks Focus threshold");
                } else {
                    deferred = true;
                    adjustment -= 25.0;
                    decision = "Held until Focus ends (< " + focusThreshold + ")";
                    reasons.add("Held by Focus Mode");
                }
            }
            case DND -> {
                boolean emergency = preModeScore >= dndThreshold
                        || (vip && n.getUrgency() >= 4)
                        || (n.getUrgency() == 5 && liveDeadline <= 1.0);
                if (emergency) {
                    adjustment += 8.0;
                    decision = "Critical Override (DND)";
                    reasons.add("DND Emergency Override");
                } else {
                    deferred = true;
                    adjustment -= 40.0;
                    decision = "Silenced in DND (< " + dndThreshold + ")";
                    reasons.add("Silenced by DND");
                }
            }
        }

        double effectiveScore = Math.max(0.0, Math.min(100.0, round2(baseScore + platformPts + adjustment)));
        return new PriorityBreakdown(
                round2(baseScore),
                effectiveScore,
                urgencyPts,
                senderPts,
                deadlinePts,
                platformPts,
                round2(adjustment),
                vip,
                deferred,
                decision,
                reasons
        );
    }

    public List<RankedNotificationResponse> rank(List<Notification> notifications, String lens) {
        return rank(notifications, lens, null);
    }

    public List<RankedNotificationResponse> rank(List<Notification> notifications, String lens, String ownerEmail) {
        String normalizedLens = lens == null ? "smart" : lens.trim().toLowerCase(Locale.ROOT);
        List<RankedNotificationResponse> items = new ArrayList<>(notifications.size());
        Map<Long, RankedNotificationResponse> byId = new HashMap<>(notifications.size());

        for (Notification n : notifications) {
            String assignedRole = contactRoleService.resolveRoleForSender(ownerEmail, n.getSender());
            String displaySenderType = !assignedRole.isBlank() ? assignedRole : n.getSenderType();
            int displayImportance = !assignedRole.isBlank()
                    ? ContactRoleService.importanceForRole(assignedRole)
                    : n.getBaseImportance();
            RankedNotificationResponse row = toRanked(n, displaySenderType, displayImportance, evaluate(n, ownerEmail));
            items.add(row);
            byId.put(row.id(), row);
        }
        if (items.size() <= 1) {
            return items;
        }

        if ("edf".equals(normalizedLens)) {
            List<DeadlineJob> jobs = items.stream()
                    .map(r -> new DeadlineJob(
                            r.id(),
                            Math.max(1L, r.processingCostMs()),
                            Math.max(1L, Math.round(r.deadlineHours() * 3_600_000.0)),
                            r.breakdown().effectiveScore()))
                    .toList();
            DeadlineScheduleResult edfResult = new EarliestDeadlineFirst().schedule(jobs);
            List<RankedNotificationResponse> ordered = new ArrayList<>(items.size());
            for (DeadlineJob job : edfResult.orderedJobs()) {
                RankedNotificationResponse row = byId.get(job.id());
                if (row != null) {
                    ordered.add(row);
                }
            }
            return ordered;
        }

        if ("knapsack".equals(normalizedLens)) {
            List<BatchCandidate> candidates = items.stream()
                    .map(r -> new BatchCandidate(r.id(), r.breakdown().effectiveScore(), Math.max(1, r.processingCostMs())))
                    .toList();
            int budgetMs = 150;
            BatchSelectionResult dpResult = new KnapsackDpBatchSelector().selectBatch(candidates, budgetMs);
            Set<Long> selectedIds = new HashSet<>();
            for (BatchCandidate c : dpResult.selected()) {
                selectedIds.add(c.id());
            }
            Comparator<RankedNotificationResponse> knapsackCmp = Comparator
                    .comparing((RankedNotificationResponse r) -> !selectedIds.contains(r.id()))
                    .thenComparing(Comparator.comparingDouble((RankedNotificationResponse r) -> r.breakdown().effectiveScore()).reversed());
            return new MergeSortBulk<RankedNotificationResponse>().sort(items, knapsackCmp);
        }

        Comparator<RankedNotificationResponse> comparator = switch (normalizedLens) {
            case "fifo" -> Comparator.comparing(RankedNotificationResponse::createdAt)
                    .thenComparing(RankedNotificationResponse::id);
            case "priority" -> Comparator.comparingDouble(RankedNotificationResponse::priorityScore).reversed()
                    .thenComparingDouble(RankedNotificationResponse::deadlineHours)
                    .thenComparing(RankedNotificationResponse::createdAt);
            default -> Comparator.comparing((RankedNotificationResponse r) -> r.breakdown().deferredByAvailability())
                    .thenComparing(Comparator.comparingDouble((RankedNotificationResponse r) -> r.breakdown().effectiveScore()).reversed())
                    .thenComparingDouble(RankedNotificationResponse::deadlineHours)
                    .thenComparing(RankedNotificationResponse::createdAt);
        };

        return new MergeSortBulk<RankedNotificationResponse>().sort(items, comparator);
    }

    public DaaInsightsReport computeInsights(List<Notification> notifications, int budgetMs, int topK) {
        return computeInsights(notifications, budgetMs, topK, null);
    }

    public DaaInsightsReport computeInsights(
            List<Notification> notifications, int budgetMs, int topK, String ownerEmail) {
        if (notifications.isEmpty()) {
            return new DaaInsightsReport(0, null, 0.0, 0L, List.of(), 0L, 0, budgetMs, List.of(), 0.0, 0);
        }

        List<RankedNotificationResponse> evaluated = new ArrayList<>(notifications.size());
        for (Notification n : notifications) {
            evaluated.add(toRanked(n, n.getSenderType(), n.getBaseImportance(), evaluate(n, ownerEmail)));
        }

        CustomBinaryHeap<QueueItem> heap = new CustomBinaryHeap<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
        List<QueueItem> queueItems = evaluated.stream()
                .map(r -> new QueueItem(
                        r.id(),
                        r.breakdown().effectiveScore(),
                        r.createdAt(),
                        r.processingCostMs(),
                        r.channel(),
                        r.recipientUser()))
                .toList();
        heap.buildFrom(queueItems);
        QueueItem heapTop = heap.peek();

        Comparator<RankedNotificationResponse> byArrival = Comparator
                .comparing(RankedNotificationResponse::createdAt)
                .thenComparing(RankedNotificationResponse::id);
        List<RankedNotificationResponse> arrivalOrder = new MergeSortBulk<RankedNotificationResponse>()
                .sort(evaluated, byArrival);
        Comparator<RankedNotificationResponse> byPriorityDesc = Comparator
                .comparingDouble((RankedNotificationResponse r) -> r.breakdown().effectiveScore()).reversed()
                .thenComparing(RankedNotificationResponse::createdAt);
        long inversions = new MergeSortInversionCounter<RankedNotificationResponse>()
                .countInversions(arrivalOrder, byPriorityDesc);

        int boundedK = Math.max(1, Math.min(evaluated.size(), topK));
        List<RankedNotificationResponse> topKItems = new QuickselectTopK<RankedNotificationResponse>()
                .selectTopK(evaluated, boundedK, byPriorityDesc);
        List<Long> topKIds = topKItems.stream().map(RankedNotificationResponse::id).toList();

        List<DeadlineJob> jobs = evaluated.stream()
                .map(r -> new DeadlineJob(
                        r.id(),
                        Math.max(1L, r.processingCostMs()),
                        Math.max(1L, Math.round(r.deadlineHours() * 3_600_000.0)),
                        r.breakdown().effectiveScore()))
                .toList();
        DeadlineScheduleResult edf = new EarliestDeadlineFirst().schedule(jobs);

        int safeBudget = Math.max(10, Math.min(5000, budgetMs));
        List<BatchCandidate> candidates = evaluated.stream()
                .map(r -> new BatchCandidate(r.id(), r.breakdown().effectiveScore(), Math.max(1, r.processingCostMs())))
                .toList();
        BatchSelectionResult dp = new KnapsackDpBatchSelector().selectBatch(candidates, safeBudget);
        List<Long> dpIds = dp.selected().stream().map(BatchCandidate::id).toList();

        return new DaaInsightsReport(
                evaluated.size(),
                heapTop != null ? heapTop.id() : null,
                heapTop != null ? round2(heapTop.priorityScore()) : 0.0,
                inversions,
                topKIds,
                edf.maxLatenessMs(),
                edf.missedDeadlineCount(),
                safeBudget,
                dpIds,
                round2(dp.totalValue()),
                dp.totalCostMs()
        );
    }

    private static RankedNotificationResponse toRanked(
            Notification n, String senderType, int importance, PriorityBreakdown breakdown) {
        return new RankedNotificationResponse(
                n.getId(),
                n.getPlatform(),
                n.getExternalId(),
                n.getSender(),
                n.getMessage(),
                n.getSourceType(),
                senderType,
                n.getCategory(),
                n.getUrgency(),
                importance,
                round2(remainingDeadlineHours(n)),
                n.getPriorityScore(),
                n.getStatus().name(),
                n.getAttempts(),
                n.getFailureReason(),
                n.getProcessingCostMs(),
                n.getChannel(),
                n.getRecipientUser(),
                n.getCreatedAt(),
                n.getPrioritizedAt(),
                n.getProcessedAt(),
                n.getRatingSource(),
                n.getAiReason(),
                breakdown
        );
    }

    private static double remainingDeadlineHours(Notification n) {
        if (n.getCreatedAt() == null) {
            return Math.max(0.05, n.getDeadlineHours());
        }
        double elapsedHours = Math.max(0.0, Duration.between(n.getCreatedAt(), Instant.now()).toMillis() / 3_600_000.0);
        return Math.max(0.05, n.getDeadlineHours() - elapsedHours);
    }

    private boolean isVipSender(UserProfile profile, String sender, String senderType) {
        String haystack = ((sender == null ? "" : sender) + " " + (senderType == null ? "" : senderType))
                .toLowerCase(Locale.ROOT);
        for (String vip : profile.vipSenders) {
            if (!vip.isBlank() && haystack.contains(vip.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private double computePlatformPoints(UserProfile profile, String platform) {
        if (platform == null) return 0.0;
        String key = platform.trim().toLowerCase(Locale.ROOT);
        return profile.platformWeights.getOrDefault(key, 0.0);
    }

    private static String platformReason(String platform, double pts) {
        String label = platform == null ? "App" : platform.trim();
        String sign = pts >= 0 ? "+" : "";
        return label + " (" + sign + (int) Math.round(pts) + " platform weight)";
    }

    private static double computeDeadlinePoints(double deadlineHours) {
        double dl = Math.max(0.0, deadlineHours);
        if (dl <= 1.0) return 30.0;
        if (dl <= 4.0) return 26.0;
        if (dl <= 12.0) return 20.0;
        if (dl <= 24.0) return 14.0;
        if (dl <= 48.0) return 8.0;
        return 4.0;
    }

    private static String defaultNoteFor(AvailabilityMode m) {
        return switch (m) {
            case AVAILABLE -> "Ready for incoming messages";
            case BUSY -> "In meeting / busy — prioritizing tight deadlines";
            case FOCUS_MODE -> "Deep work — holding low-priority alerts";
            case DND -> "Do Not Disturb — critical overrides only";
        };
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
