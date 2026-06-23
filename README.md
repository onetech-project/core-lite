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
| account-service | 8081 | Account lifecycle, balance management |
| transaction-service | 8082 | Transfer processing, idempotency, outbox pattern |
| fraud-service | 8083 | Rule-based fraud evaluation |
| reporting-service | 8084 | Elasticsearch indexing, transaction search |
| notification-service | 8085 | Kafka consumers, notification deduplication |
| web-frontend | 3000 | React dashboard for E2E testing |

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

# 4. Create Kafka topics
docker exec kafka kafka-topics --create --topic trx.created --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic trx.evaluated --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic trx.completed --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic account.events --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic fraud.alerts --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
```

### Access

- **Frontend:** http://localhost:3000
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

## How to Deploy

### Environment Configuration

1. Copy `.env.example` to `.env`
2. Update variables for your environment:
   - `POSTGRES_USER` / `POSTGRES_PASSWORD` — database credentials
   - `KAFKA_CLUSTER_ID` — unique Kafka cluster ID
   - Service ports (default: 8080-8085, 3000)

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
