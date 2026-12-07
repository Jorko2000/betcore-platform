# Architecture and engineering decisions

## Context and non-goals

BetCore is a portfolio demonstration of a distributed sportsbook backend. It models sports data, bet placement, demo-credit accounting, and settlement. It deliberately excludes real-money flows, payment integrations, production identity verification, licensed odds/result feeds, and any production wagering enablement.

## Bounded contexts

### Sportsbook

Owns fixture, market-selection and odds data. A selection is identified independently from its event, and a bet stores a **price snapshot** at placement time. Later odds changes must not retroactively change accepted bets. The public fixture response is cached in Redis; odds updates and result declarations evict the fixture cache.

### Wallet

Owns the available demo-credit balance and append-only ledger. A balance is a mutable projection; the ledger is the auditable record. Every command carries a globally unique `referenceId` to make retries idempotent. Wallet mutations acquire a pessimistic row lock and the entity also has an optimistic `@Version` field. A PostgreSQL function independently recomputes the ledger balance for reconciliation.

Ledger operations:

- `DEMO_CREDIT`: increases the sandbox balance.
- `STAKE_RESERVE`: decreases the available balance.
- `STAKE_RELEASE`: compensates a reservation when bet persistence fails.
- `BET_PAYOUT`: credits a winning demo bet.

The wallet rejects a reservation that would make the balance negative. Amounts use `BigDecimal` and `NUMERIC(19,2)`, never binary floating point.

### Betting

Owns accepted bets and their immutable selection/odds snapshots. The `Idempotency-Key` is scoped to the user and protected by a database unique constraint. A deterministic bet UUID is derived from user ID + idempotency key so that retries across the service boundary use the same wallet reservation reference.

Placement flow:

1. Return the original bet for an already accepted idempotency key.
2. Fetch authoritative current quotes from Sportsbook.
3. Verify event status, selection status and start time; reject duplicate event selections in the simple demo ruleset.
4. Calculate total decimal odds and potential payout with `BigDecimal`.
5. Reserve the stake with Wallet.
6. Commit the bet and a `bet.placed` outbox record in one database transaction.
7. If persistence fails, issue a compensating wallet release.

The current saga is intentionally small and synchronous during reservation. A production system would normally add a durable saga state machine, timeout/reconciliation jobs and operator-visible stuck-reservation handling.

### Settlement

Consumes `bet.placed` and `event.resulted`. It stores a local projection so that it does not query another service's database. `event_results` also allows the consumer to handle messages arriving out of order: a result can be stored before its related bet projection arrives.

A single accumulator is lost as soon as one selection loses. It is won only when all selections have a winning result. The wallet payout uses a unique `betId:PAYOUT` reference. Settlement status is emitted through its own transactional outbox as `bet.settled`; Betting consumes that event to update its read model.

## Event contracts

| Topic | Producer | Consumer | Purpose |
|---|---|---|---|
| `bet.placed` | Betting outbox | Settlement | Accepted immutable bet snapshot |
| `event.resulted` | Sportsbook outbox | Settlement | Fixture result declaration |
| `bet.settled` | Settlement outbox | Betting | Final WON / LOST bet status |

Messages are JSON records defined in `common-events`. Outbox dispatch is at-least-once: a process can crash after Kafka accepts a record but before `published_at` is committed. Consumers and wallet commands are therefore idempotent. The sample publisher is intentionally simple; a multi-replica production implementation should use row claiming (`FOR UPDATE SKIP LOCKED`), bounded retries, dead-letter handling and outbox lag monitoring.

## Design techniques demonstrated

- **Database per service:** each context has a separate PostgreSQL database and Flyway migration history.
- **Transactional outbox:** domain state and outgoing event are committed together.
- **Idempotency:** database unique constraints and deterministic wallet references protect against retries.
- **Saga compensation:** release a reserved stake if the bet transaction fails.
- **Optimistic + pessimistic concurrency:** `@Version` and `PESSIMISTIC_WRITE` protect wallet balance updates.
- **CQRS-style projection:** settlement consumes event messages into its own view; Betting maintains a final-status projection.
- **Repository and service layers:** persistence is isolated from use-case orchestration.
- **DTO boundaries:** REST responses do not expose JPA entities.
- **Domain service:** `OddsCalculator` centralizes decimal-odds calculations.
- **Cache-aside:** Redis caches open fixtures and wallet balance reads; writes evict corresponding keys.
- **Schema evolution:** Flyway migrations own the database schema; Hibernate runs in `validate` mode.
- **Observability:** Actuator, Micrometer Prometheus registry, Prometheus and Grafana are wired into the local environment.

## Failure scenarios to discuss

| Failure | Expected handling |
|---|---|
| Sportsbook unavailable | Bet placement fails before wallet reservation; no stake is removed. |
| Wallet rejects reservation | Bet is not persisted. |
| Betting DB fails after reservation | Compensating release is attempted; a production extension needs durable compensation retry. |
| Kafka unavailable | Outbox rows remain unpublished and are retried. |
| Kafka delivers a duplicate | Settlement checks bet identity; wallet references are unique; status updates are monotonic. |
| Result arrives before bet event | Settlement persists the result and applies it when the bet event arrives. |
| Wallet payout succeeds but settlement transaction rolls back | Kafka redelivery retries; the same wallet reference prevents a second credit. |
| Redis unavailable | Cache operations can fail depending on deployment configuration; production should configure a cache error policy and graceful fallback. |

## Production hardening backlog

1. Add OAuth2/OIDC identity, JWT validation, role-based authorization and ownership checks. Internal APIs need mTLS or short-lived service credentials; do not expose `/internal/**` publicly.
2. Add age verification, KYC/AML, jurisdiction/licensing controls, self-exclusion, cooling-off, configurable deposit/stake/session limits and responsible-gambling monitoring.
3. Integrate certified sports data and result providers with signature verification, event versioning and operator approval workflows.
4. Add fraud/risk checks, device signals, velocity limits and manual review queues.
5. Introduce a durable saga state machine, reservation expiry, automated compensation and reconciliation dashboards.
6. Add Kafka schema registry, schema compatibility policy, DLTs and consumer lag alerts.
7. Add multi-replica outbox claiming, connection pooling, partitioning strategy, database backups and disaster recovery drills.
8. Add Gatling load scenarios, JFR profiling, heap/GC analysis, database `EXPLAIN (ANALYZE, BUFFERS)`, query/index review and SLO-based alerting.

## JVM and database tuning checklist

- Capture baseline throughput and p50/p95/p99 latency before optimizing.
- Use JFR (`jcmd <pid> JFR.start`) to inspect allocation hotspots, lock contention and GC pauses.
- Compare G1GC pause behavior with container-aware heap sizing; avoid blindly setting a large fixed `-Xmx`.
- Inspect connection-pool utilization and transaction duration before increasing pool size.
- Use `EXPLAIN (ANALYZE, BUFFERS)` for event status/start-time, user bet history, ledger history and event settlement queries.
- Keep database transactions short; do not perform slow external requests inside a database lock scope in a production redesign.
