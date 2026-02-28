package com.cmt.trading.marketdata.observability;

import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * G3-M6 — Telemetry / Observability for Market Data + Pricing.
 *
 * Metrics exposed via Micrometer → Prometheus (or any configured registry):
 *
 * <ul>
 *   <li><b>marketdata.poll.duration</b> — time spent parsing the flat file</li>
 *   <li><b>marketdata.poll.total</b> — total lines processed per poll</li>
 *   <li><b>marketdata.poll.updated</b> — delta updates emitted per poll</li>
 *   <li><b>marketdata.poll.invalid</b> — rejected / malformed lines per poll</li>
 *   <li><b>marketdata.events.dropped</b> — dead-letter / dropped events by reason</li>
 *   <li><b>marketdata.update.frequency</b> — gauge of update rate (events/sec)</li>
 *   <li><b>pricing.compute.time</b> — Black–Scholes compute time per option</li>
 *   <li><b>pricing.compute.count</b> — total pricing computations</li>
 * </ul>
 */
@Component
public class MarketDataMetrics {

    private final MeterRegistry registry;

    // Counters
    private final Counter droppedEventsCounter;
    private final Counter pricingComputeCounter;

    // Timers
    private final Timer pollDurationTimer;
    private final Timer pricingComputeTimer;

    // Gauges
    private final AtomicLong updateRateGauge = new AtomicLong(0);
    private final AtomicLong lastPollTotal = new AtomicLong(0);
    private final AtomicLong lastPollUpdated = new AtomicLong(0);
    private final AtomicLong lastPollInvalid = new AtomicLong(0);

    public MarketDataMetrics(MeterRegistry registry) {
        this.registry = registry;

        this.droppedEventsCounter = Counter.builder("marketdata.events.dropped")
                .description("Dead-letter / dropped events")
                .register(registry);

        this.pricingComputeCounter = Counter.builder("pricing.compute.count")
                .description("Total pricing computations")
                .register(registry);

        this.pollDurationTimer = Timer.builder("marketdata.poll.duration")
                .description("Time spent parsing market-data file")
                .register(registry);

        this.pricingComputeTimer = Timer.builder("pricing.compute.time")
                .description("Black-Scholes compute time per option")
                .register(registry);

        Gauge.builder("marketdata.update.frequency", updateRateGauge, AtomicLong::doubleValue)
                .description("Market-data update rate gauge")
                .register(registry);

        Gauge.builder("marketdata.poll.total.last", lastPollTotal, AtomicLong::doubleValue)
                .description("Total lines in last poll")
                .register(registry);

        Gauge.builder("marketdata.poll.updated.last", lastPollUpdated, AtomicLong::doubleValue)
                .description("Delta updates in last poll")
                .register(registry);

        Gauge.builder("marketdata.poll.invalid.last", lastPollInvalid, AtomicLong::doubleValue)
                .description("Invalid lines in last poll")
                .register(registry);
    }

    // -------------------------------------------------------- recording

    public void recordPollDuration(long nanos) {
        pollDurationTimer.record(nanos, TimeUnit.NANOSECONDS);
    }

    public void recordPollResult(int total, int updated, int invalid) {
        lastPollTotal.set(total);
        lastPollUpdated.set(updated);
        lastPollInvalid.set(invalid);
        updateRateGauge.set(updated);
    }

    public void recordDroppedEvent(String reason) {
        droppedEventsCounter.increment();
        Counter.builder("marketdata.events.dropped.detail")
                .tag("reason", reason)
                .register(registry)
                .increment();
    }

    public void recordPricingComputeTime(long nanos) {
        pricingComputeTimer.record(nanos, TimeUnit.NANOSECONDS);
        pricingComputeCounter.increment();
    }
}
