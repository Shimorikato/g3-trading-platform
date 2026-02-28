package com.cmt.trading.marketdata.observability;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * G3-M6 — Dead-letter handler for malformed quote files / events.
 *
 * Bad records are stored in memory (bounded queue) for diagnostics and
 * can be retrieved via the observability API.
 */
@Component
public class DeadLetterHandler {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterHandler.class);
    private static final int MAX_SIZE = 1000;

    public record DeadLetter(String source, String payload, String reason, Instant timestamp) {}

    private final Queue<DeadLetter> queue = new ConcurrentLinkedQueue<>();
    private final MarketDataMetrics metrics;

    public DeadLetterHandler(MarketDataMetrics metrics) {
        this.metrics = metrics;
    }

    public void record(String source, String payload, String reason) {
        log.error("DEAD LETTER [{}] reason={} payload={}", source, reason, payload);
        metrics.recordDroppedEvent(reason);

        if (queue.size() >= MAX_SIZE) queue.poll(); // evict oldest
        queue.add(new DeadLetter(source, payload, reason, Instant.now()));
    }

    public Queue<DeadLetter> getAll() {
        return queue;
    }

    public int size() {
        return queue.size();
    }
}
