package com.cmt.trading.minifix;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * REST controller that simulates FIX message inflow for testing.
 *
 * Allows posting simulated market-data quotes, trade executions,
 * and orders via HTTP so the full pipeline can be exercised without
 * an actual FIX gateway.
 */
@RestController
@RequestMapping("/api/v1/minifix")
public class MiniFIXSimulatorController {

    private final MiniFIXMarketDataAdapter mdAdapter;
    private final MiniFIXTradeAdapter tradeAdapter;
    private final MiniFIXOrderServicePlaceholder orderService;

    public MiniFIXSimulatorController(MiniFIXMarketDataAdapter mdAdapter,
                                       MiniFIXTradeAdapter tradeAdapter,
                                       MiniFIXOrderServicePlaceholder orderService) {
        this.mdAdapter = mdAdapter;
        this.tradeAdapter = tradeAdapter;
        this.orderService = orderService;
    }

    /**
     * POST /api/v1/minifix/marketdata
     * Body: { "symbol":"AAPL", "bid":183.00, "offer":183.05, "last":183.02, "close":182.50 }
     */
    @PostMapping("/marketdata")
    public ResponseEntity<Map<String, String>> simulateMarketData(@RequestBody Map<String, Object> body) {
        mdAdapter.onFixMarketData(
                (String) body.get("symbol"),
                new BigDecimal(body.get("bid").toString()),
                new BigDecimal(body.get("offer").toString()),
                new BigDecimal(body.get("last").toString()),
                new BigDecimal(body.get("close").toString())
        );
        return ResponseEntity.ok(Map.of("status", "published"));
    }

    /**
     * POST /api/v1/minifix/trade
     * Body: { "execId":"E001", "symbol":"AAPL", "price":183.02, "quantity":100, "side":"BUY" }
     */
    @PostMapping("/trade")
    public ResponseEntity<Map<String, String>> simulateTrade(@RequestBody Map<String, Object> body) {
        tradeAdapter.onFixExecution(
                (String) body.get("execId"),
                (String) body.get("symbol"),
                new BigDecimal(body.get("price").toString()),
                Long.parseLong(body.get("quantity").toString()),
                (String) body.get("side")
        );
        return ResponseEntity.ok(Map.of("status", "published"));
    }

    /**
     * POST /api/v1/minifix/order
     * Body: { "customerId":"CUST001", "symbol":"AAPL", "side":"BUY", "price":183.00, "quantity":50 }
     */
    @PostMapping("/order")
    public ResponseEntity<Map<String, Object>> simulateOrder(@RequestBody Map<String, Object> body) {
        boolean accepted = orderService.submitOrder(
                (String) body.get("customerId"),
                (String) body.get("symbol"),
                (String) body.get("side"),
                new BigDecimal(body.get("price").toString()),
                Long.parseLong(body.get("quantity").toString())
        );
        return ResponseEntity.ok(Map.of("status", accepted ? "ACCEPTED" : "REJECTED"));
    }
}
