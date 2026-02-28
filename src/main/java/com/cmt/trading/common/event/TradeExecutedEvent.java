package com.cmt.trading.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published when the matching engine executes a trade (consumed by G3-M4).
 * In a full system this originates from Group 2; here it is a placeholder.
 */
public record TradeExecutedEvent(
        String tradeId,
        String symbol,
        BigDecimal price,
        long quantity,
        String side,          // BUY / SELL
        Instant timestamp
) implements DomainEvent {

    public TradeExecutedEvent(String tradeId, String symbol, BigDecimal price,
                               long quantity, String side) {
        this(tradeId, symbol, price, quantity, side, Instant.now());
    }
}
