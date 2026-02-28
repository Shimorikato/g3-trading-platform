package com.cmt.trading.marketdata.poller;

import com.cmt.trading.common.event.EventBus;
import com.cmt.trading.common.event.MarketDataUpdatedEvent;
import com.cmt.trading.common.model.Quote;
import com.cmt.trading.marketdata.observability.MarketDataMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * G3-M1 — Market Data File Poller.
 *
 * Reads a flat CSV file at a configurable polling interval.
 * On first read it does a full refresh; subsequent reads perform
 * <b>delta / incremental</b> processing — only changed rows are
 * emitted as {@link MarketDataUpdatedEvent}.
 *
 * Expected CSV format (no header):
 *   SYMBOL,BID,OFFER,LAST,CLOSE
 *
 * Example:
 *   AAPL,182.50,182.55,182.52,181.90
 *
 * Activate with: {@code marketdata.source=file}
 */
@Service
@ConditionalOnProperty(name = "marketdata.source", havingValue = "file")
public class MarketDataFilePoller {

    private static final Logger log = LoggerFactory.getLogger(MarketDataFilePoller.class);

    private final EventBus eventBus;
    private final MarketDataMetrics metrics;

    @Value("${marketdata.poller.file-path:data/market-data.csv}")
    private String filePath;

    /** Tracks last-known state per symbol for delta detection. */
    private final Map<String, Quote> previousSnapshot = new ConcurrentHashMap<>();

    /** Timestamp of the last successful file read — used to skip unchanged files. */
    private Instant lastModifiedSeen = Instant.EPOCH;

    public MarketDataFilePoller(EventBus eventBus, MarketDataMetrics metrics) {
        this.eventBus = eventBus;
        this.metrics = metrics;
    }

    // ------------------------------------------------------------------ poll
    /**
     * Scheduled poll — interval is configurable via
     * {@code marketdata.poller.interval-ms} (default 5 000 ms).
     */
    @Scheduled(fixedDelayString = "${marketdata.poller.interval-ms:5000}")
    public void poll() {
        Path path = Paths.get(filePath);

        if (!Files.exists(path)) {
            log.warn("Market-data file not found: {}", filePath);
            metrics.recordDroppedEvent("file_not_found");
            return;
        }

        try {
            Instant fileModified = Files.getLastModifiedTime(path).toInstant();
            if (!fileModified.isAfter(lastModifiedSeen)) {
                log.debug("File unchanged since {}; skipping.", lastModifiedSeen);
                return;
            }
            lastModifiedSeen = fileModified;

            long start = System.nanoTime();
            processFile(path);
            long elapsed = System.nanoTime() - start;
            metrics.recordPollDuration(elapsed);

        } catch (IOException ex) {
            log.error("Error reading market-data file: {}", ex.getMessage(), ex);
            metrics.recordDroppedEvent("io_error");
        }
    }

    // -------------------------------------------------------------- process
    private void processFile(Path path) throws IOException {
        boolean isFirstLoad = previousSnapshot.isEmpty();
        int total = 0, updated = 0, invalid = 0;

        for (String line : Files.readAllLines(path)) {
            total++;
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            Quote quote = parseLine(line);
            if (quote == null) {
                invalid++;
                metrics.recordDroppedEvent("malformed_line");
                continue;
            }

            Quote prev = previousSnapshot.get(quote.symbol());

            // Delta: emit only when quote differs from previous snapshot
            if (isFirstLoad || !quote.equals(prev)) {
                previousSnapshot.put(quote.symbol(), quote);
                eventBus.publish(new MarketDataUpdatedEvent(
                        quote.symbol(), quote.bid(), quote.offer(),
                        quote.last(), quote.close(), !isFirstLoad));
                updated++;
            }
        }

        metrics.recordPollResult(total, updated, invalid);
        log.info("Poll complete — total={}, updated(delta)={}, invalid={}", total, updated, invalid);
    }

    // ---------------------------------------------------------------- parse
    /**
     * Parses a single CSV line into a {@link Quote}, returning {@code null}
     * on validation failure.
     */
    Quote parseLine(String line) {
        try {
            String[] parts = line.split(",");
            if (parts.length < 5) {
                log.warn("Malformed line (expected 5 fields): {}", line);
                return null;
            }

            String symbol = parts[0].trim().toUpperCase();
            BigDecimal bid   = new BigDecimal(parts[1].trim());
            BigDecimal offer = new BigDecimal(parts[2].trim());
            BigDecimal last  = new BigDecimal(parts[3].trim());
            BigDecimal close = new BigDecimal(parts[4].trim());

            // --- data-quality validations ---
            if (symbol.isEmpty()) {
                log.warn("Empty symbol in line: {}", line);
                return null;
            }
            if (bid.signum() < 0 || offer.signum() < 0 || last.signum() < 0 || close.signum() < 0) {
                log.warn("Negative price in line: {}", line);
                return null;
            }
            if (bid.compareTo(offer) > 0) {
                log.warn("Bid > Offer (crossed market) in line: {}", line);
                return null;
            }

            return new Quote(symbol, bid, offer, last, close);

        } catch (NumberFormatException ex) {
            log.warn("Number parse error in line [{}]: {}", line, ex.getMessage());
            return null;
        }
    }
}
