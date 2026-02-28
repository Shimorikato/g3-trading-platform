package com.cmt.trading.refdata.service;

import com.cmt.trading.refdata.entity.CustomerMaster;
import com.cmt.trading.refdata.entity.SecurityMaster;
import com.cmt.trading.refdata.repository.CustomerMasterRepository;
import com.cmt.trading.refdata.repository.SecurityMasterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * G3-M5 — Cached lookup APIs for Security Master and Customer Master.
 *
 * Used by Order validation (Group 1 placeholder), UI filters, and
 * the pricing engine to resolve static reference data.
 *
 * All reads go through the Caffeine cache; writes evict the cache.
 */
@Service
public class ReferenceDataService {

    private static final Logger log = LoggerFactory.getLogger(ReferenceDataService.class);

    private final SecurityMasterRepository securityRepo;
    private final CustomerMasterRepository customerRepo;

    public ReferenceDataService(SecurityMasterRepository securityRepo,
                                 CustomerMasterRepository customerRepo) {
        this.securityRepo = securityRepo;
        this.customerRepo = customerRepo;
    }

    // ========================== Security Master ==========================

    @Cacheable(value = "securities", key = "#symbol")
    public Optional<SecurityMaster> getSecurity(String symbol) {
        return securityRepo.findById(symbol.toUpperCase());
    }

    @Cacheable(value = "optionsByUnderlying", key = "#underlyingSymbol")
    public List<SecurityMaster> getOptionsByUnderlying(String underlyingSymbol) {
        return securityRepo.findByUnderlyingSymbol(underlyingSymbol.toUpperCase());
    }

    @Cacheable(value = "activeSecurities")
    public List<SecurityMaster> getAllActiveSecurities() {
        return securityRepo.findByActiveTrue();
    }

    @Cacheable(value = "securitiesByType", key = "#type")
    public List<SecurityMaster> getSecuritiesByType(String type) {
        return securityRepo.findBySecurityType(type);
    }

    @CacheEvict(value = {"securities", "optionsByUnderlying", "activeSecurities", "securitiesByType"}, allEntries = true)
    public SecurityMaster saveSecurity(SecurityMaster security) {
        return securityRepo.save(security);
    }

    // ========================== Customer Master ==========================

    @Cacheable(value = "customers", key = "#customerId")
    public Optional<CustomerMaster> getCustomer(String customerId) {
        return customerRepo.findById(customerId);
    }

    @Cacheable(value = "activeCustomers")
    public List<CustomerMaster> getAllActiveCustomers() {
        return customerRepo.findByActiveTrue();
    }

    @CacheEvict(value = {"customers", "activeCustomers"}, allEntries = true)
    public CustomerMaster saveCustomer(CustomerMaster customer) {
        return customerRepo.save(customer);
    }

    // ========================== Validation Helpers ==========================

    /** Used by the Order Service placeholder for order validation. */
    public boolean isValidSymbol(String symbol) {
        return getSecurity(symbol).map(SecurityMaster::isActive).orElse(false);
    }

    /** Used by the Order Service placeholder for customer validation. */
    public boolean isValidCustomer(String customerId) {
        return getCustomer(customerId).map(CustomerMaster::isActive).orElse(false);
    }
}
