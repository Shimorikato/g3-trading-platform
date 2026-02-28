package com.cmt.trading.pricing.blackscholes;

import java.math.BigDecimal;

/**
 * Full output from the Black–Scholes pricer — price + all first-order Greeks.
 */
public record BlackScholesResult(
        BigDecimal price,
        BigDecimal delta,
        BigDecimal gamma,
        BigDecimal theta,
        BigDecimal vega,
        BigDecimal rho
) {}
