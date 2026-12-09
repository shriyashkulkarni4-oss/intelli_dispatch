package com.intellidispatch.controller;

import com.intellidispatch.service.UserAvailabilityService;
import com.intellidispatch.service.UserAvailabilityService.AvailabilityMode;
import com.intellidispatch.service.UserAvailabilityService.AvailabilityState;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints to inspect and update recipient availability, VIP sender rules, and platform weightages.
 */
@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    public record AvailabilityUpdateRequest(
            String owner,
            AvailabilityMode mode,
            String statusNote,
            Integer busyThreshold,
            Integer focusThreshold,
            Integer dndThreshold,
            List<String> vipSenders,
            Map<String, Double> platformWeights
    ) {
    }

    private final UserAvailabilityService availabilityService;

    public AvailabilityController(UserAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping
    public ResponseEntity<AvailabilityState> getAvailability(
            @RequestParam(name = "owner", required = false) String owner) {
        return ResponseEntity.ok(availabilityService.getState(owner));
    }

    @PostMapping
    public ResponseEntity<AvailabilityState> updateAvailability(
            @RequestParam(name = "owner", required = false) String ownerParam,
            @RequestBody AvailabilityUpdateRequest request) {
        String effectiveOwner = (ownerParam != null && !ownerParam.isBlank()) ? ownerParam : request.owner();
        AvailabilityState updated = availabilityService.updateState(
                effectiveOwner,
                request.mode(),
                request.statusNote(),
                request.busyThreshold(),
                request.focusThreshold(),
                request.dndThreshold(),
                request.vipSenders(),
                request.platformWeights()
        );
        return ResponseEntity.ok(updated);
    }
}
