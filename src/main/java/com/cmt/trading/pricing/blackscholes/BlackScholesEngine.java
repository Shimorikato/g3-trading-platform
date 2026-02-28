package com.cmt.trading.pricing.blackscholes;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * G3-M3 — Black–Scholes Options Pricing Engine.
 *
 * Computes the theoretical fair value and first-order Greeks for European
 * call / put options using the closed-form Black–Scholes–Merton formula.
 *
 * <h3>Numerical Stability</h3>
 * <ul>
 *   <li>Guards against zero / negative time-to-expiry</li>
 *   <li>Guards against zero / negative volatility</li>
 *   <li>Clamps d1/d2 to avoid overflow in CDF</li>
 *   <li>Prices below a small epsilon are floored to zero</li>
 * </ul>
 *
 * All monetary values are returned as {@link BigDecimal} with 8 decimal
 * digits of precision.
 */
@Service
public class BlackScholesEngine {

    private static final MathContext MC = new MathContext(16);
    private static final int SCALE = 8;
    private static final double EPSILON = 1e-12;
    private static final double D_CLAMP = 10.0;  // clamp d1/d2

    /**
     * Compute price + Greeks.
     *
     * @throws IllegalArgumentException if inputs are invalid
     */
    public BlackScholesResult price(BlackScholesInput in) {
        validate(in);

        double S   = in.spotPrice().doubleValue();
        double K   = in.strikePrice().doubleValue();
        double T   = in.timeToExpiry();
        double r   = in.riskFreeRate();
        double sig = in.volatility();

        // --- Handle near-expiry (intrinsic value only) ---
        if (T < EPSILON) {
            double intrinsic = in.isCall()
                    ? Math.max(S - K, 0)
                    : Math.max(K - S, 0);
            return new BlackScholesResult(
                    bd(intrinsic), bd(in.isCall() ? (S > K ? 1 : 0) : (S < K ? -1 : 0)),
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        double sqrtT = Math.sqrt(T);
        double sigSqrtT = sig * sqrtT;

        // d1, d2
        double d1 = (Math.log(S / K) + (r + 0.5 * sig * sig) * T) / sigSqrtT;
        double d2 = d1 - sigSqrtT;

        // Clamp to avoid overflow
        d1 = clamp(d1);
        d2 = clamp(d2);

        double Nd1  = cdf(d1);
        double Nd2  = cdf(d2);
        double Nmd1 = cdf(-d1);
        double Nmd2 = cdf(-d2);
        double nd1  = pdf(d1);

        double expRT = Math.exp(-r * T);

        // --- Price ---
        double price;
        if (in.isCall()) {
            price = S * Nd1 - K * expRT * Nd2;
        } else {
            price = K * expRT * Nmd2 - S * Nmd1;
        }
        price = Math.max(price, 0.0);

        // --- Greeks ---
        double delta;
        if (in.isCall()) {
            delta = Nd1;
        } else {
            delta = Nd1 - 1.0;
        }

        double gamma = nd1 / (S * sigSqrtT);

        double theta;
        if (in.isCall()) {
            theta = (-S * nd1 * sig / (2.0 * sqrtT))
                    - r * K * expRT * Nd2;
        } else {
            theta = (-S * nd1 * sig / (2.0 * sqrtT))
                    + r * K * expRT * Nmd2;
        }
        theta /= 365.0; // per calendar day

        double vega = S * nd1 * sqrtT / 100.0; // per 1 % vol move

        double rho;
        if (in.isCall()) {
            rho = K * T * expRT * Nd2 / 100.0; // per 1 % rate move
        } else {
            rho = -K * T * expRT * Nmd2 / 100.0;
        }

        return new BlackScholesResult(
                bd(price), bd(delta), bd(gamma), bd(theta), bd(vega), bd(rho));
    }

    // -------------------------------------------------------- validation
    private void validate(BlackScholesInput in) {
        if (in.spotPrice().signum() <= 0)
            throw new IllegalArgumentException("Spot price must be positive");
        if (in.strikePrice().signum() <= 0)
            throw new IllegalArgumentException("Strike price must be positive");
        if (in.timeToExpiry() < 0)
            throw new IllegalArgumentException("Time to expiry cannot be negative");
        if (in.volatility() < 0)
            throw new IllegalArgumentException("Volatility cannot be negative");
    }

    // -------------------------------------------------- math helpers

    /** Standard normal CDF (Abramowitz & Stegun approximation). */
    static double cdf(double x) {
        if (x > D_CLAMP) return 1.0;
        if (x < -D_CLAMP) return 0.0;

        // Horner-form rational approximation
        double a1 =  0.254829592;
        double a2 = -0.284496736;
        double a3 =  1.421413741;
        double a4 = -1.453152027;
        double a5 =  1.061405429;
        double p  =  0.3275911;

        int sign = x < 0 ? -1 : 1;
        double absX = Math.abs(x);
        double t = 1.0 / (1.0 + p * absX);
        double y = 1.0 - (((((a5 * t + a4) * t) + a3) * t + a2) * t + a1) * t * Math.exp(-absX * absX / 2.0);

        return 0.5 * (1.0 + sign * y);
    }

    /** Standard normal PDF. */
    static double pdf(double x) {
        return Math.exp(-0.5 * x * x) / Math.sqrt(2.0 * Math.PI);
    }

    private static double clamp(double d) {
        return Math.max(-D_CLAMP, Math.min(D_CLAMP, d));
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(SCALE, RoundingMode.HALF_UP);
    }
}
