package com.cmt.trading.pricing.tradedriven;

import com.cmt.trading.common.event.EventBus;
import com.cmt.trading.common.event.OptionPriceUpdatedEvent;
import com.cmt.trading.common.event.TradeExecutedEvent;
import com.cmt.trading.marketdata.store.MarketDataStore;
import com.cmt.trading.marketdata.store.MarketDataWebSocketHandler;
import com.cmt.trading.marketdata.observability.MarketDataMetrics;
import com.cmt.trading.pricing.blackscholes.BlackScholesEngine;
import com.cmt.trading.pricing.blackscholes.BlackScholesInput;
import com.cmt.trading.pricing.blackscholes.BlackScholesResult;
import com.cmt.trading.refdata.service.ReferenceDataService;
import com.cmt.trading.refdata.entity.SecurityMaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * G3-M4 — Trade-driven Pricing Updates.
 *
 * Consumes {@link TradeExecutedEvent} (from the matching engine / MiniFIX adapter),
 * recomputes fair option prices via Black–Scholes, and publishes
 * {@link OptionPriceUpdatedEvent} over WebSocket.
 *
 * <h3>Throttle / Aggregate</h3>
 * Rather than recomputing on every single trade, we buffer the latest
 * trade price per underlying symbol and flush at a configurable interval
 * (default 100 ms).  This prevents UI churn when trade rates are high.
 */
@Service
public class TradeDrivenPricingService {

    private static final Logger log = LoggerFactory.getLogger(TradeDrivenPricingService.class);

    private final BlackScholesEngine bsEngine;
    private final ReferenceDataService refDataService;
    private final MarketDataStore marketDataStore;
    private final MarketDataWebSocketHandler wsHandler;
    private final EventBus eventBus;
    private final MarketDataMetrics metrics;

    @Value("${pricing.default-risk-free-rate:0.05}")
    private double defaultRiskFreeRate;

    @Value("${pricing.default-volatility:0.20}")
    private double defaultVolatility;

    /** Pending trade prices buffered for throttled re-pricing. */
    private final Map<String, BigDecimal> pendingTradePrices = new ConcurrentHashMap<>();

    public TradeDrivenPricingService(BlackScholesEngine bsEngine,
                                      ReferenceDataService refDataService,
                                      MarketDataStore marketDataStore,
                                      MarketDataWebSocketHandler wsHandler,
                                      EventBus eventBus,
                                      MarketDataMetrics metrics) {
        this.bsEngine = bsEngine;
        this.refDataService = refDataService;
        this.marketDataStore = marketDataStore;
        this.wsHandler = wsHandler;
        this.eventBus = eventBus;
        this.metrics = metrics;
    }

    // ------------------------------------------------- event listener
    /**
     * Buffer the trade price; actual re-pricing happens on the flush tick.
     */
    @EventListener
    public void onTradeExecuted(TradeExecutedEvent event) {
        pendingTradePrices.put(event.symbol(), event.price());
        log.debug("Buffered trade price for {}: {}", event.symbol(), event.price());
    }

    // -------------------------------------------------------- flush tick
    /**
     * Flush buffered trade prices and recompute options.
     * Runs every 100 ms by default (configurable).
     */
    @Scheduled(fixedDelayString = "${pricing.throttle-ms:100}")
    public void flushAndReprice() {
        if (pendingTradePrices.isEmpty()) return;

        // Drain the buffer atomically
        Map<String, BigDecimal> snapshot = new ConcurrentHashMap<>(pendingTradePrices);
        pendingTradePrices.keySet().removeAll(snapshot.keySet());

        for (var entry : snapshot.entrySet()) {
            String symbol = entry.getKey();
            BigDecimal tradePrice = entry.getValue();
            repriceOptionsForUnderlying(symbol, tradePrice);
        }
    }

    // ---------------------------------------------------- repricing logic
    private void repriceOptionsForUnderlying(String underlyingSymbol, BigDecimal spotPrice) {
        // Look up all option contracts linked to this underlying
        var options = refDataService.getOptionsByUnderlying(underlyingSymbol);

        if (options.isEmpty()) {
            log.debug("No option contracts found for underlying {}", underlyingSymbol);
            return;
        }

        for (SecurityMaster opt : options) {
            try {
                long start = System.nanoTime();

                double T = timeToExpiryYears(opt.getExpiryDate());
                if (T <= 0) continue; // expired

                double vol = opt.getImpliedVolatility() != null
                        ? opt.getImpliedVolatility() : defaultVolatility;
                double r = defaultRiskFreeRate;
                boolean isCall = "CALL".equalsIgnoreCase(opt.getOptionType());

                BlackScholesInput input = new BlackScholesInput(
                        spotPrice, opt.getStrikePrice(), T, r, vol, isCall);
                BlackScholesResult result = bsEngine.price(input);

                OptionPriceUpdatedEvent event = new OptionPriceUpdatedEvent(
                        opt.getSymbol(), underlyingSymbol,
                        result.price(), result.delta(), result.gamma(),
                        result.theta(), result.vega(), result.rho());

                // Publish on Spring event bus + WebSocket
                eventBus.publish(event);
                wsHandler.broadcastOptionPrice(event);

                long elapsed = System.nanoTime() - start;
                metrics.recordPricingComputeTime(elapsed);

                log.debug("Repriced {} → fairPrice={}", opt.getSymbol(), result.price());

            } catch (Exception ex) {
                log.error("Error repricing option {} for underlying {}: {}",
                        opt.getSymbol(), underlyingSymbol, ex.getMessage());
                metrics.recordDroppedEvent("pricing_error");
            }
        }
    }

    private double timeToExpiryYears(LocalDate expiry) {
        if (expiry == null) return 0;
        long days = ChronoUnit.DAYS.between(LocalDate.now(), expiry);
        return days / 365.0;
    }
}
