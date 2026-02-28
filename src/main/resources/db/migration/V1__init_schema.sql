-- =========================================================================
-- G3-M5  DB Migration Script — Schema for Security Master & Customer Master
-- For production databases (PostgreSQL / MySQL). H2 uses JPA auto-DDL.
-- =========================================================================

CREATE TABLE IF NOT EXISTS security_master (
    symbol              VARCHAR(32)   PRIMARY KEY,
    name                VARCHAR(128)  NOT NULL,
    security_type       VARCHAR(20)   NOT NULL,
    exchange            VARCHAR(10),
    currency            VARCHAR(3),
    underlying_symbol   VARCHAR(32),
    strike_price        DECIMAL(18,4),
    expiry_date         DATE,
    option_type         VARCHAR(10),
    implied_volatility  DOUBLE,
    lot_size            INT DEFAULT 100,
    is_active           BOOLEAN DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS customer_master (
    customer_id       VARCHAR(32)   PRIMARY KEY,
    name              VARCHAR(128)  NOT NULL,
    email             VARCHAR(64),
    customer_type     VARCHAR(20),
    trading_account   VARCHAR(32),
    is_active         BOOLEAN DEFAULT TRUE,
    max_order_value   DOUBLE
);

-- Indexes for common queries
CREATE INDEX IF NOT EXISTS idx_sec_underlying ON security_master(underlying_symbol);
CREATE INDEX IF NOT EXISTS idx_sec_type       ON security_master(security_type);
CREATE INDEX IF NOT EXISTS idx_sec_active     ON security_master(is_active);
CREATE INDEX IF NOT EXISTS idx_cust_active    ON customer_master(is_active);
CREATE INDEX IF NOT EXISTS idx_cust_type      ON customer_master(customer_type);
