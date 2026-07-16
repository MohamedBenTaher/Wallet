# Wallet API — Progress Tracker

Check items off as you go. Each milestone maps to the spec (`wallet-api-spec.md`). Don't move to the next milestone until the "done when" line at the bottom of the current one is true — that's what keeps this from turning into a rushed feature list.

---

## Milestone 0 — Project setup

- [x] Init Spring Boot project (Spring Initializr or manual), Gradle Kotlin DSL
- [x] Confirm dependencies from `build.gradle.kts` resolve, project builds
- [x] Postgres running locally via Docker Compose (port 5433, OrbStack on 5432)
- [x] App connects to Postgres on startup, no errors
- [x] Git repo initialized, first commit

**Done when:** `./gradlew bootRun` starts cleanly against local Postgres. ✅

---

## Milestone 1 — Entities + repositories + basic CRUD

- [x] `Account` entity: id, owner name, currency, balance, version
- [x] `Transaction` entity: id, type, amount, source/destination account, status, idempotency key, created_at
- [x] `AccountRepository`, `TransactionRepository` (Spring Data JPA)
- [x] `POST /accounts` — create account
- [x] `GET /accounts/{id}` — fetch account + balance
- [x] `GET /accounts/{id}/transactions` — list transactions for account
- [ ] Basic `@DataJpaTest` for repositories

**Done when:** you can create an account and fetch it back via Postman/curl, and a repository test passes against a real DB.

---

## Milestone 2 — Deposit/withdraw with validation + exception handling

- [x] DTOs for request/response (don't expose entities directly)
- [x] `POST /accounts/{id}/deposit`
- [x] `POST /accounts/{id}/withdraw`
- [x] Bean Validation on request bodies (`@NotNull`, positive amount, etc.)
- [ ] Custom exceptions: `AccountNotFoundException`, `InsufficientFundsException`, `InvalidAmountException`
- [ ] `@ControllerAdvice` global handler mapping exceptions → correct HTTP status + structured error body
- [ ] Withdraw correctly rejects when balance insufficient (`422`)
- [ ] `@WebMvcTest` for controller layer (mock the service)

**Done when:** invalid input and insufficient-funds cases return clean, correct error responses — not stack traces or generic 500s.

---

## Milestone 3 — Transfer with `@Transactional`

- [x] `POST /transfers` endpoint
- [x] Service method wrapped in `@Transactional`
- [x] Debit source + credit destination happen atomically (verified manually with curl)
- [ ] Write a test that forces a failure mid-transfer (e.g. destination account doesn't exist) and asserts the source account was NOT debited — rollback actually works
- [ ] Transfer between two real accounts succeeds end-to-end in a test

**Done when:** you have a passing test that proves rollback works, not just a transfer that succeeds on the happy path.

---

## Milestone 4 — Idempotency keys

- [x] Add `idempotency_key` column with a unique constraint on `Transaction`
- [x] Deposit/withdraw/transfer all accept `idempotencyKey` in the request
- [x] Check-before-insert logic: replaying the same key returns the original transaction's result instead of reprocessing (verified via curl)
- [ ] Test: fire the same request twice with the same key, assert balance only changed once
- [ ] Test: fire the same request twice with different keys, assert balance changed twice

**Done when:** replaying a request is provably safe — this is the concept that later becomes the outbox dedup key in Phase 2.

---

## Milestone 5 — Optimistic locking + concurrency test (the important one)

- [x] `@Version` field on `Account`
- [ ] Catch `OptimisticLockingFailureException` in the service layer, map to `409 Conflict`
- [ ] Write a concurrency test: spin up N threads calling withdraw on the same account simultaneously, where the account only has enough balance for one to succeed
- [ ] Assert: exactly one withdrawal succeeds, the rest get `409`, and the final balance is never negative
- [ ] (Stretch) Try the same test without `@Version` first, watch it fail/produce a negative balance, then add locking and watch it pass — this is the most useful five minutes of the whole project

**Done when:** you've watched the race condition actually happen once, then watched your fix prevent it. Don't skip the stretch step if you can help it — reading about race conditions and seeing one are very different.

---

## Milestone 6 — Auth (Spring Security + JWT)

- [ ] `POST /auth/login` — issues a JWT for a hardcoded or simple user store
- [ ] JWT filter validating the token on protected endpoints
- [ ] All `/accounts/**` and `/transfers/**` endpoints require a valid token
- [ ] `spring-security-test` used to write authenticated controller tests
- [ ] Unauthorized requests correctly return `401`

**Done when:** hitting any wallet endpoint without a token fails, and your tests authenticate properly rather than disabling security for tests.

---

## Milestone 7 — Full test suite with Testcontainers

- [ ] Replace any H2 usage with Testcontainers Postgres
- [ ] At least one full `@SpringBootTest` covering the transfer flow end-to-end against real Postgres
- [ ] Test suite runs cleanly with `./gradlew test`, no flaky failures
- [ ] Reasonable coverage on service layer (aim for meaningful tests, not just coverage %)

**Done when:** `./gradlew test` passes consistently and exercises real Postgres behavior, not an in-memory approximation.

---

## Milestone 8 — Actuator + Dockerize

- [ ] `/actuator/health` and `/actuator/metrics` enabled and working
- [ ] `Dockerfile` for the app
- [ ] `docker-compose.yml` running app + Postgres together
- [ ] `docker-compose up` works from a clean clone with no manual steps

**Done when:** someone else could clone the repo and have it running with one command.

---

## Wrap-up

- [ ] README written (your style — no badge wall, plain and specific)
- [ ] Push to GitHub, pin if it's a strong piece of the portfolio
- [ ] Note what you'd change for Phase 2 (multi-service, Kafka, outbox) — this becomes the bridge into the advanced gateway/ledger project

---

**Progress:** 1 / 8 milestones complete (M0 fully done; M1–M4 partially implemented, tests pending)
