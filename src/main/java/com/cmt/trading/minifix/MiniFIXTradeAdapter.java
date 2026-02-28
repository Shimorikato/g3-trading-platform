package com.cmt.trading.minifix;

import com.cmt.trading.common.event.EventBus;
import com.cmt.trading.common.event.TradeExecutedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * PLACEHOLDER — MiniFIX Trade Execution Adapter.
 *
 * In production this component receives FIX ExecutionReport (8) messages
 * from the Group-2 matching engine and converts them into
 * {@link TradeExecutedEvent} domain events for the pricing pipeline (G3-M4).
 *
 * Integration point: call {@link #onFixExecution} when an execution arrives.
 */
@Component
public class MiniFIXTradeAdapter {

    private static final Logger log = LoggerFactory.getLogger(MiniFIXTradeAdapter.class);

    private final EventBus eventBus;

    public MiniFIXTradeAdapter(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    /**
     * Called when a FIX ExecutionReport (fill) is received.
     *
     * @param execId   FIX tag 17 (ExecID)
     * @param symbol   FIX tag 55 (Symbol)
     * @param price    FIX tag 31 (LastPx)
     * @param quantity FIX tag 32 (LastQty)
     * @param side     FIX tag 54 (Side): 1=BUY, 2=SELL
     */
    public void onFixExecution(String execId, String symbol, BigDecimal price,
                                long quantity, String side) {
        log.info("[MiniFIX-Trade] Execution: {} {} {} @{} qty={}",
                execId, side, symbol, price, quantity);

        String sideStr = "1".equals(side) ? "BUY" : "SELL";
        TradeExecutedEvent event = new TradeExecutedEvent(
                execId, symbol.toUpperCase(), price, quantity, sideStr);
        eventBus.publish(event);
    }

    /**
     * Stub: Parse raw FIX ExecutionReport.
     * Replace with actual FIX parser (e.g. QuickFIX/J) in production.
     */
    public void onRawFixMessage(String rawFixMessage) {
        log.debug("[MiniFIX-Trade] Raw FIX received (stub): {}", rawFixMessage);
        // TODO: Parse FIX tags and call onFixExecution(...)
        // Example: 8=FIX.4.4|35=8|17=EXEC001|55=AAPL|31=182.52|32=100|54=1|
    }
}
