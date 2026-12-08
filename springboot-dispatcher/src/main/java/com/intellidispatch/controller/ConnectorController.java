package com.intellidispatch.controller;

import com.intellidispatch.connector.ConnectorManager;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes safe operational status for all platform source connectors (no secrets).
 */
@RestController
@RequestMapping("/api/connectors")
public class ConnectorController {

    private final ConnectorManager connectorManager;

    public ConnectorController(ConnectorManager connectorManager) {
        this.connectorManager = connectorManager;
    }

    @GetMapping("/status")
    public ResponseEntity<List<ConnectorManager.ConnectorStatusView>> status() {
        return ResponseEntity.ok(connectorManager.getStatuses());
    }
}
