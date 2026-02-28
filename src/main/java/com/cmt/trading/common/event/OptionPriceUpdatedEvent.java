package com.cmt.trading.common.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published when the Black–Scholes engine recomputes an option fair value (G3-M4 → WebSocket).
 */
public record OptionPriceUpdatedEvent(
        String optionSymbol,
        String underlyingSymbol,
        BigDecimal fairPrice,
        BigDecimal delta,
        BigDecimal gamma,
        BigDecimal theta,
        BigDecimal vega,
        BigDecimal rho,
        Instant timestamp
) implements DomainEvent {

    public OptionPriceUpdatedEvent(String optionSymbol, String underlyingSymbol,
                                    BigDecimal fairPrice, BigDecimal delta,
                                    BigDecimal gamma, BigDecimal theta,
                                    BigDecimal vega, BigDecimal rho) {
        this(optionSymbol, underlyingSymbol, fairPrice, delta, gamma, theta, vega, rho, Instant.now());
    }
}
