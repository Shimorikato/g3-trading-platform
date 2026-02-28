package com.cmt.trading.marketdata.observability;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;

/**
 * REST endpoint to inspect the dead-letter queue (G3-M6).
 */
@RestController
@RequestMapping("/api/v1/observability/deadletters")
public class DeadLetterController {

    private final DeadLetterHandler handler;

    public DeadLetterController(DeadLetterHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    public ResponseEntity<Collection<DeadLetterHandler.DeadLetter>> list() {
        return ResponseEntity.ok(handler.getAll());
    }

    @GetMapping("/count")
    public ResponseEntity<Integer> count() {
        return ResponseEntity.ok(handler.size());
    }
}
