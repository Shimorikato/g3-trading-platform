package com.cmt.trading.common.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable snapshot of a single-symbol market-data quote.
 */
public record Quote(
        String symbol,
        BigDecimal bid,
        BigDecimal offer,
        BigDecimal last,
        BigDecimal close,
        Instant updatedAt
) {
    public Quote(String symbol, BigDecimal bid, BigDecimal offer,
                 BigDecimal last, BigDecimal close) {
        this(symbol, bid, offer, last, close, Instant.now());
    }
}
