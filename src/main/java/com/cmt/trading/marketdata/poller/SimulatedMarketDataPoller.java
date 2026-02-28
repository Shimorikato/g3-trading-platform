package com.cmt.trading.marketdata.poller;

import com.cmt.trading.common.event.EventBus;
import com.cmt.trading.common.event.MarketDataUpdatedEvent;
import com.cmt.trading.marketdata.observability.MarketDataMetrics;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * G3-M1 (alt) — Simulated Live Market-Data Feed.
 *
 * Generates realistic random-walk price ticks every 2 seconds.
 * Seeds from well-known equity prices, then applies Gaussian noise
 * each tick so the UI always shows dynamic, updating data.
 *
 * Activate with: {@code marketdata.source=simulated} (this is the default).
 */
@Service
@ConditionalOnProperty(name = "marketdata.source", havingValue = "simulated", matchIfMissing = true)
public class SimulatedMarketDataPoller {

    private static final Logger log = LoggerFactory.getLogger(SimulatedMarketDataPoller.class);

    private final EventBus eventBus;
    private final MarketDataMetrics metrics;
    private final Random random = new Random();

    /** Current simulated prices: symbol → [bid, offer, last, close]. */
    private final Map<String, BigDecimal[]> prices = new ConcurrentHashMap<>();

    /** Seed data: opening prices for each symbol. */
    private static final Map<String, double[]> SEEDS = Map.of(
            "AAPL",  new double[]{182.50, 182.55, 182.52, 181.90},
            "MSFT",  new double[]{415.20, 415.30, 415.25, 414.80},
            "GOOGL", new double[]{141.10, 141.20, 141.15, 140.90},
            "AMZN",  new double[]{178.30, 178.40, 178.35, 177.95},
            "TSLA",  new double[]{242.80, 243.00, 242.90, 241.50},
            "NFLX",  new double[]{620.10, 620.40, 620.25, 619.50},
            "META",  new double[]{485.60, 485.80, 485.70, 484.90},
            "NVDA",  new double[]{790.00, 790.50, 790.25, 788.40}
    );

    /** Per-symbol volatility (σ per tick) — higher for meme/volatile stocks. */
    private static final Map<String, Double> TICK_VOL = Map.of(
            "AAPL", 0.08, "MSFT", 0.12, "GOOGL", 0.07,
            "AMZN", 0.10, "TSLA", 0.25, "NFLX", 0.15,
            "META", 0.13, "NVDA", 0.20
    );

    private boolean firstTick = true;

    public SimulatedMarketDataPoller(EventBus eventBus, MarketDataMetrics metrics) {
        this.eventBus = eventBus;
        this.metrics = metrics;
    }

    @PostConstruct
    void init() {
        SEEDS.forEach((symbol, seed) -> prices.put(symbol, new BigDecimal[]{
                bd(seed[0]), bd(seed[1]), bd(seed[2]), bd(seed[3])
        }));
        log.info("Simulated market-data feed ready — {} symbols, ticking every 2 s", prices.size());
    }

    // ---------------------------------------------------------------- tick
    @Scheduled(fixedDelayString = "${marketdata.simulated.interval-ms:2000}")
    void tick() {
        long start = System.nanoTime();
        int updated = 0;

        for (var entry : prices.entrySet()) {
            String symbol = entry.getKey();
            BigDecimal[] p = entry.getValue(); // [bid, offer, last, close]

            double vol = TICK_VOL.getOrDefault(symbol, 0.10);
            double noise = random.nextGaussian() * vol;

            // Random walk on the last price
            BigDecimal lastPrice = p[2].add(bd(noise)).max(bd(0.01));

            // Derive bid/offer with realistic spread (≈0.02% – 0.05%)
            BigDecimal spread = lastPrice.multiply(bd(0.0003 + random.nextDouble() * 0.0002))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal halfSpread = spread.divide(bd(2), 2, RoundingMode.HALF_UP)
                    .max(bd(0.01));

            BigDecimal bid   = lastPrice.subtract(halfSpread).setScale(2, RoundingMode.HALF_UP);
            BigDecimal offer  = lastPrice.add(halfSpread).setScale(2, RoundingMode.HALF_UP);
            lastPrice = lastPrice.setScale(2, RoundingMode.HALF_UP);

            // Close stays fixed (previous day's close)
            p[0] = bid;
            p[1] = offer;
            p[2] = lastPrice;

            eventBus.publish(new MarketDataUpdatedEvent(
                    symbol, bid, offer, lastPrice, p[3], !firstTick));
            updated++;
        }

        firstTick = false;
        long elapsed = System.nanoTime() - start;
        metrics.recordPollDuration(elapsed);
        metrics.recordPollResult(prices.size(), updated, 0);
        log.debug("Simulated tick — {} symbols updated in {} µs",
                updated, elapsed / 1_000);
    }

    // ------------------------------------------------------------- helper
    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
