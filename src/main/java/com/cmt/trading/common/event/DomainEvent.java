package com.cmt.trading.common.event;

import java.time.Instant;

/**
 * Base marker for all domain events published on the internal event bus.
 */
public interface DomainEvent {
    Instant timestamp();
}
