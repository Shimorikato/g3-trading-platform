package com.cmt.trading.refdata.service;

import com.cmt.trading.refdata.entity.CustomerMaster;
import com.cmt.trading.refdata.entity.SecurityMaster;
import com.cmt.trading.refdata.repository.CustomerMasterRepository;
import com.cmt.trading.refdata.repository.SecurityMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * G3-M5 — Unit tests for the Reference Data Service.
 */
class ReferenceDataServiceTest {

    private ReferenceDataService service;
    private SecurityMasterRepository secRepo;
    private CustomerMasterRepository custRepo;

    @BeforeEach
    void setUp() {
        secRepo = Mockito.mock(SecurityMasterRepository.class);
        custRepo = Mockito.mock(CustomerMasterRepository.class);
        service = new ReferenceDataService(secRepo, custRepo);
    }

    @Test
    @DisplayName("isValidSymbol returns true for active security")
    void isValidSymbol_active() {
        SecurityMaster sm = new SecurityMaster();
        sm.setSymbol("AAPL");
        sm.setActive(true);
        when(secRepo.findById("AAPL")).thenReturn(Optional.of(sm));

        assertTrue(service.isValidSymbol("AAPL"));
    }

    @Test
    @DisplayName("isValidSymbol returns false for inactive security")
    void isValidSymbol_inactive() {
        SecurityMaster sm = new SecurityMaster();
        sm.setSymbol("DELISTED");
        sm.setActive(false);
        when(secRepo.findById("DELISTED")).thenReturn(Optional.of(sm));

        assertFalse(service.isValidSymbol("DELISTED"));
    }

    @Test
    @DisplayName("isValidSymbol returns false for unknown symbol")
    void isValidSymbol_unknown() {
        when(secRepo.findById("XYZ")).thenReturn(Optional.empty());
        assertFalse(service.isValidSymbol("XYZ"));
    }

    @Test
    @DisplayName("getOptionsByUnderlying returns matching options")
    void getOptionsByUnderlying() {
        SecurityMaster opt = new SecurityMaster();
        opt.setSymbol("AAPL-C-190-20260620");
        opt.setUnderlyingSymbol("AAPL");
        opt.setStrikePrice(new BigDecimal("190"));
        opt.setExpiryDate(LocalDate.of(2026, 6, 20));
        opt.setOptionType("CALL");

        when(secRepo.findByUnderlyingSymbol("AAPL")).thenReturn(List.of(opt));

        List<SecurityMaster> result = service.getOptionsByUnderlying("AAPL");
        assertEquals(1, result.size());
        assertEquals("AAPL-C-190-20260620", result.get(0).getSymbol());
    }

    @Test
    @DisplayName("isValidCustomer returns true for active customer")
    void isValidCustomer_active() {
        CustomerMaster cm = new CustomerMaster();
        cm.setCustomerId("CUST001");
        cm.setActive(true);
        when(custRepo.findById("CUST001")).thenReturn(Optional.of(cm));

        assertTrue(service.isValidCustomer("CUST001"));
    }

    @Test
    @DisplayName("isValidCustomer returns false for unknown customer")
    void isValidCustomer_unknown() {
        when(custRepo.findById("UNKNOWN")).thenReturn(Optional.empty());
        assertFalse(service.isValidCustomer("UNKNOWN"));
    }
}
