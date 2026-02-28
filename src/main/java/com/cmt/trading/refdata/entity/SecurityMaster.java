package com.cmt.trading.refdata.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * G3-M5 — Security Master entity.
 *
 * Stores static reference data for equities and options.
 */
@Entity
@Table(name = "security_master")
public class SecurityMaster {

    @Id
    @Column(length = 32)
    private String symbol;

    @Column(nullable = false, length = 128)
    private String name;

    /** EQUITY, OPTION_CALL, OPTION_PUT */
    @Column(name = "security_type", nullable = false, length = 20)
    private String securityType;

    @Column(length = 10)
    private String exchange;

    @Column(length = 3)
    private String currency;

    // ---- option-specific fields ----
    @Column(name = "underlying_symbol", length = 32)
    private String underlyingSymbol;

    @Column(name = "strike_price", precision = 18, scale = 4)
    private BigDecimal strikePrice;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    /** CALL / PUT */
    @Column(name = "option_type", length = 10)
    private String optionType;

    @Column(name = "implied_volatility")
    private Double impliedVolatility;

    @Column(name = "lot_size")
    private Integer lotSize;

    @Column(name = "is_active")
    private boolean active = true;

    // ------ getters & setters ------
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSecurityType() { return securityType; }
    public void setSecurityType(String securityType) { this.securityType = securityType; }

    public String getExchange() { return exchange; }
    public void setExchange(String exchange) { this.exchange = exchange; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getUnderlyingSymbol() { return underlyingSymbol; }
    public void setUnderlyingSymbol(String underlyingSymbol) { this.underlyingSymbol = underlyingSymbol; }

    public BigDecimal getStrikePrice() { return strikePrice; }
    public void setStrikePrice(BigDecimal strikePrice) { this.strikePrice = strikePrice; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public String getOptionType() { return optionType; }
    public void setOptionType(String optionType) { this.optionType = optionType; }

    public Double getImpliedVolatility() { return impliedVolatility; }
    public void setImpliedVolatility(Double impliedVolatility) { this.impliedVolatility = impliedVolatility; }

    public Integer getLotSize() { return lotSize; }
    public void setLotSize(Integer lotSize) { this.lotSize = lotSize; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
