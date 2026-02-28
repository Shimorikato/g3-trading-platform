package com.cmt.trading.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published when a market-data quote is created or updated (G3-M1 → G3-M2/M3/M4).
 */
public record MarketDataUpdatedEvent(
        String symbol,
        BigDecimal bid,
        BigDecimal offer,
        BigDecimal last,
        BigDecimal close,
        boolean isDelta,
        Instant timestamp
) implements DomainEvent {

    public MarketDataUpdatedEvent(String symbol, BigDecimal bid, BigDecimal offer,
                                   BigDecimal last, BigDecimal close, boolean isDelta) {
        this(symbol, bid, offer, last, close, isDelta, Instant.now());
    }
}
