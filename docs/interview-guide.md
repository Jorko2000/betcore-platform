# Efbet Mid Java Developer — project presentation guide

## 90-second introduction

"I built BetCore as an independent sportsbook backend to demonstrate the kind of distributed Java engineering used in high-traffic gaming products. It is based on Java 21, Spring Boot, Hibernate, PostgreSQL, Redis and Kafka—the core technologies named in the role.

I split the system into four bounded contexts: Sportsbook owns fixtures and odds, Betting validates and records accepted bets, Wallet owns the demo-credit ledger, and Settlement consumes bet and result events. Each service owns its own database and schema migrations.

The most important design decisions are around correctness. A bet uses an idempotency key, stores an immutable odds snapshot, and reserves stake before acceptance. The bet and its Kafka message are persisted through a transactional outbox. Wallet commands use row locking, a version column, unique references and an immutable ledger. Settlement is asynchronous and handles duplicate and out-of-order events. I also included a PostgreSQL reconciliation function, automated tests, OpenAPI, metrics, Docker Compose and a small React client.

I would be happy to walk through the bet-placement flow, the outbox, or the settlement failure scenarios." 

## Questions you should be ready to answer

### Why Java 21?

It is the exact language baseline named by the vacancy. The project uses records for immutable API/event DTOs, modern switch/collection APIs where useful, and a supported LTS runtime. The emphasis remains on core Java, transaction boundaries, concurrency, and maintainability rather than using new language syntax for its own sake.

### Why microservices instead of a monolith?

The domain has different scaling and consistency characteristics: odds reads are cache-heavy, wallet writes require strict consistency, bet acceptance has an idempotency boundary, and settlement is asynchronous. Separate services give clear ownership and independent deployment/scaling, but they add network failure, eventual consistency, duplicated operational work and distributed tracing needs. I would not split a small product into services without those boundaries and team-scale reasons.

### Why PostgreSQL and Hibernate?

The core data is relational: events, selections, accepted bets, wallet entries and settlement projections have clear constraints and query patterns. PostgreSQL provides transactions, constraints, indexes and stored functions. Hibernate/Spring Data JPA handles aggregates and normal persistence, while Flyway owns schema evolution. I would use native SQL deliberately for reporting or performance-critical queries rather than forcing every use case through an ORM.

### Why Redis?

Open fixture reads are frequent and can tolerate a short cache lifetime. A cache-aside strategy reduces database load, while mutation paths evict affected data. Wallet balances are cached only as read projections; the authoritative balance and ledger remain in PostgreSQL. A production design needs explicit TTL, fallback and cache-stampede policies.

### Why Kafka instead of calling Settlement synchronously?

Bet acceptance must not wait for every downstream consumer. Kafka decouples settlement and future analytics/notifications from the request path. The outbox avoids a dual-write gap between committing a bet and publishing its event. Delivery is at-least-once, so consumers must be idempotent.

### How do you prevent duplicate bets?

The API requires an `Idempotency-Key`, unique per user in PostgreSQL. The bet ID is deterministic from the user and idempotency key, so retries use the same wallet reservation reference. The wallet ledger enforces a unique reference ID as a second layer of protection.

### What happens if the wallet reservation succeeds but the bet database write fails?

The command attempts a compensating release using a different deterministic ledger reference. In a production implementation I would persist an explicit saga state before the external call and run a reconciliation worker for failed compensations; an in-process catch block alone cannot guarantee recovery after a process crash.

### How do you protect wallet balance under concurrency?

The service loads the wallet with `PESSIMISTIC_WRITE`, checks available funds and writes the new balance and ledger entry in one transaction. `@Version` adds optimistic concurrency detection for other update paths. The database also enforces non-negative balance and uniqueness of reference IDs. I would test this with concurrent integration tests using Testcontainers.

### How would you tune JVM performance?

First establish a Gatling baseline and inspect p95/p99 latency, throughput and errors. Use JFR to find allocation pressure, lock contention and GC pauses. Inspect connection-pool saturation and PostgreSQL query plans. Tune heap/GC only after identifying a bottleneck; monitor memory and CPU under the same representative load.

## Demo checklist

1. Start PostgreSQL, Redis, Redpanda and all four services.
2. Open Swagger and show the service boundaries.
3. Add demo credits and inspect the ledger.
4. Place a bet with a unique idempotency key.
5. Repeat the same request and show that the bet and charge are not duplicated.
6. Declare a winning result and trace `event.resulted` through Settlement and `bet.settled` back to Betting.
7. Show the ledger balance and PostgreSQL reconciliation function.
8. Show unit tests, migrations, Prometheus targets and the Gatling scenario.

## Honest scope statement

This is a portfolio demonstration, not a licensed or production-ready gambling system. Be transparent that the web demo uses a demo user ID header instead of JWT/OIDC, the operator endpoints are sandbox-only, and real-money payments, regulatory checks and responsible-gambling controls are not integrated. Explain how you would add those safely rather than claiming they already exist.
