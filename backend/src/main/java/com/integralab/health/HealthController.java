package com.integralab.health;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.HashMap;
import javax.sql.DataSource;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    private final DataSource dataSource;
    public HealthController(DataSource dataSource) { this.dataSource = dataSource; }

    @GetMapping
    public ResponseEntity<Map<String, String>> healthCheck() {
        try (var connection = dataSource.getConnection()) {
            if (!connection.isValid(2)) return unavailable();
            return ResponseEntity.ok(Map.of("status", "UP", "database", "UP", "application", "IntegraLab", "message", "Service ready"));
        } catch (java.sql.SQLException error) { return unavailable(); }
    }
    @GetMapping("/live")
    public Map<String, String> liveness() { return Map.of("status", "UP", "application", "IntegraLab"); }
    private ResponseEntity<Map<String, String>> unavailable() {
        return ResponseEntity.status(503).body(Map.of("status", "DOWN", "database", "DOWN", "application", "IntegraLab", "message", "Service temporarily unavailable"));
    }
}
