package com.example.aqi;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class AqiController {
    private final AqiService service;
    public AqiController(AqiService service) { this.service = service; }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "UP", "application", "Hyperlocal AQI"); }

    @GetMapping("/stations")
    public List<Station> stations() { return service.getStations(); }

    @GetMapping("/stations/{id}")
    public ResponseEntity<?> station(@PathVariable String id) {
        return service.getStation(id).<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Station not found: " + id)));
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() { return service.getSummary(); }

    @PostMapping("/calculate")
    public ResponseEntity<?> calculate(@RequestBody Map<String, Double> values) {
        try {
            return ResponseEntity.ok(service.calculateReading(values));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/readings")
    public ResponseEntity<?> receiveReading(@RequestBody Map<String, Object> payload) {
        try {
            Map<String, Double> values = new HashMap<>();
            for (String key : List.of("pm25","pm10","no2","so2","co","o3")) {
                Object value = payload.get(key);
                if (value instanceof Number number) values.put(key, number.doubleValue());
            }
            Map<String, Object> result = new LinkedHashMap<>(service.calculateReading(values));
            result.put("stationId", payload.getOrDefault("stationId", "unknown"));
            result.put("message", "Reading received and calculated. Configure persistent storage for production.");
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }
}
