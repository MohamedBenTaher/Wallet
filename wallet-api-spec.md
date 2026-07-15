# Wallet API — Spring Boot Fundamentals Project

**Goal:** Reinforce core Spring Boot skills (JPA, validation, transactions, testing, security) by building one well-made service — a wallet/transactions API where users can deposit, withdraw, and transfer money between accounts.

This is deliberately a single service, no Kafka, no microservices. The point is depth on Spring Boot itself. It becomes Phase 1 — once solid, we extend it into the distributed/event-driven version from the earlier conversation as Phase 2.

Why a wallet API and not another CRUD app: money movement forces you to actually use transactions, concurrency control, and validation correctly — not just wire up endpoints. It's the same domain complexity as the "ledger" idea, just scoped to one service so you can focus on Spring Boot mechanics.

---

## 1. What each part teaches you

| Feature | Spring Boot concept it reinforces |
|---|---|
| Account + Transaction entities | Spring Data JPA, relationships, `@Entity` mapping |
| Deposit/withdraw/transfer endpoints | REST controllers, DTOs, request/response separation |
| Insufficient funds, invalid account, etc. | `@ControllerAdvice` global exception handling |
| Input validation (amounts, account IDs) | Bean Validation (`@Valid`, `@NotNull`, custom validators) |
| Transfer between two accounts | `@Transactional`, atomicity |
| Concurrent withdrawals on same account | Optimistic locking (`@Version`), understanding race conditions |
| Retry-safe deposits | Idempotency keys (unique constraint + check-before-insert) |
| Auth on endpoints | Spring Security basics, JWT |
| Repository/service tests | JUnit 5, Mockito, `@DataJpaTest` |
| Full-stack request tests | `@SpringBootTest` + Testcontainers (real Postgres, not H2) |
| Startup config, health checks | Spring Boot Actuator |

---

## 2. Core domain

- **Account**: id, owner name, currency, balance, version (for optimistic locking)
- **Transaction**: id, type (DEPOSIT / WITHDRAW / TRANSFER), amount, source account, destination account (nullable for deposit/withdraw), status, idempotency key, created_at

## 3. Endpoints

```
POST   /accounts                  create account
GET    /accounts/{id}             get account + balance
POST   /accounts/{id}/deposit     body: { amount, idempotencyKey }
POST   /accounts/{id}/withdraw    body: { amount, idempotencyKey }
POST   /transfers                 body: { fromAccountId, toAccountId, amount, idempotencyKey }
GET    /accounts/{id}/transactions
```

## 4. Rules to implement (this is where the learning happens)

- Withdraw/transfer must fail cleanly with `422` if balance is insufficient — never allow negative balance
- Every write endpoint accepts an `idempotencyKey`; replaying the same key returns the original result instead of double-processing
- Transfer must be atomic: either both accounts update or neither does (`@Transactional`, rollback on failure)
- Two concurrent withdrawals on the same account must not both succeed if only one has sufficient funds — this is where you'll deliberately write a test that fires concurrent requests and prove optimistic locking catches the race (`@Version` field, catch `OptimisticLockingFailureException`, return `409 Conflict`)
- All amounts as `BigDecimal`, never `double` (this trips up almost everyone — good to internalize early)

## 5. Testing (don't skip this — it's half the learning)

- `@DataJpaTest` for repository layer
- `@WebMvcTest` + Mockito for controller layer in isolation
- `@SpringBootTest` + Testcontainers (real Postgres) for at least the transfer flow end-to-end
- One deliberate concurrency test: spin up N threads hitting withdraw on the same account simultaneously, assert the balance never goes negative and exactly one succeeds if funds only cover one

## 6. Stack

- Spring Boot 3.x, Java 21
- Spring Data JPA + Postgres
- Spring Security + JWT (keep it simple — one `/auth/login` endpoint issuing a token, no OAuth provider needed)
- Bean Validation
- JUnit 5, Mockito, Testcontainers
- Spring Boot Actuator (`/health`, `/metrics`)
- Docker Compose (app + Postgres) for local run

## 7. Milestones

1. **Entities + repositories + basic CRUD** — get comfortable with JPA mapping and relationships first
2. **Deposit/withdraw with validation and exception handling** — `@ControllerAdvice`, Bean Validation
3. **Transfer with `@Transactional`** — prove atomicity with a test that forces a failure mid-transfer and asserts rollback
4. **Idempotency keys** — unique constraint on key, check-before-insert logic
5. **Optimistic locking + concurrency test** — this milestone is the actual point of the project; don't rush it
6. **Auth (Spring Security + JWT)** — lock down the endpoints
7. **Full test suite with Testcontainers** — replace any H2 usage with real Postgres via Testcontainers
8. **Actuator + Dockerize**

## 8. What this sets up for Phase 2

Once this is solid, it maps directly onto the advanced project: the idempotency key logic becomes the outbox pattern's dedup key, the optimistic locking becomes the concurrency-safety foundation for the distributed ledger, and this single service becomes one of several services in the event-driven order system (or the payments engine from before). Nothing here is throwaway — it's the same domain, one service instead of several, no Kafka yet.

---

**Suggested pace:** this is a "1-2 evenings per milestone" project if you're being thorough with tests, not rushing to the next feature. The concurrency test in milestone 5 is worth spending real time on — it's the single most interview-relevant piece here.
