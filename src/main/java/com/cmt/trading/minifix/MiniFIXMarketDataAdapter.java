package com.cmt.trading.minifix;

import com.cmt.trading.common.event.EventBus;
import com.cmt.trading.common.event.MarketDataUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * PLACEHOLDER — MiniFIX Market Data Adapter.
 *
 * In production this component receives FIX MarketDataSnapshotFullRefresh (W)
 * and MarketDataIncrementalRefresh (X) messages from the exchange / ECN and
 * converts them into {@link MarketDataUpdatedEvent} domain events.
 *
 * Currently stubbed for integration with the Group-2 matching engine and
 * external MiniFIX gateways.
 *
 * Integration point: call {@link #onFixMarketData} when a FIX message arrives.
 */
@Component
public class MiniFIXMarketDataAdapter {

    private static final Logger log = LoggerFactory.getLogger(MiniFIXMarketDataAdapter.class);

    private final EventBus eventBus;

    public MiniFIXMarketDataAdapter(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    /**
     * Called when a FIX market-data message is received.
     *
     * @param symbol FIX tag 55 (Symbol)
     * @param bid    FIX tag 132 (BidPx)
     * @param offer  FIX tag 133 (OfferPx)
     * @param last   FIX tag 31  (LastPx)
     * @param close  FIX tag 140 (PrevClosePx)
     */
    public void onFixMarketData(String symbol, BigDecimal bid, BigDecimal offer,
                                 BigDecimal last, BigDecimal close) {
        log.info("[MiniFIX-MD] Received: {} bid={} offer={} last={} close={}",
                symbol, bid, offer, last, close);

        MarketDataUpdatedEvent event = new MarketDataUpdatedEvent(
                symbol.toUpperCase(), bid, offer, last, close, true);
        eventBus.publish(event);
    }

    /**
     * Stub: Parse raw FIX message string.
     * Replace with actual FIX parser (e.g. QuickFIX/J) in production.
     */
    public void onRawFixMessage(String rawFixMessage) {
        log.debug("[MiniFIX-MD] Raw FIX received (stub): {}", rawFixMessage);
        // TODO: Parse FIX tags and call onFixMarketData(...)
        // Example FIX: 8=FIX.4.4|35=W|55=AAPL|132=182.50|133=182.55|31=182.52|140=181.90|
    }
}
