# CoreLite Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use compose:subagent (recommended) or compose:execute to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a real-time transaction processing and fraud detection system with React frontend, Spring Boot microservices, Kafka, Redis, PostgreSQL, and Elasticsearch.

**Architecture:** Microservices architecture with API Gateway, 5 backend services (account, transaction, fraud, reporting, notification), and a React dashboard. Event-driven communication via Kafka, caching with Redis, full-text search with Elasticsearch.

**Tech Stack:** Spring Boot, Spring Cloud Gateway, PostgreSQL, Redis, Apache Kafka (KRaft), Elasticsearch, React, Vite, Tailwind CSS, shadcn/ui, Docker Compose

---

## Task 1: Project Scaffolding & Docker Infrastructure

**Covers:** 2.1 (System Architecture), Appendix (Port Map)

**Files:**
- Create: `docker-compose.yml`
- Create: `.env`
- Create: `services/account-service/pom.xml`
- Create: `services/transaction-service/pom.xml`
- Create: `services/fraud-service/pom.xml`
- Create: `services/reporting-service/pom.xml`
- Create: `services/notification-service/pom.xml`
- Create: `services/api-gateway/pom.xml`
- Create: `web-frontend/package.json`

- [ ] **Step 1: Create Docker Compose with all infrastructure services**

```yaml
# docker-compose.yml
version: '3.8'

services:
  # Infrastructure
  postgres-account:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: account_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
    volumes:
      - postgres-account-data:/var/lib/postgresql/data

  postgres-transaction:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: transaction_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5433:5432"
    volumes:
      - postgres-transaction-data:/var/lib/postgresql/data

  postgres-fraud:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: fraud_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5434:5432"
    volumes:
      - postgres-fraud-data:/var/lib/postgresql/data

  postgres-reporting:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: reporting_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5435:5432"
    volumes:
      - postgres-reporting-data:/var/lib/postgresql/data

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data

  kafka:
    image: confluentinc/cp-kafka:7.6.0
    ports:
      - "9092:9092"
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_LISTENERS: PLAINTEXT://0.0.0.0:9092,CONTROLLER://0.0.0.0:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@localhost:9093
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
      CLUSTER_ID: 'MkU3OEVBNTcwNTJENDM2Qk'

  elasticsearch:
    image: elasticsearch:8.12.0
    ports:
      - "9200:9200"
    environment:
      - discovery.type=single-node
      - xpack.security.enabled=false
      - ES_JAVA_OPTS=-Xms512m -Xmx512m
    volumes:
      - es-data:/usr/share/elasticsearch/data

  # Application Services
  api-gateway:
    build: ./services/api-gateway
    ports:
      - "8080:8080"
    depends_on:
      - redis
      - kafka

  account-service:
    build: ./services/account-service
    ports:
      - "8081:8081"
    depends_on:
      - postgres-account
      - redis
      - kafka

  transaction-service:
    build: ./services/transaction-service
    ports:
      - "8082:8082"
    depends_on:
      - postgres-transaction
      - redis
      - kafka

  fraud-service:
    build: ./services/fraud-service
    ports:
      - "8083:8083"
    depends_on:
      - postgres-fraud
      - redis
      - kafka

  reporting-service:
    build: ./services/reporting-service
    ports:
      - "8084:8084"
    depends_on:
      - postgres-reporting
      - elasticsearch
      - kafka

  notification-service:
    build: ./services/notification-service
    ports:
      - "8085:8085"
    depends_on:
      - redis
      - kafka

  web-frontend:
    build: ./web-frontend
    ports:
      - "3000:3000"
    depends_on:
      - api-gateway

volumes:
  postgres-account-data:
  postgres-transaction-data:
  postgres-fraud-data:
  postgres-reporting-data:
  redis-data:
  es-data:
```

- [ ] **Step 2: Create .env file**

```bash
# .env
POSTGRES_USER=postgres
POSTGRES_PASSWORD=postgres
KAFKA_BOOTSTRAP_SERVERS=kafka:9092
REDIS_HOST=redis
REDIS_PORT=6379
ELASTICSEARCH_HOST=elasticsearch
ELASTICSEARCH_PORT=9200
```

- [ ] **Step 3: Create Maven wrapper and root POM (parent for all services)**

```xml
<!-- pom.xml (root) -->
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.3</version>
        <relativePath/>
    </parent>

    <groupId>com.corelite</groupId>
    <artifactId>corelite</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <packaging>pom</packaging>
    <name>CoreLite</name>
    <description>Real-time Transaction Processing & Fraud Detection</description>

    <modules>
        <module>services/api-gateway</module>
        <module>services/account-service</module>
        <module>services/transaction-service</module>
        <module>services/fraud-service</module>
        <module>services/reporting-service</module>
        <module>services/notification-service</module>
    </modules>

    <properties>
        <java.version>21</java.version>
        <spring-cloud.version>2023.0.1</spring-cloud.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
</project>
```

- [ ] **Step 4: Commit scaffolding**

```bash
git init
git add docker-compose.yml .env pom.xml
git commit -m "chore: add project scaffolding and docker infrastructure"
```

---

## Task 2: Account Service — Domain & Repository

**Covers:** 1.3 (US-01, US-02, US-03), 3.2 (Account Service), 4.1 (PostgreSQL Schema)

**Files:**
- Create: `services/account-service/pom.xml`
- Create: `services/account-service/Dockerfile`
- Create: `services/account-service/src/main/resources/application.yml`
- Create: `services/account-service/src/main/resources/schema.sql`
- Create: `services/account-service/src/main/java/com/corelite/account/AccountApplication.java`
- Create: `services/account-service/src/main/java/com/corelite/account/model/Account.java`
- Create: `services/account-service/src/main/java/com/corelite/account/repository/AccountRepository.java`
- Create: `services/account-service/src/main/java/com/corelite/account/service/AccountService.java`
- Create: `services/account-service/src/main/java/com/corelite/account/controller/AccountController.java`
- Create: `services/account-service/src/main/java/com/corelite/account/strategy/AccountTypeStrategy.java`
- Create: `services/account-service/src/main/java/com/corelite/account/strategy/SavingsAccountStrategy.java`
- Create: `services/account-service/src/main/java/com/corelite/account/strategy/CurrentAccountStrategy.java`

- [ ] **Step 1: Create Account entity (JPA)**

```java
// services/account-service/src/main/java/com/corelite/account/model/Account.java
package com.corelite.account.model;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "account_number", unique = true, nullable = false, length = 20)
    private String accountNumber;

    @Column(name = "account_type", nullable = false, length = 20)
    private String accountType;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "IDR";

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
```

- [ ] **Step 2: Create Account repository**

```java
// services/account-service/src/main/java/com/corelite/account/repository/AccountRepository.java
package com.corelite.account.repository;

import com.corelite.account.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {
    Optional<Account> findByAccountNumber(String accountNumber);
}
```

- [ ] **Step 3: Create AccountTypeStrategy interface and implementations (IoC Showcase)**

```java
// services/account-service/src/main/java/com/corelite/account/strategy/AccountTypeStrategy.java
package com.corelite.account.strategy;

import com.corelite.account.model.Account;
import java.math.BigDecimal;

public interface AccountTypeStrategy {
    BigDecimal calculateInterest(Account account);
    boolean isTransactionAllowed(Account account, BigDecimal amount);
}
```

```java
// services/account-service/src/main/java/com/corelite/account/strategy/SavingsAccountStrategy.java
package com.corelite.account.strategy;

import com.corelite.account.model.Account;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service("savingsStrategy")
public class SavingsAccountStrategy implements AccountTypeStrategy {

    private static final BigDecimal INTEREST_RATE = new BigDecimal("0.02");

    @Override
    public BigDecimal calculateInterest(Account account) {
        return account.getBalance().multiply(INTEREST_RATE);
    }

    @Override
    public boolean isTransactionAllowed(Account account, BigDecimal amount) {
        return account.getBalance().compareTo(amount) >= 0;
    }
}
```

```java
// services/account-service/src/main/java/com/corelite/account/strategy/CurrentAccountStrategy.java
package com.corelite.account.strategy;

import com.corelite.account.model.Account;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service("currentStrategy")
public class CurrentAccountStrategy implements AccountTypeStrategy {

    private static final BigDecimal OVERDRAFT_LIMIT = new BigDecimal("5000000");

    @Override
    public BigDecimal calculateInterest(Account account) {
        return BigDecimal.ZERO;
    }

    @Override
    public boolean isTransactionAllowed(Account account, BigDecimal amount) {
        return account.getBalance().subtract(amount).compareTo(OVERDRAFT_LIMIT.negate()) >= 0;
    }
}
```

- [ ] **Step 4: Create AccountService**

```java
// services/account-service/src/main/java/com/corelite/account/service/AccountService.java
package com.corelite.account.service;

import com.corelite.account.model.Account;
import com.corelite.account.repository.AccountRepository;
import com.corelite.account.strategy.AccountTypeStrategy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final Map<String, AccountTypeStrategy> strategies;
    private final StringRedisTemplate redisTemplate;

    public AccountService(AccountRepository accountRepository,
                          Map<String, AccountTypeStrategy> strategies,
                          StringRedisTemplate redisTemplate) {
        this.accountRepository = accountRepository;
        this.strategies = strategies;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public Account createAccount(String accountNumber, String accountType, BigDecimal initialDeposit) {
        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setAccountType(accountType);
        account.setBalance(initialDeposit);
        account.setStatus("ACTIVE");
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public BigDecimal getBalance(UUID accountId) {
        String cacheKey = "balance:" + accountId;
        String cached = redisTemplate.opsForValue().get(cacheKey);

        if (cached != null) {
            return new BigDecimal(cached);
        }

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        redisTemplate.opsForValue().set(cacheKey, account.getBalance().toString(), 30, TimeUnit.SECONDS);
        return account.getBalance();
    }

    @Transactional
    public void debitAccount(UUID accountId, BigDecimal amount) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        AccountTypeStrategy strategy = strategies.get(account.getAccountType() + "Strategy");
        if (!strategy.isTransactionAllowed(account, amount)) {
            throw new RuntimeException("Transaction not allowed: insufficient funds");
        }

        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        redisTemplate.delete("balance:" + accountId);
    }

    @Transactional
    public void creditAccount(UUID accountId, BigDecimal amount) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        redisTemplate.delete("balance:" + accountId);
    }

    @Transactional(readOnly = true)
    public Optional<Account> getAccount(UUID accountId) {
        return accountRepository.findById(accountId);
    }
}
```

- [ ] **Step 5: Create AccountController**

```java
// services/account-service/src/main/java/com/corelite/account/controller/AccountController.java
package com.corelite.account.controller;

import com.corelite.account.model.Account;
import com.corelite.account.service.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createAccount(@RequestBody Map<String, Object> request) {
        String accountNumber = (String) request.get("accountNumber");
        String accountType = (String) request.get("accountType");
        BigDecimal initialDeposit = new BigDecimal(request.get("initialDeposit").toString());

        Account account = accountService.createAccount(accountNumber, accountType, initialDeposit);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", account.getId(),
                "accountNumber", account.getAccountNumber(),
                "accountType", account.getAccountType(),
                "balance", account.getBalance(),
                "status", account.getStatus()
        ));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<Map<String, Object>> getBalance(@PathVariable UUID id) {
        BigDecimal balance = accountService.getBalance(id);
        return ResponseEntity.ok(Map.of("balance", balance));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getAccount(@PathVariable UUID id) {
        return accountService.getAccount(id)
                .map(account -> ResponseEntity.ok(Map.of(
                        "id", account.getId(),
                        "accountNumber", account.getAccountNumber(),
                        "accountType", account.getAccountType(),
                        "balance", account.getBalance(),
                        "status", account.getStatus(),
                        "createdAt", account.getCreatedAt().toString()
                )))
                .orElse(ResponseEntity.notFound().build());
    }
}
```

- [ ] **Step 6: Create application.yml**

```yaml
# services/account-service/src/main/resources/application.yml
server:
  port: 8081

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/account_db
    username: postgres
    password: postgres
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
  data:
    redis:
      host: localhost
      port: 6379
  kafka:
    bootstrap-servers: localhost:9092

logging:
  level:
    com.corelite: DEBUG
```

- [ ] **Step 7: Create Dockerfile**

```dockerfile
# services/account-service/Dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apt-get update && apt-get install -y maven && mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 8: Commit account service domain layer**

```bash
git add services/account-service/
git commit -m "feat(account): add account service with strategy pattern IoC"
```

---

## Task 3: Transaction Service — Domain & Outbox Pattern

**Covers:** 1.3 (US-04, US-05, US-06, US-07), 3.3 (Transaction Service), 4.1 (PostgreSQL Schema)

**Files:**
- Create: `services/transaction-service/pom.xml`
- Create: `services/transaction-service/Dockerfile`
- Create: `services/transaction-service/src/main/resources/application.yml`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/TransactionApplication.java`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/model/Transaction.java`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/model/EventOutbox.java`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/repository/TransactionRepository.java`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/repository/EventOutboxRepository.java`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/service/TransactionService.java`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/service/OutboxPublisher.java`
- Create: `services/transaction-service/src/main/java/com/corelite/transaction/controller/TransactionController.java`

- [ ] **Step 1: Create Transaction entity**

```java
// services/transaction-service/src/main/java/com/corelite/transaction/model/Transaction.java
package com.corelite.transaction.model;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "ref_number", unique = true, nullable = false, length = 50)
    private String refNumber;

    @Column(nullable = false, length = 10)
    private String type;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "fraud_score")
    private Double fraudScore;

    @Column(name = "merchant_name", length = 200)
    private String merchantName;

    @Column(length = 50)
    private String category;

    private String description;

    @Column(columnDefinition = "jsonb")
    private String metadata;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "counterparty_account_id")
    private UUID counterpartyAccountId;

    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getRefNumber() { return refNumber; }
    public void setRefNumber(String refNumber) { this.refNumber = refNumber; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Double getFraudScore() { return fraudScore; }
    public void setFraudScore(Double fraudScore) { this.fraudScore = fraudScore; }
    public String getMerchantName() { return merchantName; }
    public void setMerchantName(String merchantName) { this.merchantName = merchantName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public UUID getCounterpartyAccountId() { return counterpartyAccountId; }
    public void setCounterpartyAccountId(UUID counterpartyAccountId) { this.counterpartyAccountId = counterpartyAccountId; }
}
```

- [ ] **Step 2: Create EventOutbox entity**

```java
// services/transaction-service/src/main/java/com/corelite/transaction/model/EventOutbox.java
package com.corelite.transaction.model;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "event_outbox")
public class EventOutbox {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(nullable = false, length = 100)
    private String topic;

    @Column(nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(nullable = false)
    private Boolean published = false;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public Boolean getPublished() { return published; }
    public void setPublished(Boolean published) { this.published = published; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
```

- [ ] **Step 3: Create repositories**

```java
// services/transaction-service/src/main/java/com/corelite/transaction/repository/TransactionRepository.java
package com.corelite.transaction.repository;

import com.corelite.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    Optional<Transaction> findByRefNumber(String refNumber);
    List<Transaction> findByAccountIdOrderByCreatedAtDesc(UUID accountId);

    @Query("SELECT t FROM Transaction t WHERE t.accountId = :accountId AND t.createdAt >= :since")
    List<Transaction> findRecentByAccountId(@Param("accountId") UUID accountId, @Param("since") java.time.OffsetDateTime since);
}
```

```java
// services/transaction-service/src/main/java/com/corelite/transaction/repository/EventOutboxRepository.java
package com.corelite.transaction.repository;

import com.corelite.transaction.model.EventOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface EventOutboxRepository extends JpaRepository<EventOutbox, UUID> {
    List<EventOutbox> findByPublishedFalseOrderByCreatedAtAsc();

    @Modifying
    @Query("UPDATE EventOutbox e SET e.published = true WHERE e.id = :id")
    void markAsPublished(UUID id);
}
```

- [ ] **Step 4: Create OutboxPublisher (Kafka producer)**

```java
// services/transaction-service/src/main/java/com/corelite/transaction/service/OutboxPublisher.java
package com.corelite.transaction.service;

import com.corelite.transaction.model.EventOutbox;
import com.corelite.transaction.repository.EventOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final EventOutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisher(EventOutboxRepository outboxRepository, KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void publishPendingEvents() {
        List<EventOutbox> pendingEvents = outboxRepository.findByPublishedFalseOrderByCreatedAtAsc();

        for (EventOutbox event : pendingEvents) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getPayload()).get();
                outboxRepository.markAsPublished(event.getId());
                log.debug("Published event {} to topic {}", event.getId(), event.getTopic());
            } catch (Exception e) {
                log.error("Failed to publish event {}: {}", event.getId(), e.getMessage());
            }
        }
    }
}
```

- [ ] **Step 5: Create TransactionService**

```java
// services/transaction-service/src/main/java/com/corelite/transaction/service/TransactionService.java
package com.corelite.transaction.service;

import com.corelite.transaction.model.EventOutbox;
import com.corelite.transaction.model.Transaction;
import com.corelite.transaction.repository.EventOutboxRepository;
import com.corelite.transaction.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final EventOutboxRepository outboxRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public TransactionService(TransactionRepository transactionRepository,
                              EventOutboxRepository outboxRepository,
                              StringRedisTemplate redisTemplate,
                              ObjectMapper objectMapper) {
        this.transactionRepository = transactionRepository;
        this.outboxRepository = outboxRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Transaction initiateTransfer(UUID accountId, UUID counterpartyAccountId, BigDecimal amount,
                                         String merchantName, String category, String description, String clientRef) {
        // Idempotency check
        String idempotencyKey = "idempotency:" + clientRef;
        String existingTrxId = redisTemplate.opsForValue().get(idempotencyKey);
        if (existingTrxId != null) {
            throw new RuntimeException("Duplicate request: transaction already processed");
        }

        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setAccountId(accountId);
        transaction.setCounterpartyAccountId(counterpartyAccountId);
        transaction.setRefNumber(clientRef);
        transaction.setType("DEBIT");
        transaction.setAmount(amount);
        transaction.setStatus("PENDING");
        transaction.setMerchantName(merchantName);
        transaction.setCategory(category);
        transaction.setDescription(description);
        transaction.setCreatedAt(OffsetDateTime.now());

        transaction = transactionRepository.save(transaction);

        // Create outbox event (atomic with transaction)
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "transactionId", transaction.getId().toString(),
                    "accountId", accountId.toString(),
                    "counterpartyAccountId", counterpartyAccountId.toString(),
                    "amount", amount.toString(),
                    "type", transaction.getType(),
                    "merchantName", merchantName != null ? merchantName : "",
                    "category", category != null ? category : "",
                    "createdAt", transaction.getCreatedAt().toString()
            ));

            EventOutbox outboxEvent = new EventOutbox();
            outboxEvent.setTopic("trx.created");
            outboxEvent.setPayload(payload);
            outboxEvent.setPublished(false);
            outboxRepository.save(outboxEvent);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create outbox event", e);
        }

        // Set idempotency key (24h TTL)
        redisTemplate.opsForValue().set(idempotencyKey, transaction.getId().toString(), 24, TimeUnit.HOURS);

        return transaction;
    }

    @Transactional
    public void completeTransaction(UUID transactionId, double fraudScore) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        transaction.setStatus("COMPLETED");
        transaction.setFraudScore(fraudScore);
        transactionRepository.save(transaction);
    }

    @Transactional
    public void flagTransaction(UUID transactionId, double fraudScore, String reason) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        transaction.setStatus("FLAGGED");
        transaction.setFraudScore(fraudScore);
        transactionRepository.save(transaction);

        // Publish fraud alert
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "transactionId", transactionId.toString(),
                    "accountId", transaction.getAccountId().toString(),
                    "reason", reason,
                    "fraudScore", fraudScore
            ));

            EventOutbox alertEvent = new EventOutbox();
            alertEvent.setTopic("fraud.alerts");
            alertEvent.setPayload(payload);
            alertEvent.setPublished(false);
            outboxRepository.save(alertEvent);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create fraud alert event", e);
        }
    }

    @Transactional(readOnly = true)
    public Transaction getTransaction(UUID transactionId) {
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
    }

    @Transactional(readOnly = true)
    public java.util.List<Transaction> getTransactionsByAccount(UUID accountId) {
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }
}
```

- [ ] **Step 6: Create TransactionController**

```java
// services/transaction-service/src/main/java/com/corelite/transaction/controller/TransactionController.java
package com.corelite.transaction.controller;

import com.corelite.transaction.model.Transaction;
import com.corelite.transaction.service.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<Map<String, Object>> initiateTransfer(@RequestBody Map<String, Object> request) {
        UUID accountId = UUID.fromString((String) request.get("accountId"));
        UUID counterpartyAccountId = UUID.fromString((String) request.get("counterpartyAccountId"));
        BigDecimal amount = new BigDecimal(request.get("amount").toString());
        String merchantName = (String) request.get("merchantName");
        String category = (String) request.get("category");
        String description = (String) request.get("description");
        String clientRef = (String) request.get("clientRef");

        Transaction transaction = transactionService.initiateTransfer(
                accountId, counterpartyAccountId, amount, merchantName, category, description, clientRef);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", transaction.getId(),
                "refNumber", transaction.getRefNumber(),
                "status", transaction.getStatus(),
                "amount", transaction.getAmount()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getTransaction(@PathVariable UUID id) {
        Transaction transaction = transactionService.getTransaction(id);
        return ResponseEntity.ok(Map.of(
                "id", transaction.getId(),
                "accountId", transaction.getAccountId(),
                "refNumber", transaction.getRefNumber(),
                "type", transaction.getType(),
                "amount", transaction.getAmount(),
                "status", transaction.getStatus(),
                "createdAt", transaction.getCreatedAt().toString()
        ));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<?> getTransactionsByAccount(@PathVariable UUID accountId) {
        return ResponseEntity.ok(transactionService.getTransactionsByAccount(accountId));
    }
}
```

- [ ] **Step 7: Create application.yml and Dockerfile**

```yaml
# services/transaction-service/src/main/resources/application.yml
server:
  port: 8082

spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/transaction_db
    username: postgres
    password: postgres
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
  data:
    redis:
      host: localhost
      port: 6379
  kafka:
    bootstrap-servers: localhost:9092

logging:
  level:
    com.corelite: DEBUG
```

```dockerfile
# services/transaction-service/Dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apt-get update && apt-get install -y maven && mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 8: Commit transaction service**

```bash
git add services/transaction-service/
git commit -m "feat(transaction): add transaction service with outbox pattern"
```

---

## Task 4: Fraud Service — Rule Engine with IoC

**Covers:** 1.3 (US-08, US-09, US-10, US-11, US-12), 3.4 (Fraud Service)

**Files:**
- Create: `services/fraud-service/pom.xml`
- Create: `services/fraud-service/Dockerfile`
- Create: `services/fraud-service/src/main/resources/application.yml`
- Create: `services/fraud-service/src/main/java/com/corelite/fraud/FraudApplication.java`
- Create: `services/fraud-service/src/main/java/com/corelite/fraud/rule/FraudRule.java`
- Create: `services/fraud-service/src/main/java/com/corelite/fraud/rule/VelocityCheckRule.java`
- Create: `services/fraud-service/src/main/java/com/corelite/fraud/rule/AmountAnomalyRule.java`
- Create: `services/fraud-service/src/main/java/com/corelite/fraud/rule/GeoAnomalyRule.java`
- Create: `services/fraud-service/src/main/java/com/corelite/fraud/service/FraudEvaluationService.java`
- Create: `services/fraud-service/src/main/java/com/corelite/fraud/listener/TransactionCreatedListener.java`

- [ ] **Step 1: Create FraudRule interface**

```java
// services/fraud-service/src/main/java/com/corelite/fraud/rule/FraudRule.java
package com.corelite.fraud.rule;

import java.util.Map;

public interface FraudRule {
    String getRuleName();
    FraudEvaluation evaluate(Map<String, Object> transactionEvent);
}
```

- [ ] **Step 2: Create FraudEvaluation model**

```java
// services/fraud-service/src/main/java/com/corelite/fraud/rule/FraudEvaluation.java
package com.corelite.fraud.rule;

public class FraudEvaluation {
    private final boolean flagged;
    private final String ruleName;
    private final String reason;
    private final double score;

    public FraudEvaluation(boolean flagged, String ruleName, String reason, double score) {
        this.flagged = flagged;
        this.ruleName = ruleName;
        this.reason = reason;
        this.score = score;
    }

    public boolean isFlagged() { return flagged; }
    public String getRuleName() { return ruleName; }
    public String getReason() { return reason; }
    public double getScore() { return score; }

    public static FraudEvaluation pass(String ruleName) {
        return new FraudEvaluation(false, ruleName, null, 0.0);
    }

    public static FraudEvaluation flag(String ruleName, String reason, double score) {
        return new FraudEvaluation(true, ruleName, reason, score);
    }
}
```

- [ ] **Step 3: Create VelocityCheckRule**

```java
// services/fraud-service/src/main/java/com/corelite/fraud/rule/VelocityCheckRule.java
package com.corelite.fraud.rule;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class VelocityCheckRule implements FraudRule {

    private final StringRedisTemplate redisTemplate;
    private static final int VELOCITY_THRESHOLD = 5;
    private static final int WINDOW_SECONDS = 60;

    public VelocityCheckRule(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String getRuleName() {
        return "VELOCITY_CHECK";
    }

    @Override
    public FraudEvaluation evaluate(Map<String, Object> event) {
        String accountId = (String) event.get("accountId");
        String key = "fraud:velocity:" + accountId;

        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, WINDOW_SECONDS, TimeUnit.SECONDS);
        }

        if (count != null && count > VELOCITY_THRESHOLD) {
            return FraudEvaluation.flag(getRuleName(),
                    "Velocity anomaly: " + count + " transactions within " + WINDOW_SECONDS + "s", 0.8);
        }

        return FraudEvaluation.pass(getRuleName());
    }
}
```

- [ ] **Step 4: Create AmountAnomalyRule**

```java
// services/fraud-service/src/main/java/com/corelite/fraud/rule/AmountAnomalyRule.java
package com.corelite.fraud.rule;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class AmountAnomalyRule implements FraudRule {

    private final StringRedisTemplate redisTemplate;
    private static final BigDecimal ANOMALY_MULTIPLIER = new BigDecimal("3");
    private static final double DEFAULT_AVG = 1000000.0;

    public AmountAnomalyRule(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String getRuleName() {
        return "AMOUNT_ANOMALY";
    }

    @Override
    public FraudEvaluation evaluate(Map<String, Object> event) {
        String accountId = (String) event.get("accountId");
        BigDecimal amount = new BigDecimal(event.get("amount").toString());

        String cachedAvg = redisTemplate.opsForValue().get("fraud:avg_amount:" + accountId);
        double avgAmount = cachedAvg != null ? Double.parseDouble(cachedAvg) : DEFAULT_AVG;

        if (amount.compareTo(BigDecimal.valueOf(avgAmount).multiply(ANOMALY_MULTIPLIER)) > 0) {
            return FraudEvaluation.flag(getRuleName(),
                    "Amount anomaly: " + amount + " exceeds 3x average (" + avgAmount + ")", 0.7);
        }

        return FraudEvaluation.pass(getRuleName());
    }
}
```

- [ ] **Step 5: Create GeoAnomalyRule**

```java
// services/fraud-service/src/main/java/com/corelite/fraud/rule/GeoAnomalyRule.java
package com.corelite.fraud.rule;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class GeoAnomalyRule implements FraudRule {

    private final StringRedisTemplate redisTemplate;
    private static final int GEO_WINDOW_SECONDS = 600; // 10 minutes

    public GeoAnomalyRule(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String getRuleName() {
        return "GEO_ANOMALY";
    }

    @Override
    public FraudEvaluation evaluate(Map<String, Object> event) {
        String accountId = (String) event.get("accountId");
        String currentIp = (String) event.getOrDefault("ipAddress", "unknown");

        String lastIp = redisTemplate.opsForValue().get("fraud:lastip:" + accountId);

        if (lastIp != null && !lastIp.equals(currentIp)) {
            redisTemplate.opsForValue().set("fraud:lastip:" + accountId, currentIp, GEO_WINDOW_SECONDS, TimeUnit.SECONDS);
            return FraudEvaluation.flag(getRuleName(),
                    "Geo anomaly: IP changed from " + lastIp + " to " + currentIp + " within " + (GEO_WINDOW_SECONDS / 60) + "min", 0.9);
        }

        redisTemplate.opsForValue().set("fraud:lastip:" + accountId, currentIp, GEO_WINDOW_SECONDS, TimeUnit.SECONDS);
        return FraudEvaluation.pass(getRuleName());
    }
}
```

- [ ] **Step 6: Create FraudEvaluationService**

```java
// services/fraud-service/src/main/java/com/corelite/fraud/service/FraudEvaluationService.java
package com.corelite.fraud.service;

import com.corelite.fraud.rule.FraudEvaluation;
import com.corelite.fraud.rule.FraudRule;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class FraudEvaluationService {

    private final List<FraudRule> rules;

    public FraudEvaluationService(List<FraudRule> rules) {
        this.rules = rules;
    }

    public FraudDecision evaluate(Map<String, Object> event) {
        FraudEvaluation firstFlag = rules.stream()
                .map(rule -> rule.evaluate(event))
                .filter(FraudEvaluation::isFlagged)
                .findFirst()
                .orElse(null);

        if (firstFlag != null) {
            return new FraudDecision("FLAGGED", firstFlag.getRuleName(), firstFlag.getReason(), firstFlag.getScore());
        }

        return new FraudDecision("APPROVED", null, null, 0.0);
    }

    public static class FraudDecision {
        private final String decision;
        private final String ruleName;
        private final String reason;
        private final double score;

        public FraudDecision(String decision, String ruleName, String reason, double score) {
            this.decision = decision;
            this.ruleName = ruleName;
            this.reason = reason;
            this.score = score;
        }

        public String getDecision() { return decision; }
        public String getRuleName() { return ruleName; }
        public String getReason() { return reason; }
        public double getScore() { return score; }
    }
}
```

- [ ] **Step 7: Create TransactionCreatedListener (Kafka consumer)**

```java
// services/fraud-service/src/main/java/com/corelite/fraud/listener/TransactionCreatedListener.java
package com.corelite.fraud.listener;

import com.corelite.fraud.service.FraudEvaluationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class TransactionCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionCreatedListener.class);

    private final FraudEvaluationService fraudEvaluationService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public TransactionCreatedListener(FraudEvaluationService fraudEvaluationService,
                                      KafkaTemplate<String, String> kafkaTemplate,
                                      ObjectMapper objectMapper) {
        this.fraudEvaluationService = fraudEvaluationService;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trx.created", groupId = "fraud-service")
    public void handleTransactionCreated(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            String transactionId = (String) event.get("transactionId");

            log.info("Evaluating fraud for transaction: {}", transactionId);

            FraudEvaluationService.FraudDecision decision = fraudEvaluationService.evaluate(event);

            Map<String, Object> result = Map.of(
                    "transactionId", transactionId,
                    "decision", decision.getDecision(),
                    "fraudScore", decision.getScore(),
                    "ruleName", decision.getRuleName() != null ? decision.getRuleName() : "",
                    "reason", decision.getReason() != null ? decision.getReason() : ""
            );

            kafkaTemplate.send("trx.evaluated", objectMapper.writeValueAsString(result));
            log.info("Fraud evaluation complete for transaction {}: {}", transactionId, decision.getDecision());
        } catch (Exception e) {
            log.error("Error processing transaction event: {}", e.getMessage());
        }
    }
}
```

- [ ] **Step 8: Create application.yml and Dockerfile**

```yaml
# services/fraud-service/src/main/resources/application.yml
server:
  port: 8083

spring:
  datasource:
    url: jdbc:postgresql://localhost:5434/fraud_db
    username: postgres
    password: postgres
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
  data:
    redis:
      host: localhost
      port: 6379
  kafka:
    bootstrap-servers: localhost:9092

logging:
  level:
    com.corelite: DEBUG
```

```dockerfile
# services/fraud-service/Dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apt-get update && apt-get install -y maven && mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 9: Commit fraud service**

```bash
git add services/fraud-service/
git commit -m "feat(fraud): add fraud service with rule engine IoC"
```

---

## Task 5: Reporting Service — Elasticsearch Integration

**Covers:** 1.3 (US-13, US-14, US-15), 3.5 (Reporting Service), 4.3 (ES Index Strategy)

**Files:**
- Create: `services/reporting-service/pom.xml`
- Create: `services/reporting-service/Dockerfile`
- Create: `services/reporting-service/src/main/resources/application.yml`
- Create: `services/reporting-service/src/main/java/com/corelite/reporting/ReportingApplication.java`
- Create: `services/reporting-service/src/main/java/com/corelite/reporting/model/TransactionDocument.java`
- Create: `services/reporting-service/src/main/java/com/corelite/reporting/repository/TransactionElasticRepository.java`
- Create: `services/reporting-service/src/main/java/com/corelite/reporting/service/ReportingService.java`
- Create: `services/reporting-service/src/main/java/com/corelite/reporting/listener/TransactionCompletedListener.java`
- Create: `services/reporting-service/src/main/java/com/corelite/reporting/controller/ReportingController.java`

- [ ] **Step 1: Create TransactionDocument for Elasticsearch**

```java
// services/reporting-service/src/main/java/com/corelite/reporting/model/TransactionDocument.java
package com.corelite.reporting.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Document(indexName = "transactions")
public class TransactionDocument {

    @Id
    private String id;

    @Field(type = FieldType.Keyword)
    private String transactionId;

    @Field(type = FieldType.Keyword)
    private String accountId;

    @Field(type = FieldType.Double)
    private BigDecimal amount;

    @Field(type = FieldType.Keyword)
    private String type;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String merchantName;

    @Field(type = FieldType.Keyword)
    private String category;

    @Field(type = FieldType.Text)
    private String description;

    @Field(type = FieldType.Date)
    private OffsetDateTime createdAt;

    @Field(type = FieldType.Float)
    private Double fraudScore;

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMerchantName() { return merchantName; }
    public void setMerchantName(String merchantName) { this.merchantName = merchantName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public Double getFraudScore() { return fraudScore; }
    public void setFraudScore(Double fraudScore) { this.fraudScore = fraudScore; }
}
```

- [ ] **Step 2: Create Elasticsearch repository**

```java
// services/reporting-service/src/main/java/com/corelite/reporting/repository/TransactionElasticRepository.java
package com.corelite.reporting.repository;

import com.corelite.reporting.model.TransactionDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import java.util.List;

public interface TransactionElasticRepository extends ElasticsearchRepository<TransactionDocument, String> {
    List<TransactionDocument> findByAccountId(String accountId);
}
```

- [ ] **Step 3: Create ReportingService**

```java
// services/reporting-service/src/main/java/com/corelite/reporting/service/ReportingService.java
package com.corelite.reporting.service;

import com.corelite.reporting.model.TransactionDocument;
import com.corelite.reporting.repository.TransactionElasticRepository;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportingService {

    private final TransactionElasticRepository elasticRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    public ReportingService(TransactionElasticRepository elasticRepository,
                           ElasticsearchOperations elasticsearchOperations) {
        this.elasticRepository = elasticRepository;
        this.elasticsearchOperations = elasticsearchOperations;
    }

    public void indexTransaction(TransactionDocument document) {
        elasticRepository.save(document);
    }

    public List<TransactionDocument> searchTransactions(String accountId, String merchantName) {
        if (merchantName != null && !merchantName.isEmpty()) {
            Criteria criteria = new Criteria("accountId").is(accountId)
                    .and(new Criteria("merchantName").matches(merchantName));
            CriteriaQuery query = new CriteriaQuery(criteria);
            SearchHits<TransactionDocument> hits = elasticsearchOperations.search(query, TransactionDocument.class);
            return hits.getSearchHits().stream()
                    .map(hit -> hit.getContent())
                    .collect(Collectors.toList());
        }
        return elasticRepository.findByAccountId(accountId);
    }

    public Map<String, Object> getSpendingByCategory(String accountId) {
        Criteria criteria = new Criteria("accountId").is(accountId)
                .and(new Criteria("status").is("COMPLETED"));
        CriteriaQuery query = new CriteriaQuery(criteria);
        SearchHits<TransactionDocument> hits = elasticsearchOperations.search(query, TransactionDocument.class);

        Map<String, Double> categoryTotals = hits.getSearchHits().stream()
                .map(hit -> hit.getContent())
                .collect(Collectors.groupingBy(
                        TransactionDocument::getCategory,
                        Collectors.summingDouble(doc -> doc.getAmount().doubleValue())
                ));

        return Map.of("accountId", accountId, "categories", categoryTotals);
    }
}
```

- [ ] **Step 4: Create TransactionCompletedListener**

```java
// services/reporting-service/src/main/java/com/corelite/reporting/listener/TransactionCompletedListener.java
package com.corelite.reporting.listener;

import com.corelite.reporting.model.TransactionDocument;
import com.corelite.reporting.service.ReportingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
public class TransactionCompletedListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionCompletedListener.class);

    private final ReportingService reportingService;
    private final ObjectMapper objectMapper;

    public TransactionCompletedListener(ReportingService reportingService, ObjectMapper objectMapper) {
        this.reportingService = reportingService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trx.completed", groupId = "reporting-service")
    public void handleTransactionCompleted(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);

            TransactionDocument doc = new TransactionDocument();
            doc.setTransactionId((String) event.get("transactionId"));
            doc.setAccountId((String) event.get("accountId"));
            doc.setAmount(new BigDecimal(event.get("amount").toString()));
            doc.setType((String) event.get("type"));
            doc.setStatus("COMPLETED");
            doc.setMerchantName((String) event.get("merchantName"));
            doc.setCategory((String) event.get("category"));
            doc.setCreatedAt(OffsetDateTime.parse((String) event.get("createdAt")));
            doc.setFraudScore(event.get("fraudScore") != null ? ((Number) event.get("fraudScore")).doubleValue() : null);

            reportingService.indexTransaction(doc);
            log.info("Indexed transaction {} to Elasticsearch", doc.getTransactionId());
        } catch (Exception e) {
            log.error("Error indexing transaction: {}", e.getMessage());
        }
    }
}
```

- [ ] **Step 5: Create ReportingController**

```java
// services/reporting-service/src/main/java/com/corelite/reporting/controller/ReportingController.java
package com.corelite.reporting.controller;

import com.corelite.reporting.service.ReportingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/reporting")
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/transactions/search")
    public ResponseEntity<?> searchTransactions(
            @RequestParam String accountId,
            @RequestParam(required = false) String merchantName) {
        return ResponseEntity.ok(reportingService.searchTransactions(accountId, merchantName));
    }

    @GetMapping("/spending/{accountId}")
    public ResponseEntity<Map<String, Object>> getSpendingByCategory(@PathVariable String accountId) {
        return ResponseEntity.ok(reportingService.getSpendingByCategory(accountId));
    }
}
```

- [ ] **Step 6: Create application.yml and Dockerfile**

```yaml
# services/reporting-service/src/main/resources/application.yml
server:
  port: 8084

spring:
  datasource:
    url: jdbc:postgresql://localhost:5435/reporting_db
    username: postgres
    password: postgres
  jpa:
    hibernate:
      ddl-auto: update
  elasticsearch:
    uris: http://localhost:9200
  kafka:
    bootstrap-servers: localhost:9092

logging:
  level:
    com.corelite: DEBUG
```

```dockerfile
# services/reporting-service/Dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apt-get update && apt-get install -y maven && mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 7: Commit reporting service**

```bash
git add services/reporting-service/
git commit -m "feat(reporting): add reporting service with Elasticsearch"
```

---

## Task 6: Notification Service

**Covers:** 1.3 (US-07), 3.6 (Notification Service)

**Files:**
- Create: `services/notification-service/pom.xml`
- Create: `services/notification-service/Dockerfile`
- Create: `services/notification-service/src/main/resources/application.yml`
- Create: `services/notification-service/src/main/java/com/corelite/notification/NotificationApplication.java`
- Create: `services/notification-service/src/main/java/com/corelite/notification/service/NotificationService.java`
- Create: `services/notification-service/src/main/java/com/corelite/notification/listener/TransactionCompletedListener.java`
- Create: `services/notification-service/src/main/java/com/corelite/notification/listener/FraudAlertListener.java`

- [ ] **Step 1: Create NotificationService**

```java
// services/notification-service/src/main/java/com/corelite/notification/service/NotificationService.java
package com.corelite.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final StringRedisTemplate redisTemplate;

    public NotificationService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void sendTransactionNotification(String accountId, String transactionId, String type, String message) {
        String dedupKey = "notif:sent:" + accountId + ":" + transactionId;

        if (Boolean.TRUE.equals(redisTemplate.hasKey(dedupKey))) {
            log.debug("Notification already sent for transaction {}", transactionId);
            return;
        }

        log.info("Sending {} notification for account {}: {}", type, accountId, message);
        // In production, this would call email/SMS/push service
        System.out.println("NOTIFICATION: [" + type + "] Account " + accountId + " - " + message);

        redisTemplate.opsForValue().set(dedupKey, "1", 5, TimeUnit.MINUTES);
    }
}
```

- [ ] **Step 2: Create TransactionCompletedListener**

```java
// services/notification-service/src/main/java/com/corelite/notification/listener/TransactionCompletedListener.java
package com.corelite.notification.listener;

import com.corelite.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class TransactionCompletedListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionCompletedListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public TransactionCompletedListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trx.completed", groupId = "notification-service")
    public void handleTransactionCompleted(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            String accountId = (String) event.get("accountId");
            String transactionId = (String) event.get("transactionId");
            String type = (String) event.get("type");
            String amount = event.get("amount").toString();

            String notifMessage = "Transaction " + type + " of " + amount + " completed successfully";
            notificationService.sendTransactionNotification(accountId, transactionId, "TRANSACTION", notifMessage);
        } catch (Exception e) {
            log.error("Error sending transaction notification: {}", e.getMessage());
        }
    }
}
```

- [ ] **Step 3: Create FraudAlertListener**

```java
// services/notification-service/src/main/java/com/corelite/notification/listener/FraudAlertListener.java
package com.corelite.notification.listener;

import com.corelite.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class FraudAlertListener {

    private static final Logger log = LoggerFactory.getLogger(FraudAlertListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public FraudAlertListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "fraud.alerts", groupId = "notification-service")
    public void handleFraudAlert(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            String accountId = (String) event.get("accountId");
            String transactionId = (String) event.get("transactionId");
            String reason = (String) event.get("reason");

            String notifMessage = "FRAUD ALERT: Transaction " + transactionId + " flagged - " + reason;
            notificationService.sendTransactionNotification(accountId, transactionId, "FRAUD_ALERT", notifMessage);
        } catch (Exception e) {
            log.error("Error sending fraud notification: {}", e.getMessage());
        }
    }
}
```

- [ ] **Step 4: Create application.yml and Dockerfile**

```yaml
# services/notification-service/src/main/resources/application.yml
server:
  port: 8085

spring:
  data:
    redis:
      host: localhost
      port: 6379
  kafka:
    bootstrap-servers: localhost:9092

logging:
  level:
    com.corelite: DEBUG
```

```dockerfile
# services/notification-service/Dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apt-get update && apt-get install -y maven && mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 5: Commit notification service**

```bash
git add services/notification-service/
git commit -m "feat(notification): add notification service with deduplication"
```

---

## Task 7: API Gateway (Spring Cloud Gateway)

**Covers:** 2.1 (High-Level Diagram), Appendix (Port Map)

**Files:**
- Create: `services/api-gateway/pom.xml`
- Create: `services/api-gateway/Dockerfile`
- Create: `services/api-gateway/src/main/resources/application.yml`
- Create: `services/api-gateway/src/main/java/com/corelite/gateway/GatewayApplication.java`

- [ ] **Step 1: Create application.yml with route configuration**

```yaml
# services/api-gateway/src/main/resources/application.yml
server:
  port: 8080

spring:
  cloud:
    gateway:
      routes:
        - id: account-service
          uri: http://localhost:8081
          predicates:
            - Path=/accounts/**
          filters:
            - StripPrefix=0

        - id: transaction-service
          uri: http://localhost:8082
          predicates:
            - Path=/transactions/**
          filters:
            - StripPrefix=0

        - id: fraud-service
          uri: http://localhost:8083
          predicates:
            - Path=/fraud/**
          filters:
            - StripPrefix=0

        - id: reporting-service
          uri: http://localhost:8084
          predicates:
            - Path=/reporting/**
          filters:
            - StripPrefix=0

        - id: notification-service
          uri: http://localhost:8085
          predicates:
            - Path=/notifications/**
          filters:
            - StripPrefix=0

  data:
    redis:
      host: localhost
      port: 6379

logging:
  level:
    org.springframework.cloud.gateway: DEBUG
```

- [ ] **Step 2: Create Dockerfile**

```dockerfile
# services/api-gateway/Dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apt-get update && apt-get install -y maven && mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 3: Commit API Gateway**

```bash
git add services/api-gateway/
git commit -m "feat(gateway): add Spring Cloud API Gateway"
```

---

## Task 8: React Frontend Dashboard

**Covers:** 1.3 (All User Stories), 3.1 (Web Frontend), 5 (Key Demo Scenarios)

**Files:**
- Create: `web-frontend/package.json`
- Create: `web-frontend/vite.config.js`
- Create: `web-frontend/tailwind.config.js`
- Create: `web-frontend/index.html`
- Create: `web-frontend/src/main.jsx`
- Create: `web-frontend/src/App.jsx`
- Create: `web-frontend/src/pages/Dashboard.jsx`
- Create: `web-frontend/src/pages/Transfer.jsx`
- Create: `web-frontend/src/pages/Transactions.jsx`
- Create: `web-frontend/src/pages/FraudReview.jsx`
- Create: `web-frontend/src/pages/NewAccount.jsx`
- Create: `web-frontend/Dockerfile`

- [ ] **Step 1: Initialize React project with Vite**

```json
// web-frontend/package.json
{
  "name": "corelite-frontend",
  "private": true,
  "version": "1.0.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "react": "^18.2.0",
    "react-dom": "^18.2.0",
    "react-router-dom": "^6.22.0",
    "axios": "^1.6.7",
    "lucide-react": "^0.344.0",
    "class-variance-authority": "^0.7.0",
    "clsx": "^2.1.0",
    "tailwind-merge": "^2.2.1"
  },
  "devDependencies": {
    "@vitejs/plugin-react": "^4.2.1",
    "vite": "^5.1.4",
    "tailwindcss": "^3.4.1",
    "postcss": "^8.4.35",
    "autoprefixer": "^10.4.17"
  }
}
```

- [ ] **Step 2: Create Vite config**

```javascript
// web-frontend/vite.config.js
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 3000,
    proxy: {
      '/accounts': 'http://localhost:8080',
      '/transactions': 'http://localhost:8080',
      '/reporting': 'http://localhost:8080'
    }
  }
})
```

- [ ] **Step 3: Create Tailwind config**

```javascript
// web-frontend/tailwind.config.js
/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {},
  },
  plugins: [],
}
```

- [ ] **Step 4: Create index.html**

```html
<!DOCTYPE html>
<html lang="en">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>CoreLite Dashboard</title>
  </head>
  <body>
    <div id="root"></div>
    <script type="module" src="/src/main.jsx"></script>
  </body>
</html>
```

- [ ] **Step 5: Create main.jsx and App.jsx with routing**

```jsx
// web-frontend/src/main.jsx
import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App.jsx'
import './index.css'

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)
```

```jsx
// web-frontend/src/App.jsx
import { BrowserRouter as Router, Routes, Route, Link } from 'react-router-dom'
import Dashboard from './pages/Dashboard'
import Transfer from './pages/Transfer'
import Transactions from './pages/Transactions'
import FraudReview from './pages/FraudReview'
import NewAccount from './pages/NewAccount'

function App() {
  return (
    <Router>
      <div className="min-h-screen bg-gray-100">
        <nav className="bg-white shadow-sm">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="flex justify-between h-16">
              <div className="flex">
                <Link to="/" className="flex items-center px-4 text-xl font-bold text-indigo-600">
                  CoreLite
                </Link>
                <div className="hidden sm:ml-6 sm:flex sm:space-x-8">
                  <Link to="/" className="inline-flex items-center px-1 pt-1 text-sm font-medium text-gray-900">
                    Dashboard
                  </Link>
                  <Link to="/transfer" className="inline-flex items-center px-1 pt-1 text-sm font-medium text-gray-500 hover:text-gray-900">
                    Transfer
                  </Link>
                  <Link to="/transactions" className="inline-flex items-center px-1 pt-1 text-sm font-medium text-gray-500 hover:text-gray-900">
                    Transactions
                  </Link>
                  <Link to="/fraud" className="inline-flex items-center px-1 pt-1 text-sm font-medium text-gray-500 hover:text-gray-900">
                    Fraud Review
                  </Link>
                  <Link to="/accounts/new" className="inline-flex items-center px-1 pt-1 text-sm font-medium text-gray-500 hover:text-gray-900">
                    New Account
                  </Link>
                </div>
              </div>
            </div>
          </div>
        </nav>

        <main className="max-w-7xl mx-auto py-6 sm:px-6 lg:px-8">
          <Routes>
            <Route path="/" element={<Dashboard />} />
            <Route path="/transfer" element={<Transfer />} />
            <Route path="/transactions" element={<Transactions />} />
            <Route path="/fraud" element={<FraudReview />} />
            <Route path="/accounts/new" element={<NewAccount />} />
          </Routes>
        </main>
      </div>
    </Router>
  )
}

export default App
```

- [ ] **Step 6: Create Dashboard page**

```jsx
// web-frontend/src/pages/Dashboard.jsx
import { useState, useEffect } from 'react'
import axios from 'axios'

const ACCOUNT_ID = '550e8400-e29b-41d4-a716-446655440000'

function Dashboard() {
  const [balance, setBalance] = useState(null)
  const [transactions, setTransactions] = useState([])

  useEffect(() => {
    fetchBalance()
    fetchTransactions()
    const interval = setInterval(fetchBalance, 3000)
    return () => clearInterval(interval)
  }, [])

  const fetchBalance = async () => {
    try {
      const res = await axios.get(`/accounts/${ACCOUNT_ID}/balance`)
      setBalance(res.data.balance)
    } catch (err) {
      console.error('Failed to fetch balance:', err)
    }
  }

  const fetchTransactions = async () => {
    try {
      const res = await axios.get(`/transactions/account/${ACCOUNT_ID}`)
      setTransactions(res.data.slice(0, 5))
    } catch (err) {
      console.error('Failed to fetch transactions:', err)
    }
  }

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Dashboard</h1>

      <div className="bg-white shadow rounded-lg p-6 mb-6">
        <h2 className="text-lg font-medium text-gray-900">Account Balance</h2>
        <p className="mt-2 text-3xl font-bold text-indigo-600">
          {balance !== null ? `Rp ${balance.toLocaleString()}` : 'Loading...'}
        </p>
        <p className="text-sm text-gray-500 mt-1">Auto-refreshes every 3 seconds</p>
      </div>

      <div className="bg-white shadow rounded-lg p-6">
        <h2 className="text-lg font-medium text-gray-900 mb-4">Recent Transactions</h2>
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-gray-200">
            <thead>
              <tr>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Ref</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Type</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Amount</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {transactions.map((trx) => (
                <tr key={trx.id}>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.refNumber}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.type}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                    Rp {trx.amount?.toLocaleString()}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <span className={`px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${
                      trx.status === 'COMPLETED' ? 'bg-green-100 text-green-800' :
                      trx.status === 'FLAGGED' ? 'bg-red-100 text-red-800' :
                      'bg-yellow-100 text-yellow-800'
                    }`}>
                      {trx.status}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}

export default Dashboard
```

- [ ] **Step 7: Create Transfer page**

```jsx
// web-frontend/src/pages/Transfer.jsx
import { useState } from 'react'
import axios from 'axios'

const ACCOUNT_ID = '550e8400-e29b-41d4-a716-446655440000'

function Transfer() {
  const [form, setForm] = useState({
    counterpartyAccountId: '',
    amount: '',
    merchantName: '',
    category: '',
    description: '',
    clientRef: ''
  })
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError(null)
    setResult(null)

    try {
      const res = await axios.post('/transactions/transfer', {
        accountId: ACCOUNT_ID,
        ...form,
        amount: parseFloat(form.amount)
      })
      setResult(res.data)
    } catch (err) {
      setError(err.response?.data?.message || 'Transfer failed')
    }
  }

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Transfer Funds</h1>

      <div className="bg-white shadow rounded-lg p-6">
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-gray-700">Recipient Account ID</label>
            <input
              type="text"
              value={form.counterpartyAccountId}
              onChange={(e) => setForm({ ...form, counterpartyAccountId: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              required
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Amount (IDR)</label>
            <input
              type="number"
              value={form.amount}
              onChange={(e) => setForm({ ...form, amount: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700">Merchant Name</label>
              <input
                type="text"
                value={form.merchantName}
                onChange={(e) => setForm({ ...form, merchantName: e.target.value })}
                className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700">Category</label>
              <input
                type="text"
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
                className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              />
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Description</label>
            <input
              type="text"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Client Reference (for idempotency test)</label>
            <input
              type="text"
              value={form.clientRef}
              onChange={(e) => setForm({ ...form, clientRef: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              placeholder="Use same ref to test idempotency"
              required
            />
          </div>

          <button
            type="submit"
            className="w-full flex justify-center py-2 px-4 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500"
          >
            Submit Transfer
          </button>
        </form>

        {result && (
          <div className="mt-4 p-4 bg-green-50 border border-green-200 rounded-md">
            <p className="text-green-800">Transfer submitted successfully!</p>
            <p className="text-sm text-green-600">Transaction ID: {result.id}</p>
            <p className="text-sm text-green-600">Status: {result.status}</p>
          </div>
        )}

        {error && (
          <div className="mt-4 p-4 bg-red-50 border border-red-200 rounded-md">
            <p className="text-red-800">{error}</p>
          </div>
        )}
      </div>
    </div>
  )
}

export default Transfer
```

- [ ] **Step 8: Create Transactions page with search**

```jsx
// web-frontend/src/pages/Transactions.jsx
import { useState, useEffect } from 'react'
import axios from 'axios'

const ACCOUNT_ID = '550e8400-e29b-41d4-a716-446655440000'

function Transactions() {
  const [transactions, setTransactions] = useState([])
  const [searchMerchant, setSearchMerchant] = useState('')
  const [searchResults, setSearchResults] = useState(null)

  useEffect(() => {
    fetchTransactions()
  }, [])

  const fetchTransactions = async () => {
    try {
      const res = await axios.get(`/transactions/account/${ACCOUNT_ID}`)
      setTransactions(res.data)
    } catch (err) {
      console.error('Failed to fetch transactions:', err)
    }
  }

  const handleSearch = async () => {
    try {
      const params = { accountId: ACCOUNT_ID }
      if (searchMerchant) params.merchantName = searchMerchant
      const res = await axios.get('/reporting/transactions/search', { params })
      setSearchResults(res.data)
    } catch (err) {
      console.error('Search failed:', err)
    }
  }

  const displayData = searchResults || transactions

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Transaction History</h1>

      <div className="bg-white shadow rounded-lg p-6 mb-6">
        <div className="flex space-x-4">
          <input
            type="text"
            value={searchMerchant}
            onChange={(e) => setSearchMerchant(e.target.value)}
            placeholder="Search by merchant name..."
            className="flex-1 border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
          />
          <button
            onClick={handleSearch}
            className="px-4 py-2 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700"
          >
            Search
          </button>
          {searchResults && (
            <button
              onClick={() => { setSearchResults(null); setSearchMerchant(''); }}
              className="px-4 py-2 border border-gray-300 rounded-md shadow-sm text-sm font-medium text-gray-700 bg-white hover:bg-gray-50"
            >
              Clear
            </button>
          )}
        </div>
      </div>

      <div className="bg-white shadow rounded-lg p-6">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-gray-200">
            <thead>
              <tr>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Date</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Ref</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Merchant</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Category</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Type</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Amount</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {displayData.map((trx) => (
                <tr key={trx.id}>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                    {new Date(trx.createdAt).toLocaleDateString()}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.refNumber}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.merchantName || '-'}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.category || '-'}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.type}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                    Rp {trx.amount?.toLocaleString()}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <span className={`px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${
                      trx.status === 'COMPLETED' ? 'bg-green-100 text-green-800' :
                      trx.status === 'FLAGGED' ? 'bg-red-100 text-red-800' :
                      'bg-yellow-100 text-yellow-800'
                    }`}>
                      {trx.status}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}

export default Transactions
```

- [ ] **Step 9: Create FraudReview page**

```jsx
// web-frontend/src/pages/FraudReview.jsx
import { useState } from 'react'

function FraudReview() {
  const [searchTerm, setSearchTerm] = useState('')

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Fraud Review Queue</h1>

      <div className="bg-white shadow rounded-lg p-6 mb-6">
        <div className="flex space-x-4">
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder="Search flagged transactions..."
            className="flex-1 border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
          />
          <button className="px-4 py-2 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700">
            Search
          </button>
        </div>
      </div>

      <div className="bg-white shadow rounded-lg p-6">
        <p className="text-gray-500 text-center py-8">
          Flagged transactions will appear here for manual review.
          <br />
          Trigger fraud rules from the Transfer page (send 6+ transactions quickly for velocity check).
        </p>
      </div>
    </div>
  )
}

export default FraudReview
```

- [ ] **Step 10: Create NewAccount page**

```jsx
// web-frontend/src/pages/NewAccount.jsx
import { useState } from 'react'
import axios from 'axios'

function NewAccount() {
  const [form, setForm] = useState({
    accountNumber: '',
    accountType: 'SAVINGS',
    initialDeposit: ''
  })
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError(null)
    setResult(null)

    try {
      const res = await axios.post('/accounts', {
        ...form,
        initialDeposit: parseFloat(form.initialDeposit)
      })
      setResult(res.data)
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create account')
    }
  }

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Open New Account</h1>

      <div className="bg-white shadow rounded-lg p-6 max-w-md">
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-gray-700">Account Number</label>
            <input
              type="text"
              value={form.accountNumber}
              onChange={(e) => setForm({ ...form, accountNumber: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              placeholder="e.g., 1234567890"
              required
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Account Type</label>
            <select
              value={form.accountType}
              onChange={(e) => setForm({ ...form, accountType: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
            >
              <option value="SAVINGS">Savings</option>
              <option value="CURRENT">Current</option>
            </select>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Initial Deposit (IDR)</label>
            <input
              type="number"
              value={form.initialDeposit}
              onChange={(e) => setForm({ ...form, initialDeposit: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              required
            />
          </div>

          <button
            type="submit"
            className="w-full flex justify-center py-2 px-4 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500"
          >
            Create Account
          </button>
        </form>

        {result && (
          <div className="mt-4 p-4 bg-green-50 border border-green-200 rounded-md">
            <p className="text-green-800">Account created successfully!</p>
            <p className="text-sm text-green-600">Account ID: {result.id}</p>
            <p className="text-sm text-green-600">Account Number: {result.accountNumber}</p>
          </div>
        )}

        {error && (
          <div className="mt-4 p-4 bg-red-50 border border-red-200 rounded-md">
            <p className="text-red-800">{error}</p>
          </div>
        )}
      </div>
    </div>
  )
}

export default NewAccount
```

- [ ] **Step 11: Create index.css and Dockerfile**

```css
/* web-frontend/src/index.css */
@tailwind base;
@tailwind components;
@tailwind utilities;
```

```dockerfile
# web-frontend/Dockerfile
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 3000
CMD ["nginx", "-g", "daemon off;"]
```

```nginx
# web-frontend/nginx.conf
server {
    listen 3000;
    location / {
        root /usr/share/nginx/html;
        index index.html;
        try_files $uri $uri/ /index.html;
    }
    location /accounts {
        proxy_pass http://api-gateway:8080;
    }
    location /transactions {
        proxy_pass http://api-gateway:8080;
    }
    location /reporting {
        proxy_pass http://api-gateway:8080;
    }
}
```

- [ ] **Step 12: Commit frontend**

```bash
git add web-frontend/
git commit -m "feat(frontend): add React dashboard with all pages"
```

---

## Task 9: Integration Testing & Verification

**Covers:** All User Stories, Tech Showcase Mapping

- [ ] **Step 1: Start infrastructure services**

```bash
docker-compose up -d postgres-account postgres-transaction postgres-fraud postgres-reporting redis kafka elasticsearch
```

- [ ] **Step 2: Wait for services to be healthy and create Kafka topics**

```bash
# Wait for Kafka to be ready
sleep 30

# Create topics
docker exec kafka kafka-topics --create --topic trx.created --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic trx.evaluated --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic trx.completed --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic account.events --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
docker exec kafka kafka-topics --create --topic fraud.alerts --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1 --if-not-exists
```

- [ ] **Step 3: Build and start all services**

```bash
docker-compose up -d --build
```

- [ ] **Step 4: Verify all services are running**

```bash
# Check health
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
curl http://localhost:8084/actuator/health
curl http://localhost:8085/actuator/health
```

- [ ] **Step 5: Test account creation**

```bash
curl -X POST http://localhost:8080/accounts \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"1234567890","accountType":"SAVINGS","initialDeposit":10000000}'
```

- [ ] **Step 6: Test transfer and idempotency**

```bash
# First transfer
curl -X POST http://localhost:8080/transactions/transfer \
  -H "Content-Type: application/json" \
  -d '{"accountId":"<account-id>","counterpartyAccountId":"<counterparty-id>","amount":500000,"clientRef":"REF-001"}'

# Duplicate (should fail with idempotency error)
curl -X POST http://localhost:8080/transactions/transfer \
  -H "Content-Type: application/json" \
  -d '{"accountId":"<account-id>","counterpartyAccountId":"<counterparty-id>","amount":500000,"clientRef":"REF-001"}'
```

- [ ] **Step 7: Test velocity fraud (6 rapid transfers)**

```bash
for i in {1..6}; do
  curl -X POST http://localhost:8080/transactions/transfer \
    -H "Content-Type: application/json" \
    -d "{\"accountId\":\"<account-id>\",\"counterpartyAccountId\":\"<counterparty-id>\",\"amount\":100000,\"clientRef\":\"VELOCITY-$i\"}"
done
# Check fraud review - last transaction should be FLAGGED
```

- [ ] **Step 8: Test Elasticsearch search**

```bash
curl "http://localhost:8080/reporting/transactions/search?accountId=<account-id>&merchantName=test"
```

- [ ] **Step 9: Access frontend**

Open http://localhost:3000 in browser

- [ ] **Step 10: Commit integration test results**

```bash
git add .
git commit -m "test: verify integration with all services"
```

---

## Summary

| Task | Service | Tech Showcase |
|------|---------|---------------|
| 1 | Infrastructure | Docker Compose, PostgreSQL, Redis, Kafka KRaft, Elasticsearch |
| 2 | Account Service | Spring IoC (Strategy Pattern), Redis Cache |
| 3 | Transaction Service | Transactional Outbox, Advanced SQL, Idempotency |
| 4 | Fraud Service | Spring IoC (Rule Engine), Redis INCR, Kafka Consumer |
| 5 | Reporting Service | Elasticsearch Full-text Search, Aggregations |
| 6 | Notification Service | Kafka Consumer, Redis Deduplication |
| 7 | API Gateway | Spring Cloud Gateway Routing |
| 8 | Frontend | React, Vite, Tailwind, Real-time Updates |
| 9 | Integration | End-to-end Testing |
