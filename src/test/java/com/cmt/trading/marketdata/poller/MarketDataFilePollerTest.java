package com.cmt.trading.marketdata.poller;

import com.cmt.trading.common.event.EventBus;
import com.cmt.trading.common.model.Quote;
import com.cmt.trading.marketdata.observability.MarketDataMetrics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * G3-M1 — Unit tests for the Market Data File Poller line parser and validation.
 */
class MarketDataFilePollerTest {

    private MarketDataFilePoller poller;

    @BeforeEach
    void setUp() {
        EventBus eventBus = Mockito.mock(EventBus.class);
        MarketDataMetrics metrics = Mockito.mock(MarketDataMetrics.class);
        poller = new MarketDataFilePoller(eventBus, metrics);
    }

    @Test
    @DisplayName("Valid CSV line is parsed correctly")
    void parseLine_valid() {
        Quote q = poller.parseLine("AAPL,182.50,182.55,182.52,181.90");
        assertNotNull(q);
        assertEquals("AAPL", q.symbol());
        assertEquals(new BigDecimal("182.50"), q.bid());
        assertEquals(new BigDecimal("182.55"), q.offer());
        assertEquals(new BigDecimal("182.52"), q.last());
        assertEquals(new BigDecimal("181.90"), q.close());
    }

    @Test
    @DisplayName("Line with extra whitespace is parsed correctly")
    void parseLine_whitespace() {
        Quote q = poller.parseLine("  msft , 415.20 , 415.30 , 415.25 , 414.80 ");
        assertNotNull(q);
        assertEquals("MSFT", q.symbol());
    }

    @Test
    @DisplayName("Too few fields returns null")
    void parseLine_tooFewFields() {
        assertNull(poller.parseLine("AAPL,182.50,182.55"));
    }

    @Test
    @DisplayName("Non-numeric price returns null")
    void parseLine_badNumber() {
        assertNull(poller.parseLine("AAPL,abc,182.55,182.52,181.90"));
    }

    @Test
    @DisplayName("Negative price returns null")
    void parseLine_negativePrice() {
        assertNull(poller.parseLine("AAPL,-1,182.55,182.52,181.90"));
    }

    @Test
    @DisplayName("Bid > Offer (crossed market) returns null")
    void parseLine_crossedMarket() {
        assertNull(poller.parseLine("AAPL,183.00,182.55,182.52,181.90"));
    }

    @Test
    @DisplayName("Empty symbol returns null")
    void parseLine_emptySymbol() {
        assertNull(poller.parseLine(",182.50,182.55,182.52,181.90"));
    }

    @Test
    @DisplayName("Comment line is not parsed by processFile (starts with #)")
    void parseLine_comment() {
        // The poller skips comments before calling parseLine, but parseLine
        // would fail trying to parse it — that's fine, comments are filtered upstream
        Quote q = poller.parseLine("# This is a comment");
        assertNull(q);
    }
}
