package com.cmt.trading.marketdata.poller;

import com.cmt.trading.common.event.EventBus;
import com.cmt.trading.common.event.MarketDataUpdatedEvent;
import com.cmt.trading.common.model.Quote;
import com.cmt.trading.marketdata.observability.MarketDataMetrics;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * G3-M1 (alt) — Live Internet Market-Data Poller.
 *
 * Fetches real-time stock quotes from the <b>Finnhub</b> free REST API.
 * Each symbol is polled individually; the free tier allows 60 calls / minute.
 *
 * <p>To use:
 * <ol>
 *   <li>Get a free API key at <a href="https://finnhub.io/register">finnhub.io/register</a></li>
 *   <li>Set {@code marketdata.source=live} and {@code marketdata.api.key=YOUR_KEY}
 *       in application.properties</li>
 * </ol>
 *
 * Finnhub /quote response shape:
 * <pre>
 * { "c": 182.52, "d": 0.62, "dp": 0.34, "h": 183.12, "l": 181.81,
 *   "o": 182.15, "pc": 181.90, "t": 1709078400 }
 * </pre>
 */
@Service
@ConditionalOnProperty(name = "marketdata.source", havingValue = "live")
public class LiveApiMarketDataPoller {

    private static final Logger log = LoggerFactory.getLogger(LiveApiMarketDataPoller.class);
    private static final String FINNHUB_QUOTE_URL = "https://finnhub.io/api/v1/quote?symbol={symbol}&token={token}";

    private final EventBus eventBus;
    private final MarketDataMetrics metrics;
    private final ObjectMapper mapper;
    private RestTemplate restTemplate;

    @Value("${marketdata.api.key:}")
    private String apiKey;

    @Value("${marketdata.api.symbols:AAPL,MSFT,GOOGL,AMZN,TSLA}")
    private String symbolsConfig;

    /** Previous snapshot for delta detection (same as file poller). */
    private final Map<String, Quote> previousSnapshot = new ConcurrentHashMap<>();

    private boolean firstPoll = true;

    public LiveApiMarketDataPoller(EventBus eventBus, MarketDataMetrics metrics, ObjectMapper mapper) {
        this.eventBus = eventBus;
        this.metrics = metrics;
        this.mapper = mapper;
    }

    @PostConstruct
    void init() {
        this.restTemplate = new RestTemplate();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("╔══════════════════════════════════════════════════════════╗");
            log.warn("║  marketdata.api.key is EMPTY — live feed won't work!    ║");
            log.warn("║  Get a free key at https://finnhub.io/register          ║");
            log.warn("╚══════════════════════════════════════════════════════════╝");
        } else {
            String[] syms = symbolsConfig.split(",");
            log.info("Live market-data feed via Finnhub — {} symbols, interval {}ms",
                    syms.length, "${marketdata.api.interval-ms:5000}");
        }
    }

    // ---------------------------------------------------------------- poll
    @Scheduled(fixedDelayString = "${marketdata.api.interval-ms:5000}")
    void poll() {
        if (apiKey == null || apiKey.isBlank()) return;

        String[] symbols = symbolsConfig.split(",");
        long start = System.nanoTime();
        int total = symbols.length, updated = 0, failed = 0;

        for (String symbol : symbols) {
            symbol = symbol.trim().toUpperCase();
            try {
                Quote q = fetchQuote(symbol);
                if (q == null) { failed++; continue; }

                Quote prev = previousSnapshot.get(symbol);
                if (firstPoll || !q.equals(prev)) {
                    previousSnapshot.put(symbol, q);
                    eventBus.publish(new MarketDataUpdatedEvent(
                            q.symbol(), q.bid(), q.offer(),
                            q.last(), q.close(), !firstPoll));
                    updated++;
                }
            } catch (Exception ex) {
                failed++;
                log.warn("Finnhub fetch failed for {}: {}", symbol, ex.getMessage());
                metrics.recordDroppedEvent("api_fetch_error");
            }
        }

        firstPoll = false;
        long elapsed = System.nanoTime() - start;
        metrics.recordPollDuration(elapsed);
        metrics.recordPollResult(total, updated, failed);
        log.debug("Live poll — fetched={}, updated={}, failed={}, latency={}ms",
                total, updated, failed, elapsed / 1_000_000);
    }

    // ------------------------------------------------------------- fetch
    private Quote fetchQuote(String symbol) {
        try {
            ResponseEntity<String> resp = restTemplate.getForEntity(
                    FINNHUB_QUOTE_URL, String.class, symbol, apiKey);

            if (resp.getStatusCode() != HttpStatus.OK || resp.getBody() == null) {
                log.warn("Finnhub returned {} for {}", resp.getStatusCode(), symbol);
                return null;
            }

            JsonNode root = mapper.readTree(resp.getBody());

            BigDecimal current = bd(root, "c");  // current price (≈ last)
            BigDecimal prevClose = bd(root, "pc"); // previous close
            BigDecimal high = bd(root, "h");
            BigDecimal low = bd(root, "l");

            if (current.signum() == 0) {
                // Finnhub returns all-zero when market is closed or symbol invalid
                log.debug("Finnhub returned zero quote for {} (market closed?)", symbol);
                return null;
            }

            // Derive bid/offer: Finnhub free tier doesn't give Level-2 book data.
            // Approximate with a realistic spread (≈0.02 – 0.05%).
            BigDecimal spread = current.multiply(BigDecimal.valueOf(0.0003))
                    .setScale(2, RoundingMode.HALF_UP)
                    .max(BigDecimal.valueOf(0.01));
            BigDecimal halfSpread = spread.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            BigDecimal bid   = current.subtract(halfSpread);
            BigDecimal offer  = current.add(halfSpread);

            return new Quote(symbol, bid, offer, current, prevClose);

        } catch (Exception ex) {
            log.warn("Error parsing Finnhub response for {}: {}", symbol, ex.getMessage());
            return null;
        }
    }

    // ----------------------------------------------------------- helper
    private static BigDecimal bd(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) return BigDecimal.ZERO;
        return BigDecimal.valueOf(node.doubleValue()).setScale(2, RoundingMode.HALF_UP);
    }
}
