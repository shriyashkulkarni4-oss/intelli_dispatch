package com.intellidispatch.controller;

import com.intellidispatch.service.ContactRoleService;
import com.intellidispatch.service.ContactRoleService.ContactRoleAssignment;
import com.intellidispatch.service.ContactRoleService.StoredContact;
import com.intellidispatch.service.UserAvailabilityService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes logged-in workspace contacts and per-user contact role assignments.
 */
@RestController
public class WorkspaceUserController {

    public record RegisterUserRequest(String name, String email) {
    }

    public record AssignRoleRequest(
            String ownerEmail,
            String contactEmail,
            String contactName,
            String role
    ) {
    }

    public record WorkspaceUserView(
            String name,
            String email,
            String availabilityMode,
            String statusNote,
            Instant lastSeenAt,
            String assignedRole
    ) {
    }

    private final ContactRoleService contactRoleService;
    private final UserAvailabilityService availabilityService;

    public WorkspaceUserController(
            ContactRoleService contactRoleService,
            UserAvailabilityService availabilityService) {
        this.contactRoleService = contactRoleService;
        this.availabilityService = availabilityService;
    }

    @PostMapping("/api/users/register")
    public ResponseEntity<WorkspaceUserView> register(@RequestBody RegisterUserRequest request) {
        if ((request.name() == null || request.name().isBlank())
                && (request.email() == null || request.email().isBlank())) {
            return ResponseEntity.badRequest().build();
        }
        StoredContact stored = contactRoleService.register(request.name(), request.email());
        return ResponseEntity.ok(toView(stored, ""));
    }

    @GetMapping("/api/users/search")
    public ResponseEntity<List<WorkspaceUserView>> search(
            @RequestParam(name = "q", defaultValue = "") String query) {
        return ResponseEntity.ok(
                contactRoleService.search(query).stream().map(c -> toView(c, "")).toList()
        );
    }

    @GetMapping("/api/users")
    public ResponseEntity<List<WorkspaceUserView>> listActive() {
        return ResponseEntity.ok(
                contactRoleService.listAll().stream().map(c -> toView(c, "")).toList()
        );
    }

    @GetMapping("/api/contacts")
    public ResponseEntity<List<WorkspaceUserView>> listContactsWithRoles(
            @RequestParam(name = "owner", defaultValue = "") String ownerEmail) {
        List<WorkspaceUserView> out = new ArrayList<>();
        for (StoredContact c : contactRoleService.listAll()) {
            String role = contactRoleService.getAssignedRole(ownerEmail, c.email());
            out.add(toView(c, role.isBlank() ? "Auto" : role));
        }
        return ResponseEntity.ok(out);
    }

    @PostMapping("/api/contacts/role")
    public ResponseEntity<ContactRoleAssignment> assignRole(@RequestBody AssignRoleRequest req) {
        return ResponseEntity.ok(contactRoleService.assignRole(
                req.ownerEmail(), req.contactEmail(), req.contactName(), req.role()));
    }

    private WorkspaceUserView toView(StoredContact u, String assignedRole) {
        UserAvailabilityService.AvailabilityState state = availabilityService.getState();
        return new WorkspaceUserView(
                u.name(),
                u.email(),
                state.mode().name(),
                state.statusNote(),
                u.lastSeenAt(),
                assignedRole
        );
    }
}
