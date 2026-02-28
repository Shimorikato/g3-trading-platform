package com.cmt.trading.marketdata.store;

import com.cmt.trading.common.model.Quote;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.Map;

/**
 * REST API that exposes the in-memory market-data store (G3-M2).
 *
 * Intended for non-streaming consumers and health-checks;
 * prefer the WebSocket API for real-time updates.
 */
@RestController
@RequestMapping("/api/v1/marketdata")
public class MarketDataRestController {

    private final MarketDataStore store;

    @Value("${marketdata.source:simulated}")
    private String dataSource;

    public MarketDataRestController(MarketDataStore store) {
        this.store = store;
    }

    /** GET /api/v1/marketdata — all latest quotes. */
    @GetMapping
    public Collection<Quote> getAll() {
        return store.getAll();
    }

    /** GET /api/v1/marketdata/{symbol} — latest quote for one symbol. */
    @GetMapping("/{symbol}")
    public ResponseEntity<Quote> getBySymbol(@PathVariable String symbol) {
        return store.get(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** GET /api/v1/marketdata/source — which data source mode is active. */
    @GetMapping("/source")
    public Map<String, String> getSource() {
        return Map.of("source", dataSource);
    }
}
