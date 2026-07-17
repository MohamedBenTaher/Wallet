# Wallet API

A transactional wallet service built with Spring Boot — supports accounts, deposits, withdrawals, transfers, idempotency keys, optimistic locking, and JWT auth.

## Quick start

### Prerequisites
- Java 21
- Docker + Docker Compose (OrbStack or Docker Desktop)
- No Postgres installed — the compose file handles it

### Run locally

```bash
# 1. Start only Postgres (app runs from your IDE / terminal)
docker compose up postgres -d

# 2. Boot the app (needs a one-time Gradle build)
./gradlew bootRun
```

### Run everything with Docker

```bash
# Build the JAR first
./gradlew clean bootJar

# Start both app + Postgres
docker compose up -d --build
```

The app listens on `http://localhost:8080`.

## API

All wallet endpoints require a JWT token (see Auth section below).

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/auth/login` | Get a JWT (`{"username":"admin","password":"password"}`) |
| `POST` | `/accounts` | Create an account |
| `GET` | `/accounts/{id}` | Get account + balance |
| `GET` | `/accounts/{id}/transactions` | List transactions for an account |
| `POST` | `/accounts/{id}/deposit` | Deposit money |
| `POST` | `/accounts/{id}/withdraw` | Withdraw money |
| `POST` | `/transfers` | Transfer between two accounts |

### Auth

```
# Get a token
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password"}'

# Use it
curl http://localhost:8080/accounts/abc123 \
  -H "Authorization: Bearer <token>"
```

No token → `401`. Hardcoded credentials: `admin` / `password`.

### Example flow

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password"}' | jq -r '.token')

# Create Alice
ALICE=$(curl -s -X POST http://localhost:8080/accounts \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"ownerName":"Alice","currency":"EURO"}' | jq -r '.id')

# Deposit 100
curl -s -X POST "http://localhost:8080/accounts/$ALICE/deposit" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"amount":100,"idempotencyKey":"dep-1"}'

# Withdraw 30
curl -s -X POST "http://localhost:8080/accounts/$ALICE/withdraw" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"amount":30,"idempotencyKey":"wd-1"}'
```

Idempotency: replaying the same `idempotencyKey` returns the original result without double-processing.

### Error responses

All errors return a structured JSON body — never stack traces:

```json
{"error": "Account not found: xyz", "status": 404}
{"error": "Insufficient funds for account ...", "status": 422}
{"error": "Concurrent update conflict — please retry", "status": 409}
{"error": "Invalid amount: -10. Amount must be positive.", "status": 400}
```

### Swagger

```
http://localhost:8080/swagger-ui/index.html
```

### Actuator

```
http://localhost:8080/actuator/health
http://localhost:8080/actuator/metrics
```

## Tests

```bash
./gradlew test    # 14 tests across repositories, services, controllers
```

| Layer | Framework | What it tests |
|-------|-----------|---------------|
| Repository | `@DataJpaTest` + H2 | Entity mapping, custom queries |
| Service | `@DataJpaTest` + `@Import` + `TransactionTemplate` | `@Transactional` rollback, idempotency, concurrency |
| Controller | `@WebMvcTest` + `@MockBean` + `MockMvc` | HTTP status codes, JSON shapes, `@ControllerAdvice` |

The concurrency test (10 threads, 1 account, 1 successful withdrawal) proves `@Version` prevents race conditions — remove it and the balance goes negative.

## Version choices

| Dependency | Version | Why |
|-----------|---------|-----|
| Spring Boot | 3.4.2 | Latest 3.4.x — supports Gradle 9 (3.3.x doesn't). 3.4.x still tracks the 3.x line without the 4.x migration churn. |
| Gradle | 9.5.1 | Latest stable. Requires Spring Boot ≥ 3.4. |
| Java | 21 | Current LTS. The Gradle toolchain enforces it — no manual SDK install needed. |
| PostgreSQL | 17 Alpine | Latest stable Postgres in a minimal image. |
| jjwt | 0.12.5 | Current stable before the 0.13.x line (which changed signing API). Lightest JWT lib with zero reflection. |
| Testcontainers | 1.20.6 | Latest 1.20.x. Blocked by OrbStack's Docker API (1.54) requiring a newer docker-java client than bundled. Falls back to H2. |
| springdoc | 2.5.0 | Latest stable for Spring Boot 3.x. Annotations stay independent of the implementation. |

## Project structure

```
src/
├── main/java/com/core/wallet/
│   ├── config/          SecurityConfig
│   ├── controllers/     AccountController, TransactionController, AuthController
│   ├── domain/          AccountDto, TransactionDto
│   ├── entities/        Account, Transaction
│   ├── exception/       AccountNotFoundException, InsufficientFundsException, InvalidAmountException, GlobalExceptionHandler
│   ├── reporsitory/     AccountRepository, TransactionRepository
│   ├── security/        JwtUtil, JwtFilter
│   └── services/        AccountService, TransactionService
└── test/java/com/core/wallet/
    ├── controllers/     AccountControllerTest
    ├── reporsitory/     RepositoriesTest
    └── services/        TransactionServiceRollbackTest, AccountServiceIdempotencyTest, ConcurrencyTest
```

## What's missing (Phase 2 ideas)

- **Outbox pattern** — write events to an outbox table in the same DB transaction, then relay to Kafka. The idempotency key becomes the dedup key on the consumer side.
- **Multi-service** — split into account-service and transaction-service with saga orchestration for transfers.
- **Real user store** — replace hardcoded `admin/password` with a `User` entity and password hashing.
- **Testcontainers** — swap H2 back to real Postgres once the OrbStack / docker-java version mismatch is resolved.
- **Flyway** — versioned schema migrations instead of `ddl-auto=update`.
