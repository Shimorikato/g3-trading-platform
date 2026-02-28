package com.cmt.trading;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Group 3 Microservice — Market Data, Options Pricing & Reference Data.
 *
 * Modules:
 *   G3-M1  Market Data File Poller (flat-file reader + delta updates)
 *   G3-M2  Market Data Store + WebSocket Subscription API
 *   G3-M3  Options Pricing Engine (Black–Scholes)
 *   G3-M4  Trade-driven Pricing Updates (throttled)
 *   G3-M5  Reference Data + DB-Init Service
 *   G3-M6  Observability for Pricing + Market Data
 */
@SpringBootApplication
@EnableScheduling
@EnableCaching
public class Group3Application {

    public static void main(String[] args) {
        SpringApplication.run(Group3Application.class, args);
    }
}
