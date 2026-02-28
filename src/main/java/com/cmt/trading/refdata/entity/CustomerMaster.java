package com.cmt.trading.refdata.entity;

import jakarta.persistence.*;

/**
 * G3-M5 — Customer Master entity.
 */
@Entity
@Table(name = "customer_master")
public class CustomerMaster {

    @Id
    @Column(length = 32)
    private String customerId;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 64)
    private String email;

    /** RETAIL, INSTITUTIONAL, MARKET_MAKER */
    @Column(name = "customer_type", length = 20)
    private String customerType;

    @Column(name = "trading_account", length = 32)
    private String tradingAccount;

    @Column(name = "is_active")
    private boolean active = true;

    @Column(name = "max_order_value")
    private java.math.BigDecimal maxOrderValue;

    // ------ getters & setters ------
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCustomerType() { return customerType; }
    public void setCustomerType(String customerType) { this.customerType = customerType; }

    public String getTradingAccount() { return tradingAccount; }
    public void setTradingAccount(String tradingAccount) { this.tradingAccount = tradingAccount; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public java.math.BigDecimal getMaxOrderValue() { return maxOrderValue; }
    public void setMaxOrderValue(java.math.BigDecimal maxOrderValue) { this.maxOrderValue = maxOrderValue; }
}
