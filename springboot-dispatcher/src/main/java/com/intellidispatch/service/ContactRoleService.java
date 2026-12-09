package com.intellidispatch.service;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Manages registered workspace contacts and per-user assigned sender roles,
 * persisted via {@link FirebaseSyncService} when configured.
 */
@Service
public class ContactRoleService {

    public record StoredContact(String name, String email, Instant lastSeenAt) {
    }

    public record ContactRoleAssignment(String contactEmail, String contactName, String role) {
    }

    private final Map<String, StoredContact> contactsByEmail = new ConcurrentHashMap<>();
    private final Map<String, Map<String, String>> rolesByOwner = new ConcurrentHashMap<>();
    private final FirebaseSyncService firebaseSyncService;
    private volatile long lastFirebaseSyncMs = 0L;
    private static final long SYNC_COOLDOWN_MS = 3000L;

    public ContactRoleService(FirebaseSyncService firebaseSyncService) {
        this.firebaseSyncService = firebaseSyncService;
    }

    @PostConstruct
    public void restoreFromFirebase() {
        syncFromFirebase(true);
    }

    private synchronized void syncFromFirebase(boolean force) {
        if (!firebaseSyncService.isConfigured()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!force && (now - lastFirebaseSyncMs) < SYNC_COOLDOWN_MS) {
            return;
        }
        lastFirebaseSyncMs = now;
        JsonNode contactsNode = firebaseSyncService.fetchContacts();
        if (contactsNode != null && contactsNode.isObject()) {
            for (JsonNode c : contactsNode) {
                String email = c.path("email").asText("").trim().toLowerCase(Locale.ROOT);
                String name = c.path("name").asText("").trim();
                String seen = c.path("lastSeenAt").asText("");
                if (!email.isBlank() && !name.isBlank()) {
                    Instant ts = seen.isBlank() ? Instant.now() : Instant.parse(seen);
                    contactsByEmail.put(email, new StoredContact(name, email, ts));
                }
            }
        }
        JsonNode rolesNode = firebaseSyncService.fetchContactRoles();
        if (rolesNode != null && rolesNode.isObject()) {
            rolesNode.fields().forEachRemaining(ownerEntry -> {
                JsonNode contactMap = ownerEntry.getValue();
                if (contactMap != null && contactMap.isObject()) {
                    for (JsonNode r : contactMap) {
                        String owner = r.path("ownerEmail").asText("").trim().toLowerCase(Locale.ROOT);
                        String contact = r.path("contactEmail").asText("").trim().toLowerCase(Locale.ROOT);
                        String role = r.path("role").asText("").trim();
                        if (!owner.isBlank() && !contact.isBlank() && !role.isBlank()) {
                            rolesByOwner.computeIfAbsent(owner, k -> new ConcurrentHashMap<>())
                                    .put(contact, role);
                        }
                    }
                }
            });
        }
    }

    public StoredContact register(String rawName, String rawEmail) {
        String name = rawName == null ? "" : rawName.trim();
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        String displayName = name.isBlank() ? email.split("@")[0] : name;
        String finalEmail = email.isBlank()
                ? displayName.toLowerCase(Locale.ROOT).replaceAll("\\s+", "") + "@intellidispatch.local"
                : email;
        StoredContact stored = new StoredContact(displayName, finalEmail, Instant.now());
        contactsByEmail.put(finalEmail, stored);
        firebaseSyncService.saveContact(finalEmail, displayName, stored.lastSeenAt());
        return stored;
    }

    public List<StoredContact> search(String query) {
        syncFromFirebase(false);
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return List.of();
        }
        List<StoredContact> matches = new ArrayList<>();
        for (StoredContact u : contactsByEmail.values()) {
            if (u.name().toLowerCase(Locale.ROOT).contains(q)
                    || u.email().toLowerCase(Locale.ROOT).contains(q)) {
                matches.add(u);
            }
        }
        return matches;
    }

    public List<StoredContact> listAll() {
        syncFromFirebase(false);
        return new ArrayList<>(contactsByEmail.values());
    }

    public String getAssignedRole(String ownerEmail, String contactEmail) {
        syncFromFirebase(false);
        if (ownerEmail == null || ownerEmail.isBlank() || contactEmail == null || contactEmail.isBlank()) {
            return "";
        }
        Map<String, String> ownerMap = rolesByOwner.get(ownerEmail.trim().toLowerCase(Locale.ROOT));
        if (ownerMap == null) {
            return "";
        }
        return ownerMap.getOrDefault(contactEmail.trim().toLowerCase(Locale.ROOT), "");
    }

    public ContactRoleAssignment assignRole(String ownerEmail, String contactEmail, String contactName, String role) {
        String ownerKey = normalizeKey(ownerEmail);
        String contactKey = normalizeKey(contactEmail);
        if (contactKey.isBlank() && contactName != null && !contactName.isBlank()) {
            contactKey = contactName.trim().toLowerCase(Locale.ROOT);
        }
        String cleanRole = role == null ? "" : role.trim();
        Map<String, String> map = rolesByOwner.computeIfAbsent(ownerKey, k -> new ConcurrentHashMap<>());
        if (cleanRole.isBlank() || "Auto".equalsIgnoreCase(cleanRole)) {
            map.remove(contactKey);
            firebaseSyncService.saveContactRole(ownerKey, contactKey, "");
            return new ContactRoleAssignment(contactKey, contactName, "Auto");
        }
        map.put(contactKey, cleanRole);
        firebaseSyncService.saveContactRole(ownerKey, contactKey, cleanRole);
        return new ContactRoleAssignment(contactKey, contactName, cleanRole);
    }

    /**
     * Resolves an owner-assigned role for a given sender name/email if one was configured.
     */
    public String resolveRoleForSender(String ownerEmail, String senderName) {
        if (senderName == null || senderName.isBlank()) {
            return "";
        }
        String senderLower = senderName.trim().toLowerCase(Locale.ROOT);
        Map<String, String> ownerMap = null;
        if (ownerEmail != null && !ownerEmail.isBlank()) {
            ownerMap = rolesByOwner.get(normalizeKey(ownerEmail));
        }
        if (ownerMap == null && !rolesByOwner.isEmpty()) {
            // Fallback to any configured owner mapping when viewing default inbox
            for (Map<String, String> m : rolesByOwner.values()) {
                String found = matchSenderInMap(m, senderLower);
                if (!found.isBlank()) {
                    return found;
                }
            }
            return "";
        }
        return ownerMap != null ? matchSenderInMap(ownerMap, senderLower) : "";
    }

    private String matchSenderInMap(Map<String, String> map, String senderLower) {
        String direct = map.get(senderLower);
        if (direct != null && !direct.isBlank()) {
            return direct;
        }
        for (StoredContact c : contactsByEmail.values()) {
            if (c.name().equalsIgnoreCase(senderLower) || c.email().equalsIgnoreCase(senderLower)) {
                String role = map.get(c.email().toLowerCase(Locale.ROOT));
                if (role != null && !role.isBlank()) {
                    return role;
                }
            }
        }
        return "";
    }

    public static int importanceForRole(String role) {
        if (role == null) return 3;
        return switch (role.trim().toLowerCase(Locale.ROOT)) {
            case "vip", "professor" -> 5;
            case "family", "manager", "client", "recruiter" -> 4;
            case "teammate" -> 3;
            case "friend", "user" -> 2;
            default -> 3;
        };
    }

    private static String normalizeKey(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }
}
