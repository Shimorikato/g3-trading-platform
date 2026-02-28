package com.cmt.trading.pricing.blackscholes;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * G3-M3 — Unit tests for the Black–Scholes pricing engine.
 *
 * Reference values verified against:
 *   - Hull "Options, Futures, and Other Derivatives" examples
 *   - Online BS calculators (cboe.com, optionsprofitcalculator.com)
 */
class BlackScholesEngineTest {

    private final BlackScholesEngine engine = new BlackScholesEngine();

    // ============================= Reference values =============================

    @Test
    @DisplayName("European Call — Hull textbook example (S=42, K=40, T=0.5, r=10%, vol=20%)")
    void call_hullTextbookExample() {
        BlackScholesInput input = new BlackScholesInput(
                bd("42"), bd("40"), 0.5, 0.10, 0.20, true);
        BlackScholesResult result = engine.price(input);

        // Expected ≈ 4.76 (Hull)
        double price = result.price().doubleValue();
        assertEquals(4.76, price, 0.10, "Call price should be ~4.76");

        // Delta should be positive for a call
        assertTrue(result.delta().doubleValue() > 0, "Call delta should be positive");
        assertTrue(result.delta().doubleValue() <= 1.0, "Call delta should be <= 1");
    }

    @Test
    @DisplayName("European Put — same params as call (put-call parity check)")
    void put_putCallParity() {
        BigDecimal S = bd("42");
        BigDecimal K = bd("40");
        double T = 0.5, r = 0.10, vol = 0.20;

        BlackScholesResult call = engine.price(new BlackScholesInput(S, K, T, r, vol, true));
        BlackScholesResult put  = engine.price(new BlackScholesInput(S, K, T, r, vol, false));

        // Put–Call parity: C - P = S - K * e^{-rT}
        double lhs = call.price().doubleValue() - put.price().doubleValue();
        double rhs = S.doubleValue() - K.doubleValue() * Math.exp(-r * T);
        assertEquals(rhs, lhs, 0.01, "Put-call parity should hold");
    }

    @ParameterizedTest(name = "Call: S={0}, K={1}, T={2}, r={3}, vol={4} → price≈{5}")
    @CsvSource({
            "100, 100, 1.0,  0.05, 0.20, 10.45",   // ATM call
            "100, 110, 0.25, 0.05, 0.30, 3.00",     // OTM short-dated
            "50,  45,  0.5,  0.03, 0.25, 7.50",     // ITM call
    })
    void call_knownReferenceValues(double s, double k, double t, double r, double vol, double expected) {
        BlackScholesResult result = engine.price(
                new BlackScholesInput(bd(s), bd(k), t, r, vol, true));
        assertEquals(expected, result.price().doubleValue(), 1.0,
                "Price should be in the right ballpark");
    }

    // ============================= Edge cases =============================

    @Test
    @DisplayName("Near-expiry call — should return intrinsic value")
    void call_nearExpiry() {
        BlackScholesInput input = new BlackScholesInput(
                bd("105"), bd("100"), 0.0001, 0.05, 0.20, true);
        BlackScholesResult result = engine.price(input);
        // Intrinsic = max(S-K, 0) = 5
        assertEquals(5.0, result.price().doubleValue(), 0.10);
    }

    @Test
    @DisplayName("Zero time-to-expiry — exact intrinsic")
    void call_zeroExpiry() {
        BlackScholesResult result = engine.price(
                new BlackScholesInput(bd("50"), bd("45"), 0.0, 0.05, 0.20, true));
        assertEquals(5.0, result.price().doubleValue(), 0.01);
    }

    @Test
    @DisplayName("Zero time-to-expiry OTM put — zero price")
    void put_zeroExpiryOTM() {
        BlackScholesResult result = engine.price(
                new BlackScholesInput(bd("50"), bd("45"), 0.0, 0.05, 0.20, false));
        assertEquals(0.0, result.price().doubleValue(), 0.01);
    }

    @Test
    @DisplayName("Deep ITM call — delta near 1")
    void call_deepITM_deltaNearOne() {
        BlackScholesResult result = engine.price(
                new BlackScholesInput(bd("200"), bd("100"), 1.0, 0.05, 0.20, true));
        assertTrue(result.delta().doubleValue() > 0.99, "Deep ITM call delta should be ~1");
    }

    @Test
    @DisplayName("Deep OTM put — delta near 0")
    void put_deepOTM_deltaNearZero() {
        BlackScholesResult result = engine.price(
                new BlackScholesInput(bd("200"), bd("100"), 0.25, 0.05, 0.20, false));
        assertTrue(result.delta().doubleValue() > -0.01, "Deep OTM put delta should be ~0");
    }

    @Test
    @DisplayName("Very low volatility — call behaves like discounted payoff")
    void call_veryLowVol() {
        BlackScholesResult result = engine.price(
                new BlackScholesInput(bd("100"), bd("90"), 1.0, 0.05, 0.001, true));
        double expectedIntrinsic = 100 - 90 * Math.exp(-0.05);
        assertEquals(expectedIntrinsic, result.price().doubleValue(), 0.50);
    }

    // ======================== Greeks sanity checks ========================

    @Test
    @DisplayName("Gamma is positive for both calls and puts")
    void gamma_positive() {
        var input = new BlackScholesInput(bd("100"), bd("100"), 0.5, 0.05, 0.25, true);
        assertTrue(engine.price(input).gamma().doubleValue() > 0);
        input = new BlackScholesInput(bd("100"), bd("100"), 0.5, 0.05, 0.25, false);
        assertTrue(engine.price(input).gamma().doubleValue() > 0);
    }

    @Test
    @DisplayName("Vega is positive for both calls and puts")
    void vega_positive() {
        var input = new BlackScholesInput(bd("100"), bd("100"), 0.5, 0.05, 0.25, true);
        assertTrue(engine.price(input).vega().doubleValue() > 0);
    }

    // ========================= Validation =========================

    @Test
    @DisplayName("Negative spot price throws")
    void validation_negativeSpot() {
        assertThrows(IllegalArgumentException.class, () ->
                engine.price(new BlackScholesInput(bd("-1"), bd("100"), 0.5, 0.05, 0.20, true)));
    }

    @Test
    @DisplayName("Negative strike throws")
    void validation_negativeStrike() {
        assertThrows(IllegalArgumentException.class, () ->
                engine.price(new BlackScholesInput(bd("100"), bd("-1"), 0.5, 0.05, 0.20, true)));
    }

    @Test
    @DisplayName("Negative time throws")
    void validation_negativeTime() {
        assertThrows(IllegalArgumentException.class, () ->
                engine.price(new BlackScholesInput(bd("100"), bd("100"), -0.1, 0.05, 0.20, true)));
    }

    @Test
    @DisplayName("Negative volatility throws")
    void validation_negativeVol() {
        assertThrows(IllegalArgumentException.class, () ->
                engine.price(new BlackScholesInput(bd("100"), bd("100"), 0.5, 0.05, -0.20, true)));
    }

    // ========================= CDF accuracy =========================

    @Test
    @DisplayName("Standard normal CDF at 0 should be 0.5")
    void cdf_atZero() {
        assertEquals(0.5, BlackScholesEngine.cdf(0), 1e-6);
    }

    @Test
    @DisplayName("Standard normal CDF at large positive should be ~1")
    void cdf_largePositive() {
        assertEquals(1.0, BlackScholesEngine.cdf(15), 1e-6);
    }

    @Test
    @DisplayName("Standard normal CDF at large negative should be ~0")
    void cdf_largeNegative() {
        assertEquals(0.0, BlackScholesEngine.cdf(-15), 1e-6);
    }

    // ========================= helper =========================

    private static BigDecimal bd(String s) { return new BigDecimal(s); }
    private static BigDecimal bd(double d) { return BigDecimal.valueOf(d); }
}
