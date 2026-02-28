package com.cmt.trading.marketdata.store;

import com.cmt.trading.common.model.Quote;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * G3-M2 — In-memory latest-price store keyed by symbol.
 *
 * Provides O(1) get/put backed by a {@link ConcurrentHashMap}.
 * This is the single source of truth for the latest market data
 * consumed by other modules (pricing engine, WebSocket subscribers, REST API).
 */
@Service
public class MarketDataStore {

    private final Map<String, Quote> store = new ConcurrentHashMap<>();

    /** Upsert a quote; returns the previous value (or null). */
    public Quote put(Quote quote) {
        return store.put(quote.symbol(), quote);
    }

    /** O(1) lookup by symbol. */
    public Optional<Quote> get(String symbol) {
        return Optional.ofNullable(store.get(symbol.toUpperCase()));
    }

    /** Snapshot of all current quotes. */
    public Collection<Quote> getAll() {
        return Collections.unmodifiableCollection(store.values());
    }

    /** Number of symbols held. */
    public int size() {
        return store.size();
    }

    /** Return true if the symbol exists. */
    public boolean contains(String symbol) {
        return store.containsKey(symbol.toUpperCase());
    }
}
