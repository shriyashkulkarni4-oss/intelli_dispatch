package com.intellidispatch.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Loads key-value configuration from OS environment variables and local {@code .env} files
 * without requiring external dependencies.
 */
@Component
public class DotEnvLoader {

    private static final Logger log = LoggerFactory.getLogger(DotEnvLoader.class);

    private final Map<String, String> fileValues = new ConcurrentHashMap<>();
    private final Map<String, String> runtimeOverrides = new ConcurrentHashMap<>();

    public DotEnvLoader() {
        reload();
    }

    public final void reload() {
        fileValues.clear();
        List<Path> candidates = List.of(
                Path.of(".env"),
                Path.of("..", ".env"),
                Path.of("DAA_CP-main", ".env")
        );
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                loadFile(candidate);
                log.info("Loaded .env configuration from {}", candidate.toAbsolutePath().normalize());
                break;
            }
        }
    }

    private void loadFile(Path path) {
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                if ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
                fileValues.put(key, value);
            }
        } catch (IOException ex) {
            log.warn("Could not read .env file at {}: {}", path, ex.getMessage());
        }
    }

    public String get(String key) {
        return get(key, "");
    }

    public String get(String key, String defaultValue) {
        String override = runtimeOverrides.get(key);
        if (override != null && !override.isBlank()) {
            return override.trim();
        }
        String env = System.getenv(key);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String fileVal = fileValues.get(key);
        if (fileVal != null && !fileVal.isBlank()) {
            return fileVal.trim();
        }
        return defaultValue;
    }

    public void setRuntime(String key, String value) {
        if (key == null || key.isBlank()) {
            return;
        }
        if (value == null || value.isBlank()) {
            runtimeOverrides.remove(key);
        } else {
            runtimeOverrides.put(key, value.trim());
        }
    }
}
