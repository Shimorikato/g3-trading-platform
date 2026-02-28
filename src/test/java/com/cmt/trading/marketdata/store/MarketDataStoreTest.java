package com.cmt.trading.marketdata.store;

import com.cmt.trading.common.model.Quote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * G3-M2 — Unit tests for the in-memory Market Data Store.
 */
class MarketDataStoreTest {

    private MarketDataStore store;

    @BeforeEach
    void setUp() {
        store = new MarketDataStore();
    }

    @Test
    @DisplayName("Put and get a quote")
    void putAndGet() {
        Quote q = quote("AAPL", "182.50", "182.55", "182.52", "181.90");
        store.put(q);
        assertTrue(store.get("AAPL").isPresent());
        assertEquals(q, store.get("AAPL").get());
    }

    @Test
    @DisplayName("Get returns empty for unknown symbol")
    void getUnknown() {
        assertTrue(store.get("XYZ").isEmpty());
    }

    @Test
    @DisplayName("Upsert overwrites previous quote")
    void upsert() {
        store.put(quote("AAPL", "182.50", "182.55", "182.52", "181.90"));
        store.put(quote("AAPL", "183.00", "183.05", "183.02", "182.50"));
        assertEquals(new BigDecimal("183.00"), store.get("AAPL").get().bid());
    }

    @Test
    @DisplayName("Case-insensitive lookup")
    void caseInsensitive() {
        store.put(quote("AAPL", "182.50", "182.55", "182.52", "181.90"));
        assertTrue(store.get("aapl").isPresent());
    }

    @Test
    @DisplayName("Size reflects number of distinct symbols")
    void size() {
        store.put(quote("AAPL", "1", "2", "3", "4"));
        store.put(quote("MSFT", "1", "2", "3", "4"));
        store.put(quote("AAPL", "5", "6", "7", "8")); // overwrite
        assertEquals(2, store.size());
    }

    @Test
    @DisplayName("GetAll returns all quotes")
    void getAll() {
        store.put(quote("AAPL", "1", "2", "3", "4"));
        store.put(quote("MSFT", "1", "2", "3", "4"));
        assertEquals(2, store.getAll().size());
    }

    private static Quote quote(String sym, String bid, String offer, String last, String close) {
        return new Quote(sym, new BigDecimal(bid), new BigDecimal(offer),
                new BigDecimal(last), new BigDecimal(close));
    }
}
