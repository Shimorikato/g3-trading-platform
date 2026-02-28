package com.cmt.trading.pricing.blackscholes;

import java.math.BigDecimal;

/**
 * Inputs for the Black–Scholes pricing model.
 */
public record BlackScholesInput(
        /** Current underlying price (S) */
        BigDecimal spotPrice,
        /** Strike price (K) */
        BigDecimal strikePrice,
        /** Time to expiry in years (T) */
        double timeToExpiry,
        /** Risk-free interest rate (r), e.g. 0.05 for 5 % */
        double riskFreeRate,
        /** Annualised volatility (σ), e.g. 0.20 for 20 % */
        double volatility,
        /** true = CALL, false = PUT */
        boolean isCall
) {}
