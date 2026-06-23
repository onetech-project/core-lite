# CoreLite — Real-time Transaction Processing & Fraud Detection

> **Showcase Project** | Spring Boot · Kafka · Redis · Elasticsearch · PostgreSQL · Docker · React JS

---

## Table of Contents

1. [Product Requirements](#1-product-requirements)
2. [System Architecture](#2-system-architecture)
3. [Service Breakdown](#3-service-breakdown)
4. [Data Architecture](#4-data-architecture)
5. [Tech Showcase Mapping](#5-tech-showcase-mapping)

---

## 1. Product Requirements

### 1.1 Overview

CoreLite is a lite-scale banking backend that simulates core transaction processing and fraud detection. Goal: showcase backend engineering competencies in the banking domain — not a production-grade core banking system.

### 1.2 Scope

| In Scope                               | Out of Scope                              |
| -------------------------------------- | ----------------------------------------- |
| Account & balance management           | Mobile app                                |
| Debit/credit transaction processing    | Full KYC flow                             |
| Real-time fraud detection (rule-based) | Core banking integration (BI-FAST, SKNBI) |
| Mutation history & reporting           | Multi-currency                            |
| Notification (email/push placeholder)  | Regulatory reporting                      |
| Web frontend (E2E testing dashboard)   | Production-grade UI/UX                    |

### 1.3 User Stories

#### Account Management

- `US-01` User can open a new account with an initial deposit
- `US-02` User can view real-time balance
- `US-03` User can view transaction history with filters (date, category, merchant, amount)

#### Transaction Processing

- `US-04` User can transfer funds between accounts
- `US-05` Every transaction is processed idempotently — duplicate requests are rejected
- `US-06` Balance updates are atomic — no race conditions allowed
- `US-07` User receives a notification on every successful or failed transaction

#### Fraud Detection

- `US-08` System detects velocity anomaly (>5 transactions within 1 minute)
- `US-09` System detects amount anomaly (amount > 3× 30-day average)
- `US-10` System detects geo anomaly (different IP location within <10 minutes)
- `US-11` Flagged transactions enter a manual review queue — not auto-blocked
- `US-12` Fraud officer can search and filter flagged transactions

#### Reporting

- `US-13` Generate daily mutation report (EOD batch)
- `US-14` Running balance per account (immutable audit trail)
- `US-15` Top spending categories per account (last 30 days)

### 1.4 Non-Functional Requirements

| Category         | Target                                        |
| ---------------- | --------------------------------------------- |
| Throughput       | 500 TPS (transfers)                           |
| Latency          | p95 < 300ms for balance reads                 |
| Fraud evaluation | < 100ms (async, non-blocking)                 |
| Audit trail      | Immutable, queryable up to 7 years            |
| Idempotency      | Duplicate requests within 24h always rejected |

---

## 2. System Architecture

### 2.1 High-Level Diagram

```
  ┌─────────────────────────────────────┐
  │      Web Frontend (React JS)        │
  │  Dashboard · Transfer · Fraud Review│
  └──────────────────┬──────────────────┘
                     │ HTTP
  ┌──────────────────▼──────────────────┐
  │              API Gateway            │
  │         (Spring Cloud Gateway)      │
  └──┬──────────┬──────────┬────────┬───┘
     │          │          │        │
     ▼          ▼          ▼        ▼
┌─────────┐ ┌───────┐ ┌───────┐ ┌──────────┐ ┌───────────┐
│ account │ │  trx  │ │ fraud │ │  notif   │ │ reporting │
│ service │ │service│ │service│ │ service  │ │  service  │
└────┬────┘ └───┬───┘ └───┬───┘ └────┬─────┘ └─────┬─────┘
     │          │          │          │              │
     └──────────────────┬─────────────────────────────┘
                        │
             ┌──────────▼──────────┐
             │    Apache Kafka     │
             │     (KRaft mode)    │
             └──────────┬──────────┘
                        │
       ┌────────────────┼────────────────┐
       ▼                ▼                ▼
 ┌──────────┐    ┌───────────┐    ┌──────────────┐
 │PostgreSQL│    │   Redis   │    │Elasticsearch │
 │(per svc) │    │           │    │              │
 └──────────┘    └───────────┘    └──────────────┘
```

### 2.2 Communication Patterns

| Pattern                  | Used For                                                             |
| ------------------------ | -------------------------------------------------------------------- |
| **Sync (REST)**          | Client → API Gateway → Service (balance reads, transfer initiation)  |
| **Async (Kafka)**        | Service → Service (fraud evaluation, notification, audit, reporting) |
| **Read-Through Cache**   | Balance read: check Redis first, fallback to DB                      |
| **Transactional Outbox** | Guarantee event publish only after DB commit succeeds                |

### 2.3 Kafka Topics

| Topic            | Producer        | Consumer(s)                      | Retention |
| ---------------- | --------------- | -------------------------------- | --------- |
| `trx.created`    | trx-service     | fraud-service, audit-service     | 7 days    |
| `trx.evaluated`  | fraud-service   | trx-service, notif-service       | 7 days    |
| `trx.completed`  | trx-service     | notif-service, reporting-service | 7 days    |
| `account.events` | account-service | audit-service                    | 30 days   |
| `fraud.alerts`   | fraud-service   | notif-service, audit-service     | 30 days   |

---

## 3. Service Breakdown

### 3.1 Web Frontend (E2E Testing Dashboard)

**Responsibilities:** UI to trigger all end-to-end flows — not a production UI, purely for demo & testing

**Stack:** React · Vite · Tailwind CSS · shadcn/ui

**Pages:**

```
/                    → Dashboard: balance, recent transactions, fraud alert count
/transfer            → Transfer form (test idempotency, fraud triggers)
/transactions        → Mutation history + search by merchant/description (ES-powered)
/fraud               → Flagged transactions, manual review queue
/accounts/new        → Open a new account
```

**Key Demo Scenarios:**

| Scenario                         | What It Proves                      |
| -------------------------------- | ----------------------------------- |
| Submit the same transfer twice   | Redis idempotency key rejection     |
| 6 transfers in under 60 seconds  | Velocity fraud rule (Redis INCR)    |
| Search mutation by merchant name | Elasticsearch full-text query       |
| View running balance per account | PostgreSQL window function          |
| Watch transaction status change  | Kafka async flow visible end-to-end |

**Implementation Notes:**

- No auth complexity — hardcoded `accountId` per env, sufficient for demo
- 3-second polling for status updates — no WebSocket needed
- All requests proxied to API Gateway at port 8080

---

### 3.2 Account Service

**Responsibilities:** Account lifecycle, balance management, mutation query

**Stack:** Spring Boot · PostgreSQL · Redis

**Key Endpoints:**

```
POST   /accounts                    # Open new account
GET    /accounts/{id}/balance       # Real-time balance (Redis cache)
GET    /accounts/{id}/transactions  # Paginated mutation history with filters
GET    /accounts/{id}/statement     # Trigger statement generation (reporting-service)
```

**Spring IoC Showcase — Strategy Pattern:**

```java
// Each account type is a separate injectable bean
public interface AccountTypeStrategy {
    BigDecimal calculateInterest(Account account);
    boolean isTransactionAllowed(TransactionRequest req);
}

@Service("savingsStrategy")
public class SavingsAccountStrategy implements AccountTypeStrategy { ... }

@Service("currentStrategy")
public class CurrentAccountStrategy implements AccountTypeStrategy { ... }

@Service
public class AccountService {
    private final Map<String, AccountTypeStrategy> strategies;

    // Spring auto-wires all implementations into the map — IoC in action
    public AccountService(Map<String, AccountTypeStrategy> strategies) {
        this.strategies = strategies;
    }

    public void processRule(String accountType, Account account) {
        strategies.get(accountType + "Strategy").isTransactionAllowed(...);
    }
}
```

**Redis Caching Strategy:**

- Key: `balance:{accountId}` → TTL 30s
- Pattern: **Read-through** — cache miss → query DB → populate cache
- Invalidation: on every successful transaction → `DEL balance:{accountId}`
- Idempotency key: `idempotency:{clientRef}` → TTL 24h

---

### 3.3 Transaction Service

**Responsibilities:** Transfer processing, idempotency guard, outbox event producer

**Stack:** Spring Boot · PostgreSQL · Redis · Kafka Producer

**Key Endpoints:**

```
POST   /transactions/transfer       # Initiate transfer
GET    /transactions/{id}           # Get transaction status
POST   /transactions/{id}/retry     # Retry a failed transaction
```

**Processing Flow:**

```
Client → POST /transfer
  → Check idempotency key (Redis) — reject if exists
  → Validate balance (SELECT FOR UPDATE)
  → Insert trx record + event_outbox row (single DB transaction)
  → Outbox worker publishes to Kafka `trx.created`
  → fraud-service evaluates asynchronously
  → On APPROVED: debit/credit balance, publish `trx.completed`
  → On FLAGGED:  hold transaction, publish `fraud.alerts`
```

**Advanced SQL Showcase:**

```sql
-- Running balance per account (window function)
SELECT
    t.id,
    t.amount,
    t.type,
    t.created_at,
    SUM(
        CASE WHEN t.type = 'CREDIT' THEN t.amount
             ELSE -t.amount END
    ) OVER (
        PARTITION BY t.account_id
        ORDER BY t.created_at
        ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
    ) AS running_balance
FROM transactions t
WHERE t.account_id = :accountId
ORDER BY t.created_at;

-- Daily cashflow summary with volume ranking (CTE + RANK)
WITH daily_flow AS (
    SELECT
        account_id,
        DATE(created_at)                                              AS trx_date,
        SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END)        AS total_credit,
        SUM(CASE WHEN type = 'DEBIT'  THEN amount ELSE 0 END)        AS total_debit,
        COUNT(*)                                                       AS trx_count
    FROM transactions
    WHERE status = 'COMPLETED'
      AND created_at >= NOW() - INTERVAL '30 days'
    GROUP BY account_id, DATE(created_at)
),
avg_daily AS (
    SELECT account_id, AVG(total_credit + total_debit) AS avg_daily_volume
    FROM daily_flow
    GROUP BY account_id
)
SELECT
    df.*,
    ad.avg_daily_volume,
    RANK() OVER (PARTITION BY df.trx_date ORDER BY (df.total_credit + df.total_debit) DESC) AS volume_rank
FROM daily_flow df
JOIN avg_daily ad ON df.account_id = ad.account_id;
```

---

### 3.4 Fraud Service

**Responsibilities:** Rule-based fraud evaluation, flag management

**Stack:** Spring Boot · Redis · Kafka Consumer/Producer

**Spring IoC Showcase — Rule Engine:**

```java
public interface FraudRule {
    String getRuleName();
    FraudEvaluation evaluate(TransactionEvent event);
}

@Component
public class VelocityCheckRule implements FraudRule {
    // Flag if > 5 transactions within 60s
    // Uses Redis INCR + EXPIRE as atomic counter
}

@Component
public class AmountAnomalyRule implements FraudRule {
    // Flag if amount > 3× 30-day average
    // Average fetched from PostgreSQL, cached in Redis (TTL 1h)
}

@Component
public class GeoAnomalyRule implements FraudRule {
    // Flag if IP geolocation changes within < 10 minutes
    // Last known IP stored in Redis (TTL 10m)
}

@Service
public class FraudEvaluationService {
    private final List<FraudRule> rules; // Spring injects all FraudRule beans automatically

    public FraudDecision evaluate(TransactionEvent event) {
        return rules.stream()
            .map(rule -> rule.evaluate(event))
            .filter(FraudEvaluation::isFlagged)
            .findFirst()
            .map(e -> FraudDecision.flag(e.getReason()))
            .orElse(FraudDecision.approve());
    }
}
```

**Java Stream Showcase — EOD Batch Processing:**

```java
// Group all completed transactions by account, compute risk summary per account
public List<AccountRiskSummary> processEndOfDay(LocalDate date) {
    return transactionRepository.findByDate(date).stream()
        .filter(t -> t.getStatus() == TransactionStatus.COMPLETED)
        .collect(Collectors.groupingBy(Transaction::getAccountId))
        .entrySet().stream()
        .map(entry -> {
            List<Transaction> txns = entry.getValue();
            double avgAmount = txns.stream()
                .mapToDouble(t -> t.getAmount().doubleValue())
                .average().orElse(0);
            long flaggedCount = txns.stream()
                .filter(t -> t.getFraudScore() > 0.7)
                .count();
            return new AccountRiskSummary(entry.getKey(), avgAmount, flaggedCount);
        })
        .sorted(Comparator.comparingLong(AccountRiskSummary::getFlaggedCount).reversed())
        .collect(Collectors.toList());
}
```

---

### 3.5 Reporting Service

**Responsibilities:** Mutation statements, EOD batch reports, audit log export

**Stack:** Spring Boot · PostgreSQL (read replica) · Elasticsearch · Kafka Consumer

**Elasticsearch Showcase — Index Mapping:**

```json
{
  "mappings": {
    "properties": {
      "transactionId": { "type": "keyword" },
      "accountId": { "type": "keyword" },
      "amount": { "type": "double" },
      "type": { "type": "keyword" },
      "status": { "type": "keyword" },
      "merchantName": { "type": "text", "analyzer": "standard" },
      "category": { "type": "keyword" },
      "description": { "type": "text" },
      "createdAt": { "type": "date" },
      "fraudScore": { "type": "float" }
    }
  }
}
```

**Elasticsearch Showcase — Spending Aggregation Query:**

```json
{
  "query": {
    "bool": {
      "filter": [
        { "term": { "accountId": "ACC-001" } },
        { "range": { "createdAt": { "gte": "now-30d" } } },
        { "term": { "status": "COMPLETED" } }
      ]
    }
  },
  "aggs": {
    "by_category": {
      "terms": { "field": "category", "size": 10 },
      "aggs": {
        "total_spent": { "sum": { "field": "amount" } },
        "avg_amount": { "avg": { "field": "amount" } }
      }
    }
  }
}
```

---

### 3.6 Notification Service

**Responsibilities:** Push/email notification dispatch, delivery deduplication

**Stack:** Spring Boot · Kafka Consumer · Redis

Consumes `trx.completed` and `fraud.alerts`. Redis is used to deduplicate notifications within a 5-minute window — prevents double-sending on Kafka redelivery.

---

## 4. Data Architecture

### 4.1 PostgreSQL — Per-Service Schema

**account-service DB:**

```sql
CREATE TABLE accounts (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_number  VARCHAR(20) UNIQUE NOT NULL,
    account_type    VARCHAR(20) NOT NULL,       -- SAVINGS, CURRENT
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    balance         NUMERIC(15,2) NOT NULL DEFAULT 0,
    currency        VARCHAR(3) NOT NULL DEFAULT 'IDR',
    version         BIGINT NOT NULL DEFAULT 0,  -- optimistic locking
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

**transaction-service DB:**

```sql
CREATE TABLE transactions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id      UUID NOT NULL,
    ref_number      VARCHAR(50) UNIQUE NOT NULL,
    type            VARCHAR(10) NOT NULL,        -- DEBIT, CREDIT
    amount          NUMERIC(15,2) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    fraud_score     FLOAT,
    merchant_name   VARCHAR(200),
    category        VARCHAR(50),
    description     TEXT,
    metadata        JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_trx_account_created ON transactions(account_id, created_at DESC);
CREATE INDEX idx_trx_pending ON transactions(status) WHERE status = 'PENDING';

-- Transactional outbox: written atomically with the transaction record
CREATE TABLE event_outbox (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic           VARCHAR(100) NOT NULL,
    payload         JSONB NOT NULL,
    published       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_outbox_unpublished ON event_outbox(created_at) WHERE published = FALSE;
```

### 4.2 Redis Key Schema

```
# Balance cache
balance:{accountId}                → String (NUMERIC)      TTL: 30s

# Idempotency guard
idempotency:{clientRef}            → String (trxId)        TTL: 24h

# Fraud: velocity counter
fraud:velocity:{accountId}         → String (INCR counter) TTL: 60s

# Fraud: last known IP + coordinates
fraud:lastip:{accountId}           → String (IP+coords)    TTL: 10m

# Fraud: amount baseline cache
fraud:avg_amount:{accountId}       → String (FLOAT)        TTL: 1h

# Notification deduplication
notif:sent:{accountId}:{trxId}     → String (1)            TTL: 5m
```

### 4.3 Elasticsearch Index Strategy

| Index                    | Data                               | Retention            |
| ------------------------ | ---------------------------------- | -------------------- |
| `transactions-{yyyy.MM}` | All completed transactions         | 13 months (rollover) |
| `fraud-alerts-{yyyy.MM}` | Flagged transactions + reason      | 7 years              |
| `audit-log-{yyyy.MM}`    | Account events (open/close/update) | 7 years              |

---

## 5. Tech Showcase Mapping

| Point                | Where                                         | Evidence                                                                                                                       |
| -------------------- | --------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------ |
| **Spring IoC**       | account-service, fraud-service                | `AccountTypeStrategy` injected as `Map<String, Bean>`, `FraudRule` injected as `List<Bean>`, `@PostConstruct` for rule warm-up |
| **Java Stream**      | fraud-service EOD batch                       | `groupingBy` → `map` → `filter` → `sorted` → `collect` pipeline in `processEndOfDay()`                                         |
| **Advanced SQL**     | transaction-service                           | Running balance via `SUM() OVER`, daily cashflow CTE, `RANK()` for volume ranking                                              |
| **Containerization** | docker-compose.yml                            | 6 services (incl. frontend) + per-service PostgreSQL + Redis + Kafka KRaft + Elasticsearch                                     |
| **Kafka**            | trx-service → fraud-service → notif-service   | 5 topics, transactional outbox pattern, isolated consumer group per service                                                    |
| **Redis**            | account-service, fraud-service, notif-service | Read-through balance cache, TTL idempotency, INCR velocity counter, dedup window                                               |
| **Elasticsearch**    | reporting-service                             | Full-text mutation search, spending category aggregation, time-based index rollover                                            |

---

## Appendix — Service Port Map

| Service              | Port | DB Port |
| -------------------- | ---- | ------- |
| web-frontend         | 3000 | —       |
| api-gateway          | 8080 | —       |
| account-service      | 8081 | 5432    |
| transaction-service  | 8082 | 5433    |
| fraud-service        | 8083 | 5434    |
| reporting-service    | 8084 | 5435    |
| notification-service | 8085 | —       |
| Redis                | —    | 6379    |
| Kafka                | —    | 9092    |
| Elasticsearch        | —    | 9200    |
