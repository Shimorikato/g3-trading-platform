package com.cmt.trading.marketdata.store;

import com.cmt.trading.common.event.MarketDataUpdatedEvent;
import com.cmt.trading.common.model.Quote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listens for {@link MarketDataUpdatedEvent} (published by the File Poller or
 * MiniFIX adapter) and upserts the in-memory store, then fans out to
 * WebSocket subscribers.
 */
@Component
public class MarketDataStoreUpdater {

    private static final Logger log = LoggerFactory.getLogger(MarketDataStoreUpdater.class);

    private final MarketDataStore store;
    private final MarketDataWebSocketHandler wsHandler;

    public MarketDataStoreUpdater(MarketDataStore store,
                                   MarketDataWebSocketHandler wsHandler) {
        this.store = store;
        this.wsHandler = wsHandler;
    }

    @EventListener
    public void onMarketDataUpdated(MarketDataUpdatedEvent event) {
        Quote quote = new Quote(event.symbol(), event.bid(), event.offer(),
                event.last(), event.close());
        store.put(quote);
        log.debug("Store updated: {} (delta={})", event.symbol(), event.isDelta());

        // Fan out to WebSocket subscribers
        wsHandler.broadcast(event);
    }
}
