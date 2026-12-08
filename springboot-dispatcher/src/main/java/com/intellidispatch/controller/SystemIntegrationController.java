package com.intellidispatch.controller;

import com.intellidispatch.service.AiMessageAnalyzerService;
import com.intellidispatch.service.DotEnvLoader;
import com.intellidispatch.service.FirebaseSyncService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes safe status and runtime configuration for {@code .env} AI rating and Firebase persistence.
 */
@RestController
@RequestMapping("/api/system/integrations")
public class SystemIntegrationController {

    public record IntegrationsUpdateRequest(
            String aiProvider,
            String aiApiKey,
            String aiModel,
            String firebaseDatabaseUrl,
            String firebaseAuthToken
    ) {
    }

    private final DotEnvLoader env;
    private final AiMessageAnalyzerService aiService;
    private final FirebaseSyncService firebaseSyncService;

    public SystemIntegrationController(
            DotEnvLoader env,
            AiMessageAnalyzerService aiService,
            FirebaseSyncService firebaseSyncService) {
        this.env = env;
        this.aiService = aiService;
        this.firebaseSyncService = firebaseSyncService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "aiConfigured", aiService.isConfigured(),
                "aiProvider", aiService.activeProvider(),
                "aiModel", aiService.activeModel(),
                "firebaseConfigured", firebaseSyncService.isConfigured(),
                "firebaseHost", firebaseSyncService.databaseHost()
        ));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> updateRuntime(@RequestBody IntegrationsUpdateRequest req) {
        if (req.aiProvider() != null) {
            env.setRuntime("AI_PROVIDER", req.aiProvider());
        }
        if (req.aiApiKey() != null && !req.aiApiKey().isBlank()) {
            env.setRuntime("AI_API_KEY", req.aiApiKey());
        }
        if (req.aiModel() != null) {
            env.setRuntime("AI_MODEL", req.aiModel());
        }
        if (req.firebaseDatabaseUrl() != null && !req.firebaseDatabaseUrl().isBlank()) {
            env.setRuntime("FIREBASE_DATABASE_URL", req.firebaseDatabaseUrl());
        }
        if (req.firebaseAuthToken() != null) {
            env.setRuntime("FIREBASE_AUTH_TOKEN", req.firebaseAuthToken());
        }
        return status();
    }
}
