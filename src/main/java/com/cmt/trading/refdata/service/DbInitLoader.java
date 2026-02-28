package com.cmt.trading.refdata.service;

import com.cmt.trading.refdata.entity.CustomerMaster;
import com.cmt.trading.refdata.entity.SecurityMaster;
import com.cmt.trading.refdata.repository.CustomerMasterRepository;
import com.cmt.trading.refdata.repository.SecurityMasterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * G3-M5 — DB-Init Loader.
 *
 * On application startup, loads reference data from CSV flat files into the
 * database (H2 in dev, any JPA-compatible DB in production).
 *
 * Expected files:
 *   data/security-master.csv   — SYMBOL,NAME,TYPE,EXCHANGE,CURRENCY,UNDERLYING,STRIKE,EXPIRY,OPTION_TYPE,IV,LOT_SIZE
 *   data/customer-master.csv   — CUSTOMER_ID,NAME,EMAIL,TYPE,TRADING_ACCOUNT,MAX_ORDER_VALUE
 *
 * If the files are missing, built-in seed data is inserted instead so the
 * application always boots with a usable dataset.
 */
@Component
@Order(1)
public class DbInitLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DbInitLoader.class);

    private final SecurityMasterRepository securityRepo;
    private final CustomerMasterRepository customerRepo;

    @Value("${refdata.security-file:data/security-master.csv}")
    private String securityFile;

    @Value("${refdata.customer-file:data/customer-master.csv}")
    private String customerFile;

    public DbInitLoader(SecurityMasterRepository securityRepo,
                         CustomerMasterRepository customerRepo) {
        this.securityRepo = securityRepo;
        this.customerRepo = customerRepo;
    }

    @Override
    public void run(String... args) {
        loadSecurities();
        loadCustomers();
    }

    // ============================================================ securities
    private void loadSecurities() {
        Path path = Paths.get(securityFile);
        List<SecurityMaster> records;

        if (Files.exists(path)) {
            records = parseSecurityFile(path);
            log.info("Loaded {} securities from file {}", records.size(), securityFile);
        } else {
            records = seedSecurities();
            log.info("Security file not found; seeded {} default records", records.size());
        }

        int saved = 0, errors = 0;
        for (SecurityMaster sm : records) {
            try {
                validateSecurity(sm);
                securityRepo.save(sm);
                saved++;
            } catch (Exception ex) {
                errors++;
                log.warn("Skipping invalid security [{}]: {}", sm.getSymbol(), ex.getMessage());
            }
        }
        log.info("Securities — saved={}, errors={}", saved, errors);
    }

    private List<SecurityMaster> parseSecurityFile(Path path) {
        List<SecurityMaster> list = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(path)) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split(",", -1);
                if (p.length < 11) { log.warn("Malformed security line: {}", line); continue; }

                SecurityMaster sm = new SecurityMaster();
                sm.setSymbol(p[0].trim().toUpperCase());
                sm.setName(p[1].trim());
                sm.setSecurityType(p[2].trim().toUpperCase());
                sm.setExchange(p[3].trim());
                sm.setCurrency(p[4].trim());
                sm.setUnderlyingSymbol(p[5].trim().isEmpty() ? null : p[5].trim().toUpperCase());
                sm.setStrikePrice(p[6].trim().isEmpty() ? null : new BigDecimal(p[6].trim()));
                sm.setExpiryDate(p[7].trim().isEmpty() ? null : LocalDate.parse(p[7].trim()));
                sm.setOptionType(p[8].trim().isEmpty() ? null : p[8].trim().toUpperCase());
                sm.setImpliedVolatility(p[9].trim().isEmpty() ? null : Double.parseDouble(p[9].trim()));
                sm.setLotSize(p[10].trim().isEmpty() ? 100 : Integer.parseInt(p[10].trim()));
                sm.setActive(true);
                list.add(sm);
            }
        } catch (IOException ex) {
            log.error("Error reading security file: {}", ex.getMessage());
        }
        return list;
    }

    // ============================================================ customers
    private void loadCustomers() {
        Path path = Paths.get(customerFile);
        List<CustomerMaster> records;

        if (Files.exists(path)) {
            records = parseCustomerFile(path);
            log.info("Loaded {} customers from file {}", records.size(), customerFile);
        } else {
            records = seedCustomers();
            log.info("Customer file not found; seeded {} default records", records.size());
        }

        int saved = 0, errors = 0;
        for (CustomerMaster cm : records) {
            try {
                validateCustomer(cm);
                customerRepo.save(cm);
                saved++;
            } catch (Exception ex) {
                errors++;
                log.warn("Skipping invalid customer [{}]: {}", cm.getCustomerId(), ex.getMessage());
            }
        }
        log.info("Customers — saved={}, errors={}", saved, errors);
    }

    private List<CustomerMaster> parseCustomerFile(Path path) {
        List<CustomerMaster> list = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(path)) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split(",", -1);
                if (p.length < 6) { log.warn("Malformed customer line: {}", line); continue; }

                CustomerMaster cm = new CustomerMaster();
                cm.setCustomerId(p[0].trim());
                cm.setName(p[1].trim());
                cm.setEmail(p[2].trim());
                cm.setCustomerType(p[3].trim().toUpperCase());
                cm.setTradingAccount(p[4].trim());
                cm.setMaxOrderValue(p[5].trim().isEmpty() ? null : new BigDecimal(p[5].trim()));
                cm.setActive(true);
                list.add(cm);
            }
        } catch (IOException ex) {
            log.error("Error reading customer file: {}", ex.getMessage());
        }
        return list;
    }

    // ========================================================= validations
    private void validateSecurity(SecurityMaster sm) {
        if (sm.getSymbol() == null || sm.getSymbol().isBlank())
            throw new IllegalArgumentException("Symbol is blank");
        if (sm.getName() == null || sm.getName().isBlank())
            throw new IllegalArgumentException("Name is blank");
        if (sm.getSecurityType() == null)
            throw new IllegalArgumentException("Security type is null");
        if (sm.getStrikePrice() != null && sm.getStrikePrice().signum() < 0)
            throw new IllegalArgumentException("Negative strike price");
    }

    private void validateCustomer(CustomerMaster cm) {
        if (cm.getCustomerId() == null || cm.getCustomerId().isBlank())
            throw new IllegalArgumentException("Customer ID is blank");
        if (cm.getName() == null || cm.getName().isBlank())
            throw new IllegalArgumentException("Name is blank");
    }

    // ============================================================ seed data
    private List<SecurityMaster> seedSecurities() {
        List<SecurityMaster> list = new ArrayList<>();

        // --- Equities ---
        list.add(equity("AAPL", "Apple Inc.", "NASDAQ", "USD"));
        list.add(equity("MSFT", "Microsoft Corp.", "NASDAQ", "USD"));
        list.add(equity("GOOGL", "Alphabet Inc.", "NASDAQ", "USD"));
        list.add(equity("AMZN", "Amazon.com Inc.", "NASDAQ", "USD"));
        list.add(equity("TSLA", "Tesla Inc.", "NASDAQ", "USD"));

        // --- Options on AAPL ---
        list.add(option("AAPL-C-190-20260620", "AAPL Call 190 Jun26", "AAPL",
                new BigDecimal("190"), LocalDate.of(2026, 6, 20), "CALL", 0.22));
        list.add(option("AAPL-P-175-20260620", "AAPL Put 175 Jun26", "AAPL",
                new BigDecimal("175"), LocalDate.of(2026, 6, 20), "PUT", 0.24));
        list.add(option("AAPL-C-200-20260918", "AAPL Call 200 Sep26", "AAPL",
                new BigDecimal("200"), LocalDate.of(2026, 9, 18), "CALL", 0.25));

        // --- Options on MSFT ---
        list.add(option("MSFT-C-420-20260620", "MSFT Call 420 Jun26", "MSFT",
                new BigDecimal("420"), LocalDate.of(2026, 6, 20), "CALL", 0.20));
        list.add(option("MSFT-P-400-20260918", "MSFT Put 400 Sep26", "MSFT",
                new BigDecimal("400"), LocalDate.of(2026, 9, 18), "PUT", 0.21));

        // --- Options on TSLA ---
        list.add(option("TSLA-C-250-20260620", "TSLA Call 250 Jun26", "TSLA",
                new BigDecimal("250"), LocalDate.of(2026, 6, 20), "CALL", 0.50));

        return list;
    }

    private SecurityMaster equity(String sym, String name, String exch, String ccy) {
        SecurityMaster sm = new SecurityMaster();
        sm.setSymbol(sym); sm.setName(name); sm.setSecurityType("EQUITY");
        sm.setExchange(exch); sm.setCurrency(ccy); sm.setLotSize(1); sm.setActive(true);
        return sm;
    }

    private SecurityMaster option(String sym, String name, String underlying,
                                   BigDecimal strike, LocalDate expiry,
                                   String optType, double iv) {
        SecurityMaster sm = new SecurityMaster();
        sm.setSymbol(sym); sm.setName(name); sm.setSecurityType("OPTION_" + optType);
        sm.setExchange("NASDAQ"); sm.setCurrency("USD");
        sm.setUnderlyingSymbol(underlying); sm.setStrikePrice(strike);
        sm.setExpiryDate(expiry); sm.setOptionType(optType);
        sm.setImpliedVolatility(iv); sm.setLotSize(100); sm.setActive(true);
        return sm;
    }

    private List<CustomerMaster> seedCustomers() {
        List<CustomerMaster> list = new ArrayList<>();
        list.add(customer("CUST001", "Alice Johnson", "alice@example.com", "RETAIL", "ACC-001", 100000));
        list.add(customer("CUST002", "Bob Smith", "bob@example.com", "RETAIL", "ACC-002", 50000));
        list.add(customer("INST001", "Hedge Fund Alpha", "ops@hfalpha.com", "INSTITUTIONAL", "ACC-100", 10000000));
        list.add(customer("MM001", "MarketMaker One", "mm1@trading.com", "MARKET_MAKER", "ACC-200", 50000000));
        return list;
    }

    private CustomerMaster customer(String id, String name, String email,
                                     String type, String account, double maxOrder) {
        CustomerMaster cm = new CustomerMaster();
        cm.setCustomerId(id); cm.setName(name); cm.setEmail(email);
        cm.setCustomerType(type); cm.setTradingAccount(account);
        cm.setMaxOrderValue(BigDecimal.valueOf(maxOrder)); cm.setActive(true);
        return cm;
    }
}
