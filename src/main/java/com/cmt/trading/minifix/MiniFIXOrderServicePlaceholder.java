package com.cmt.trading.minifix;

import com.cmt.trading.refdata.service.ReferenceDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * PLACEHOLDER — MiniFIX Order Service Adapter.
 *
 * Represents the integration point with Group 1's Order Management module.
 * Uses the Reference Data Service (G3-M5) for order validation.
 *
 * In production this will:
 *   1. Receive FIX NewOrderSingle (D) messages
 *   2. Validate symbol + customer via Reference Data
 *   3. Forward valid orders to the matching engine (Group 2)
 *   4. Return FIX ExecutionReport (8) acknowledgements
 */
@Component
public class MiniFIXOrderServicePlaceholder {

    private static final Logger log = LoggerFactory.getLogger(MiniFIXOrderServicePlaceholder.class);

    private final ReferenceDataService refDataService;

    public MiniFIXOrderServicePlaceholder(ReferenceDataService refDataService) {
        this.refDataService = refDataService;
    }

    /**
     * Validate and submit an order (stub).
     *
     * @return true if the order passes reference-data validation
     */
    public boolean submitOrder(String customerId, String symbol, String side,
                                BigDecimal price, long quantity) {
        log.info("[MiniFIX-Order] Order: customer={} {} {} @{} qty={}",
                customerId, side, symbol, price, quantity);

        // --- Validation via G3-M5 Reference Data ---
        if (!refDataService.isValidCustomer(customerId)) {
            log.warn("[MiniFIX-Order] REJECTED — unknown customer: {}", customerId);
            return false;
        }
        if (!refDataService.isValidSymbol(symbol)) {
            log.warn("[MiniFIX-Order] REJECTED — unknown symbol: {}", symbol);
            return false;
        }

        // TODO: Forward to Group 2 matching engine via FIX NewOrderSingle
        log.info("[MiniFIX-Order] Order validated and queued for matching engine");
        return true;
    }
}
