package com.cmt.trading.pricing.blackscholes;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * REST endpoint for ad-hoc Black–Scholes pricing requests (G3-M3).
 *
 * Example:
 *   GET /api/v1/pricing/bs?spot=182.50&strike=185&t=0.25&r=0.05&vol=0.20&type=CALL
 */
@RestController
@RequestMapping("/api/v1/pricing/bs")
public class BlackScholesController {

    private final BlackScholesEngine engine;

    public BlackScholesController(BlackScholesEngine engine) {
        this.engine = engine;
    }

    @GetMapping
    public ResponseEntity<BlackScholesResult> price(
            @RequestParam BigDecimal spot,
            @RequestParam BigDecimal strike,
            @RequestParam double t,
            @RequestParam(defaultValue = "0.05") double r,
            @RequestParam(defaultValue = "0.20") double vol,
            @RequestParam(defaultValue = "CALL") String type) {

        boolean isCall = "CALL".equalsIgnoreCase(type);
        BlackScholesInput input = new BlackScholesInput(spot, strike, t, r, vol, isCall);
        BlackScholesResult result = engine.price(input);
        return ResponseEntity.ok(result);
    }
}
