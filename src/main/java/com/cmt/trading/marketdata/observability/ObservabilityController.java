package com.cmt.trading.marketdata.observability;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * G3-M6 — Observability REST API.
 *
 * Provides human-readable health/status endpoints complementary to
 * the Prometheus endpoint at /actuator/prometheus.
 */
@RestController
@RequestMapping("/api/v1/observability")
public class ObservabilityController {

    private final MeterRegistry registry;

    public ObservabilityController(MeterRegistry registry) {
        this.registry = registry;
    }

    /**
     * GET /api/v1/observability/metrics — summary of key metrics.
     */
    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> metrics() {
        Map<String, Object> m = new LinkedHashMap<>();

        m.put("marketdata.poll.duration.mean_ms", timerMean("marketdata.poll.duration"));
        m.put("marketdata.poll.duration.max_ms", timerMax("marketdata.poll.duration"));
        m.put("marketdata.events.dropped", counterValue("marketdata.events.dropped"));
        m.put("pricing.compute.time.mean_ms", timerMean("pricing.compute.time"));
        m.put("pricing.compute.time.max_ms", timerMax("pricing.compute.time"));
        m.put("pricing.compute.count", counterValue("pricing.compute.count"));

        return ResponseEntity.ok(m);
    }

    private double timerMean(String name) {
        var timer = registry.find(name).timer();
        return timer != null ? timer.mean(java.util.concurrent.TimeUnit.MILLISECONDS) : 0;
    }

    private double timerMax(String name) {
        var timer = registry.find(name).timer();
        return timer != null ? timer.max(java.util.concurrent.TimeUnit.MILLISECONDS) : 0;
    }

    private double counterValue(String name) {
        var counter = registry.find(name).counter();
        return counter != null ? counter.count() : 0;
    }
}
