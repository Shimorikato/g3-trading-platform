package com.cmt.trading.refdata.controller;

import com.cmt.trading.refdata.entity.CustomerMaster;
import com.cmt.trading.refdata.entity.SecurityMaster;
import com.cmt.trading.refdata.service.ReferenceDataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * G3-M5 — REST API for Reference Data lookups.
 *
 * Provides endpoints consumed by Order validation, UI dropdowns / filters,
 * and other microservices.
 */
@RestController
@RequestMapping("/api/v1/refdata")
public class ReferenceDataController {

    private final ReferenceDataService service;

    public ReferenceDataController(ReferenceDataService service) {
        this.service = service;
    }

    // ====================== Securities ======================

    @GetMapping("/securities")
    public List<SecurityMaster> getAllActiveSecurities() {
        return service.getAllActiveSecurities();
    }

    @GetMapping("/securities/{symbol}")
    public ResponseEntity<SecurityMaster> getSecurity(@PathVariable String symbol) {
        return service.getSecurity(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/securities/type/{type}")
    public List<SecurityMaster> byType(@PathVariable String type) {
        return service.getSecuritiesByType(type.toUpperCase());
    }

    @GetMapping("/securities/options/{underlying}")
    public List<SecurityMaster> optionsByUnderlying(@PathVariable String underlying) {
        return service.getOptionsByUnderlying(underlying);
    }

    /** Quick validation endpoint used by Order Service placeholder. */
    @GetMapping("/validate/symbol/{symbol}")
    public Map<String, Boolean> validateSymbol(@PathVariable String symbol) {
        return Map.of("valid", service.isValidSymbol(symbol));
    }

    // ====================== Customers ======================

    @GetMapping("/customers")
    public List<CustomerMaster> getAllActiveCustomers() {
        return service.getAllActiveCustomers();
    }

    @GetMapping("/customers/{id}")
    public ResponseEntity<CustomerMaster> getCustomer(@PathVariable String id) {
        return service.getCustomer(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/validate/customer/{id}")
    public Map<String, Boolean> validateCustomer(@PathVariable String id) {
        return Map.of("valid", service.isValidCustomer(id));
    }
}
