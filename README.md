<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.2.2-6DB33F?logo=springboot&logoColor=white" />
  <img src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white" />
  <img src="https://img.shields.io/badge/WebSocket-Real--Time-blueviolet?logo=websocket" />
  <img src="https://img.shields.io/badge/Black--Scholes-Options%20Pricing-ff6f00" />
  <img src="https://img.shields.io/badge/Prometheus-Metrics-E6522C?logo=prometheus&logoColor=white" />
  <img src="https://img.shields.io/badge/License-MIT-green" />
</p>

# ⚡ G3 Trading Platform

> **Real-time market data ingestion, options pricing, and reference data microservice built for low-latency trading workflows.**

A production-grade Spring Boot microservice that ingests live market data (via Finnhub API or simulated feeds), pushes real-time price updates over WebSocket, prices European options using a numerically-stable Black–Scholes engine with full Greeks, and exposes Prometheus-ready observability — all in a single deployable JAR.

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        G3 Trading Platform                         │
├─────────────┬──────────────┬──────────────┬─────────────────────────┤
│  G3-M1      │   G3-M2      │   G3-M3      │   G3-M4                │
│  Market     │   In-Memory  │   Black-     │   Trade-Driven         │
│  Data       │   Store +    │   Scholes    │   Pricing              │
│  Ingestion  │   WebSocket  │   Engine     │   Pipeline             │
├─────────────┴──────────────┴──────────────┴─────────────────────────┤
│  G3-M5: Reference Data (JPA + Caffeine)  │  G3-M6: Observability  │
├──────────────────────────────────────────┴──────────────────────────┤
│              MiniFIX Protocol Adapters (FIX 4.2/4.4)               │
└─────────────────────────────────────────────────────────────────────┘
```

**Event-Driven Flow:**
```
Data Source ──▶ MarketDataUpdatedEvent ──▶ Store ──▶ WebSocket ──▶ Browser
                      │                                │
                      ▼                                ▼
               PricingBridge ──▶ BlackScholes ──▶ OptionPriceUpdatedEvent
```

---

## 📦 Modules

| Module | Component | Description |
|--------|-----------|-------------|
| **G3-M1** | Market Data Ingestion | Triple-source poller: **Live API** (Finnhub), **Simulated** (Gaussian random-walk), **File** (CSV with delta detection) |
| **G3-M2** | Store + WebSocket | O(1) `ConcurrentHashMap` store with real-time push via `/ws/marketdata` — subscribe, unsubscribe, snapshot |
| **G3-M3** | Black–Scholes Engine | Numerically-stable BS implementation with d-clamping (±10), near-expiry guards, Abramowitz & Stegun CDF. Full Greeks: Δ, Γ, Θ, ν, ρ |
| **G3-M4** | Trade-Driven Pricing | Every market tick triggers option repricing with 100ms throttle buffer — no redundant computations |
| **G3-M5** | Reference Data | JPA entities (`SecurityMaster`, `CustomerMaster`), Caffeine cache (10min TTL, 10K entries), CSV bootstrap |
| **G3-M6** | Observability | Micrometer timers/counters/gauges → Prometheus, bounded dead-letter queue, health endpoints |
| **MiniFIX** | Protocol Adapters | Placeholder adapters for FIX W/X (market data), FIX 8 (execution reports), order validation — ready for MiniFIX integration |

---

## 🚀 Quick Start

### Prerequisites
- **Java 17+** (tested on JDK 21)
- **Maven 3.8+**

### Run (zero config)
```bash
mvn clean package -DskipTests
java -jar target/group3-marketdata-pricing-1.0.0-SNAPSHOT.jar
```

Open **http://localhost:8083** — the dashboard auto-connects via WebSocket and displays live-updating prices with flash effects.

### Data Source Modes

Switch in `application.properties`:

| Mode | Config | Description |
|------|--------|-------------|
| **Simulated** (default) | `marketdata.source=simulated` | Random-walk from seed prices, 8 symbols, ticks every 2s. Zero external deps. |
| **Live** | `marketdata.source=live` | Real-time quotes from [Finnhub](https://finnhub.io/register) free API. Set `marketdata.api.key=YOUR_KEY`. |
| **File** | `marketdata.source=file` | Polls `data/market-data.csv` every 5s with incremental delta detection. |

---

## 🖥️ Dashboard

Single-page dark-themed trading dashboard with 5 tabs:

| Tab | Features |
|-----|----------|
| **Market Data** | Real-time price cards with green/red flash on tick, bid/offer/last/close/spread table |
| **Options Pricing** | Interactive Black–Scholes calculator, live option repricing table with Greeks |
| **Reference Data** | Securities master (equities + options) and customer master tables |
| **MiniFIX Simulator** | Submit simulated FIX messages (market data, trades, orders) via JSON forms |
| **Observability** | Live metrics bars, dead-letter queue viewer, event log stream |

---

## 🔌 API Reference

### Market Data
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/marketdata` | All latest quotes |
| `GET` | `/api/v1/marketdata/{symbol}` | Single symbol quote |
| `GET` | `/api/v1/marketdata/source` | Active data source mode |
| `WS` | `/ws/marketdata` | Real-time WebSocket (subscribe/unsubscribe/snapshot) |

### Options Pricing
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/pricing/bs?spot=&strike=&t=&r=&vol=&type=` | Price a European option + Greeks |

### Reference Data
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/refdata/securities` | All securities |
| `GET` | `/api/v1/refdata/securities/{symbol}` | Single security |
| `GET` | `/api/v1/refdata/customers` | All customers |

### MiniFIX Simulator
| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/minifix/marketdata` | Inject simulated FIX market data |
| `POST` | `/api/v1/minifix/trade` | Inject simulated FIX trade |
| `POST` | `/api/v1/minifix/order` | Validate & process simulated order |

### Observability
| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/observability/metrics` | Custom metrics summary |
| `GET` | `/api/v1/observability/deadletters` | Dead-letter queue contents |
| `GET` | `/actuator/prometheus` | Prometheus scrape endpoint |
| `GET` | `/actuator/health` | Health check |
| `GET` | `/h2-console` | H2 database console (JDBC: `jdbc:h2:mem:group3db`) |

---

## ⚙️ Configuration

All tunables live in [`src/main/resources/application.properties`](src/main/resources/application.properties):

```properties
server.port=8083

# Data source: simulated | live | file
marketdata.source=simulated
marketdata.simulated.interval-ms=2000
marketdata.api.key=YOUR_FINNHUB_KEY
marketdata.api.symbols=AAPL,MSFT,GOOGL,AMZN,TSLA
marketdata.api.interval-ms=5000

# Pricing
pricing.throttle-ms=100
pricing.default-risk-free-rate=0.05
pricing.default-volatility=0.20
```

---

## 🧪 Tests

```bash
mvn test
```

- `BlackScholesEngineTest` — 16 tests: ATM/ITM/OTM calls & puts, all Greeks, edge cases (zero vol, near-expiry, deep ITM/OTM)
- `MarketDataFilePollerTest` — 8 tests: parsing, validation, delta detection, malformed input
- `MarketDataStoreTest` — 6 tests: upsert, snapshot, concurrent access
- `ReferenceDataServiceTest` — 6 tests: CRUD, cache, validation
- `Group3ApplicationTest` — context loads

---

## 📁 Project Structure

```
src/main/java/com/cmt/trading/
├── common/
│   ├── event/          # DomainEvent, EventBus, MarketDataUpdatedEvent, TradeExecutedEvent, OptionPriceUpdatedEvent
│   └── model/          # Quote (immutable record)
├── marketdata/
│   ├── poller/         # MarketDataFilePoller, SimulatedMarketDataPoller, LiveApiMarketDataPoller
│   ├── store/          # MarketDataStore, WebSocketHandler, RestController
│   └── observability/  # MarketDataMetrics, DeadLetterHandler, ObservabilityController
├── pricing/
│   ├── blackscholes/   # BlackScholesEngine, Input/Result records, RestController
│   └── tradedriven/    # TradeDrivenPricingService, MarketDataPricingBridge
├── refdata/
│   ├── entity/         # SecurityMaster, CustomerMaster (JPA)
│   ├── repository/     # Spring Data JPA repos
│   ├── service/        # ReferenceDataService (cached), DbInitLoader
│   ├── controller/     # REST endpoints
│   └── config/         # CacheConfig (Caffeine)
└── minifix/            # MiniFIXMarketDataAdapter, TradeAdapter, OrderService, SimulatorController
```

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| Framework | Spring Boot 3.2.2 |
| Language | Java 17 |
| Database | H2 (in-memory, swap for Postgres in prod) |
| ORM | Hibernate 6 / Spring Data JPA |
| Cache | Caffeine (10min TTL, 10K max) |
| Real-Time | Raw WebSocket (`/ws/marketdata`) |
| Metrics | Micrometer → Prometheus |
| Serialization | Jackson |
| Build | Maven |

---

## 📄 License

MIT License — use it, break it, trade with it.
