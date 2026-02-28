package com.cmt.trading.pricing.tradedriven;

import com.cmt.trading.common.event.MarketDataUpdatedEvent;
import com.cmt.trading.common.event.TradeExecutedEvent;
import com.cmt.trading.common.event.EventBus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listens for {@link MarketDataUpdatedEvent} and triggers repricing
 * through the same throttle pipeline. This means options are recomputed
 * whenever a new quote arrives from the market-data file poller OR
 * from the trade stream.
 */
@Component
public class MarketDataPricingBridge {

    private static final Logger log = LoggerFactory.getLogger(MarketDataPricingBridge.class);

    private final EventBus eventBus;

    public MarketDataPricingBridge(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    /**
     * When a market-data quote arrives, emit a synthetic trade event
     * so that the pricing throttle picks it up.
     */
    @EventListener
    public void onMarketDataUpdated(MarketDataUpdatedEvent event) {
        // Use the "last" price as the synthetic trade price
        TradeExecutedEvent synthetic = new TradeExecutedEvent(
                "MD-" + event.symbol(),
                event.symbol(),
                event.last(),
                0,
                "MARKET_DATA"
        );
        eventBus.publish(synthetic);
        log.debug("Bridged market-data update for {} into pricing pipeline", event.symbol());
    }
}
