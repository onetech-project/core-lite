# CoreLite — Real-time Transaction Processing & Fraud Detection

> **Showcase Project** | Spring Boot · Kafka · Redis · Elasticsearch · PostgreSQL · Docker · React

---

## Stack

| Layer | Technology |
|-------|-----------|
| **Backend** | Spring Boot 3.2, Spring Cloud Gateway 2023.0 |
| **Messaging** | Apache Kafka (KRaft mode) |
| **Cache** | Redis 7 |
| **Databases** | PostgreSQL 16 (per-service) |
| **Search** | Elasticsearch 8.12 |
| **Frontend** | React 18, Vite, Tailwind CSS |
| **Infrastructure** | Docker Compose |

### Services

| Service | Port | Responsibility |
|---------|------|----------------|
| api-gateway | 8080 | Request routing to microservices |
| account-service | 8081 | Account lifecycle, balance management, amount locking |
| transaction-service | 8082 | Transfer processing, idempotency, outbox pattern |
| fraud-service | 8083 | Rule-based fraud evaluation, alert storage |
| reporting-service | 8084 | Elasticsearch indexing, transaction search |
| notification-service | 8085 | Notification persistence, Kafka consumers |
| web-frontend | 3000 | React dashboard with notifications |

### Databases

| Database | Service | Purpose |
|----------|---------|---------|
| account_db | account-service | Account data, balances, locked amounts |
| transaction_db | transaction-service | Transaction records, outbox events |
| fraud_db | fraud-service | Fraud alerts |
| reporting_db | reporting-service | Reporting data |
| notification_db | notification-service | Notification storage |

---

## Features

### Account Management
- Create new accounts (SAVINGS / CURRENT)
- View account balance with real-time auto-refresh
- Account list with balance and status display
- Available balance = balance - locked balance

### Transfer Processing
- Transfer funds between accounts
- Source account selection (dropdown with balance display)
- Receiver name, category, description fields
- Idempotency via client reference (24h TTL)
- Atomic balance updates with optimistic locking

### Balance Locking (Two-Phase Commit)
1. **Lock** — Amount is locked on source account when transfer is initiated (PENDING)
2. **Complete** — Amount debited from source, credited to destination (COMPLETED)
3. **Refund** — Locked amount released back to source (FLAGGED)

### Fraud Detection
- **Velocity Check** — Flags >5 transactions within 60 seconds per account
- **Amount Anomaly** — Detects amounts >3x 30-day average
- **Geo Anomaly** — Detects different IP locations within <10 minutes
- Flagged transactions enter review queue (not auto-blocked)

### Fraud Review Queue
- View all pending fraud alerts
- Approve or dismiss flagged transactions
- Alert details: rule, reason, risk score, timestamp

### Notifications
- Real-time notification bell in navbar with unread badge
- Browser notifications via Web Notification API
- Transaction completion notifications
- Fraud alert notifications
- Mark as read / unread status
- Auto-refresh every 5 seconds

### Reporting (Elasticsearch)
- Full-text search by receiver name
- Spending analysis by category
- Transaction indexing from Kafka events
- Searchable transaction history

### Transaction History
- View all transactions for any account
- Shows both DEBIT (outgoing) and CREDIT (incoming) transactions
- Search by receiver name
- Status display: PENDING, COMPLETED, FLAGGED

---

## Architecture

### Transaction Flow

```
User → Frontend → API Gateway → Transaction Service
  ↓
1. Lock amount on source account (HTTP → Account Service)
2. Create transaction record (PENDING)
3. Create outbox event (trx.created)
  ↓
OutboxPublisher → Kafka (trx.created)
  ↓
Fraud Service → Evaluate fraud rules
  ↓
  ├─ APPROVED → Kafka (trx.evaluated) → Transaction Service
  │   → Complete transfer (HTTP → Account Service)
  │   → Publish trx.completed → Notification Service
  │   → Index to Elasticsearch → Reporting Service
  │
  └─ FLAGGED → Kafka (trx.evaluated) → Transaction Service
      → Refund source account (HTTP → Account Service)
      → Publish fraud.alerts → Notification Service
      → Store fraud alert → Fraud Service
```

### Outbox Pattern
- Transaction record and outbox event are created atomically
- OutboxPublisher polls every 1 second for unpublished events
- Ensures at-least-once delivery to Kafka

---

## How to Run

### Prerequisites

- Docker & Docker Compose
- Node.js 20+ (for local frontend dev)

### Quick Start

```bash
# 1. Clone the repo
git clone <repo-url>
cd core-lite

# 2. Copy environment config
cp .env.example .env

# 3. Start all services
docker-compose up -d --build
```

Kafka topics are auto-created on first produce/consume — no manual setup needed.

### Access

- **Frontend:** http://localhost:3001
- **API Gateway:** http://localhost:8080
- **Kafka:** localhost:9092
- **Redis:** localhost:6379
- **Elasticsearch:** http://localhost:9200

### Local Frontend Development

```bash
cd web-frontend
npm install
npm run dev
```

---

## API Endpoints

### Account Service (via Gateway: /accounts)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /accounts | List all accounts |
| POST | /accounts | Create new account |
| GET | /accounts/{id} | Get account details |
| GET | /accounts/{id}/balance | Get account balance |
| POST | /accounts/lock | Lock amount (internal) |
| POST | /accounts/unlock | Unlock amount (internal) |
| POST | /accounts/complete-transfer | Complete transfer (internal) |
| POST | /accounts/refund | Refund locked amount (internal) |

### Transaction Service (via Gateway: /transactions)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /transactions/transfer | Initiate transfer |
| GET | /transactions/{id} | Get transaction details |
| GET | /transactions/account/{id} | Get transactions for account |

### Fraud Service (via Gateway: /fraud)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /fraud/alerts | List fraud alerts (filter by status) |
| PATCH | /fraud/alerts/{id} | Update alert status |

### Reporting Service (via Gateway: /reporting)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /reporting/transactions/search | Search transactions in Elasticsearch |
| GET | /reporting/spending/{accountId} | Get spending by category |

### Notification Service (via Gateway: /notifications)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /notifications | List all notifications |
| GET | /notifications/account/{id} | Get notifications for account |
| PATCH | /notifications/{id}/read | Mark notification as read |

---

## How to Deploy

### Environment Configuration

1. Copy `.env.example` to `.env`
2. Update variables for your environment:
   - `POSTGRES_USER` / `POSTGRES_PASSWORD` — database credentials
   - `KAFKA_CLUSTER_ID` — unique Kafka cluster ID
   - Service ports (default: 8080-8085, 3001)

### Docker Deployment

```bash
# Build and start all services
docker-compose up -d --build

# Check service status
docker-compose ps

# View logs
docker-compose logs -f <service-name>

# Stop all services
docker-compose down

# Stop and remove volumes (full reset)
docker-compose down -v
```

### Service-Specific Configuration

Each service reads environment variables with sensible defaults. Override via `.env`:

| Variable | Default | Description |
|----------|---------|-------------|
| `POSTGRES_HOST` | per-service | PostgreSQL hostname |
| `POSTGRES_USER` | postgres | Database username |
| `POSTGRES_PASSWORD` | postgres | Database password |
| `REDIS_HOST` | redis | Redis hostname |
| `REDIS_PORT` | 6379 | Redis port |
| `KAFKA_BOOTSTRAP_SERVERS` | kafka:9092 | Kafka broker list |
| `ELASTICSEARCH_HOST` | elasticsearch | Elasticsearch hostname |
| `ELASTICSEARCH_PORT` | 9200 | Elasticsearch port |

### Production Notes

- Change `POSTGRES_PASSWORD` and `KAFKA_CLUSTER_ID` before deploying
- Elasticsearch `xpack.security.enabled=false` is for dev only — enable in production
- Kafka runs in single-node KRaft mode — scale for production
- Frontend is served via nginx in production (Docker image)
