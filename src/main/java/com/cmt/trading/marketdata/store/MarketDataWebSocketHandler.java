package com.cmt.trading.marketdata.store;

import com.cmt.trading.common.event.MarketDataUpdatedEvent;
import com.cmt.trading.common.event.OptionPriceUpdatedEvent;
import com.cmt.trading.common.model.Quote;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * G3-M2 — WebSocket subscription service.
 *
 * Protocol (JSON text frames):
 * <pre>
 *   → { "action": "subscribe",   "symbol": "AAPL" }
 *   → { "action": "unsubscribe", "symbol": "AAPL" }
 *   → { "action": "snapshot" }                       // all current prices
 *   ← { "type": "snapshot", "quotes": [...] }
 *   ← { "type": "marketdata", "symbol": "AAPL", ... }
 *   ← { "type": "optionprice", "optionSymbol": "AAPL-C-200", ... }
 * </pre>
 */
@Component
public class MarketDataWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MarketDataWebSocketHandler.class);

    private final ObjectMapper mapper = new ObjectMapper();
    private final MarketDataStore store;

    /** sessionId → set of subscribed symbols */
    private final Map<String, Set<String>> subscriptions = new ConcurrentHashMap<>();
    /** sessionId → WebSocketSession */
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public MarketDataWebSocketHandler(MarketDataStore store) {
        this.store = store;
    }

    // -------------------------------------------------------- lifecycle
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), session);
        subscriptions.put(session.getId(), ConcurrentHashMap.newKeySet());
        log.info("WS connected: {}", session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        subscriptions.remove(session.getId());
        log.info("WS disconnected: {} ({})", session.getId(), status);
    }

    // --------------------------------------------------- incoming messages
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Map<String, String> payload = mapper.readValue(message.getPayload(),
                mapper.getTypeFactory().constructMapType(HashMap.class, String.class, String.class));

        String action = payload.getOrDefault("action", "").toLowerCase();
        String symbol = payload.getOrDefault("symbol", "").toUpperCase();

        switch (action) {
            case "subscribe" -> {
                subscriptions.get(session.getId()).add(symbol);
                // Send immediate snapshot for the symbol
                store.get(symbol).ifPresent(q -> sendQuote(session, q));
                log.debug("Session {} subscribed to {}", session.getId(), symbol);
            }
            case "unsubscribe" -> {
                subscriptions.get(session.getId()).remove(symbol);
                log.debug("Session {} unsubscribed from {}", session.getId(), symbol);
            }
            case "snapshot" -> sendSnapshot(session);
            default -> log.warn("Unknown WS action: {}", action);
        }
    }

    // --------------------------------------------------- broadcast helpers
    /** Broadcast a market-data update to all sessions subscribed to the symbol. */
    public void broadcast(MarketDataUpdatedEvent event) {
        String json = toJson(Map.of(
                "type", "marketdata",
                "symbol", event.symbol(),
                "bid", event.bid(),
                "offer", event.offer(),
                "last", event.last(),
                "close", event.close(),
                "delta", event.isDelta(),
                "ts", event.timestamp().toString()
        ));

        for (var entry : subscriptions.entrySet()) {
            if (entry.getValue().contains(event.symbol())) {
                WebSocketSession s = sessions.get(entry.getKey());
                if (s != null && s.isOpen()) send(s, json);
            }
        }
    }

    /** Broadcast an option-price update to all sessions subscribed to the underlying. */
    public void broadcastOptionPrice(OptionPriceUpdatedEvent event) {
        String json = toJson(Map.of(
                "type", "optionprice",
                "optionSymbol", event.optionSymbol(),
                "underlyingSymbol", event.underlyingSymbol(),
                "fairPrice", event.fairPrice(),
                "delta", event.delta(),
                "gamma", event.gamma(),
                "theta", event.theta(),
                "vega", event.vega(),
                "rho", event.rho(),
                "ts", event.timestamp().toString()
        ));

        for (var entry : subscriptions.entrySet()) {
            if (entry.getValue().contains(event.underlyingSymbol())) {
                WebSocketSession s = sessions.get(entry.getKey());
                if (s != null && s.isOpen()) send(s, json);
            }
        }
    }

    // --------------------------------------------------------- snapshot
    private void sendSnapshot(WebSocketSession session) {
        String json = toJson(Map.of(
                "type", "snapshot",
                "quotes", store.getAll()
        ));
        send(session, json);
    }

    private void sendQuote(WebSocketSession session, Quote q) {
        String json = toJson(Map.of(
                "type", "marketdata",
                "symbol", q.symbol(),
                "bid", q.bid(),
                "offer", q.offer(),
                "last", q.last(),
                "close", q.close(),
                "delta", false,
                "ts", q.updatedAt().toString()
        ));
        send(session, json);
    }

    private void send(WebSocketSession session, String json) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(json));
            }
        } catch (IOException ex) {
            log.error("WS send error to {}: {}", session.getId(), ex.getMessage());
        }
    }

    private String toJson(Object obj) {
        try {
            return mapper.writeValueAsString(obj);
        } catch (Exception ex) {
            return "{}";
        }
    }
}
