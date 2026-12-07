# BetCore — Sportsbook & Betting Platform (Portfolio Demo)

BetCore is an independent, educational sportsbook platform built to demonstrate the backend engineering skills requested in Efbet's Mid/Senior Java Developer advertisements. It is **not affiliated with Efbet**, does not reproduce Efbet's internal systems, and is not intended for real-money gambling.

The current starter implements a simulated sportsbook workflow with seeded fixtures, decimal odds, idempotent bet placement, a demo wallet ledger, Kafka-based event delivery, and asynchronous settlement. All balances are fictional demo credits. There are no real payment rails, deposits, withdrawals, or cash-outs.

## Technology choices

- Java 21, Spring Boot 3.5, Gradle multi-project build
- Spring Web, Hibernate / Spring Data JPA, Bean Validation
- PostgreSQL with one database per service and Flyway migrations
- Redis for read caching
- Redpanda (Kafka API) for asynchronous domain events
- JUnit 5, Mockito, Spring Boot Test, Testcontainers dependencies
- Resilience4j dependency for fault-tolerance extensions
- Springdoc OpenAPI / Swagger UI
- Actuator, Micrometer Prometheus registry, Prometheus and Grafana
- React + TypeScript + Vite demo client
- Docker Compose for local infrastructure

## Service map

| Service | Port | Responsibility | Own database |
|---|---:|---|---|
| Sportsbook | 8281 (container 8081) | Fixtures, markets, selections, odds, demo result declaration | `betcore_sportsbook` |
| Wallet | 8282 (container 8082) | Simulated credit balance, immutable ledger, stake reservation and payout | `betcore_wallet` |
| Betting | 8283 (container 8083) | Bet slip validation, odds snapshot, idempotent placement, transactional outbox | `betcore_betting` |
| Settlement | 8284 (container 8084) | Consumes bet/result events, evaluates selections, credits winning demo payout | `betcore_settlement` |
| PostgreSQL | 55432 (container 5432) | Separate logical databases for each service | — |
| Redis | 56379 (container 6379) | Sportsbook and wallet cache | — |
| Redpanda | 29093 (container listener 19092) | Kafka-compatible event broker | — |
| Prometheus | 9290 (container 9090) | Metrics scraping | — |
| Grafana | 3300 (container 3000) | Dashboards | — |

### Event flow

1. The user loads upcoming fixtures and current odds from Sportsbook.
2. Betting fetches the authoritative current price for every selected outcome; client-supplied prices are never trusted.
3. Betting reserves demo stake in Wallet using a deterministic reference derived from the idempotency key.
4. Betting commits the bet and an outbox record in the same PostgreSQL transaction.
5. The outbox publisher sends `bet.placed` to Kafka. Settlement consumes it and stores a local projection.
6. An operator/demo endpoint declares a fixture result. Sportsbook publishes `event.resulted`.
7. Settlement marks each affected selection WON/LOST. An accumulator is paid only when every selection wins. Wallet payout uses a unique ledger reference, making retries idempotent.

The design deliberately uses a **transactional outbox** for bet publication and **idempotent wallet references** across service boundaries. Kafka delivery is treated as at-least-once; consumers must therefore tolerate duplicates.

## Open the interactive portfolio preview

After the first successful GitHub Pages deployment, the public demo is available at [https://jorko2000.github.io/betcore-platform/](https://jorko2000.github.io/betcore-platform/) (create the repository with the exact name `betcore-platform`). See [`docs/GITHUB-PAGES.md`](docs/GITHUB-PAGES.md) for one-time repository setup. The Pages version is a browser-only interactive portfolio preview with fictional fixtures and demo credits; no backend is required.

## Local browser addresses

See [`docs/ACCESS-URLS.md`](docs/ACCESS-URLS.md) for the seven dedicated BetCore host URLs and run `./scripts/check-urls.ps1` in PowerShell to test them. BetCore uses host ports 5273, 8281–8284, 3300 and 9290 so it does not collide with common ports used by other development projects.

## Quick start (Docker Desktop)

1. Copy `.env.example` to `.env` and change the local passwords if desired.
2. From the project root run this Windows PowerShell script. It builds the Java images sequentially to limit Gradle memory usage, starts the Compose stack and tests the seven browser endpoints:

   ```powershell
   Set-ExecutionPolicy -Scope Process Bypass
   .\scripts\fix-and-start.ps1
   ```

   For later starts without rebuilding, use `.\scripts\start-betcore.ps1` or `docker compose up -d`.

3. Open the web client at `http://localhost:5273` (served by Nginx in Compose), Swagger UIs at:
   - `http://localhost:8281/swagger-ui.html`
   - `http://localhost:8282/swagger-ui.html`
   - `http://localhost:8283/swagger-ui.html`
   - `http://localhost:8284/swagger-ui.html`
4. Health checks:
   - `http://localhost:8281/actuator/health`
   - `http://localhost:8282/actuator/health`
   - `http://localhost:8283/actuator/health`
   - `http://localhost:8284/actuator/health`

The initial demo user ID is printed by the seed data documentation below. The demo wallet is initialized with zero credits; use the wallet's explicitly labelled demo-credit endpoint to add fictional credits.

### Run the React client locally

```bash
cd web-client
npm install
npm run dev
# Vite dev server: http://localhost:5274
```

The Vite dev server runs at `http://localhost:5274` (port `5274`) and proxies `/api/sportsbook`, `/api/wallet`, and `/api/betting` to the BetCore host ports `8281`–`8283`. For running the backend directly on the host with Gradle, its default ports are also `8281`–`8284`; Docker Compose overrides those to private container ports `8081`–`8084`. The web client is intentionally small so the interview discussion can focus on the Java backend.

### Run backend tests locally

Use Gradle 8.14+ with JDK 21:

```bash
gradle clean test
```

To build an individual service:

```bash
gradle :sportsbook-service:bootJar
gradle :wallet-service:bootJar
gradle :betting-service:bootJar
gradle :settlement-service:bootJar
```

## Demo API workflow

See [`docs/api-workflow.md`](docs/api-workflow.md) for example requests and a full end-to-end flow. See [`docs/architecture.md`](docs/architecture.md) for boundaries, consistency decisions, failure modes, and trade-offs.

## Important production gaps (intentional)

This is a portfolio-grade learning system, not a licensed production sportsbook. Before real deployment it would need, at minimum: full identity and JWT/OIDC integration, role-based access control, internal mTLS/service authentication, jurisdiction-specific licensing controls, KYC/AML and age-verification integrations, self-exclusion and responsible-gambling controls, audit/security review, fraud/risk controls, certified odds/result feeds, payment-provider integrations, secrets management, disaster recovery, and formal operational controls. The demo-credit endpoint and demo result-declaration endpoint must never be exposed in production.

### One-command demo (Windows PowerShell)

After Compose is healthy, run from the project root:

```powershell
.\scripts\demo.ps1
```

The script initializes fictional credits, places a demo bet on the seeded first fixture, declares that selection as the demo winner, and prints the settlement lookup URL.

> If this is not a clean first run and the service databases were not created, inspect the PostgreSQL volume. For a disposable local environment only, `docker compose down -v` removes the local data volume so the database initialization script can run again.

## Vacancy-to-project mapping

| Efbet requirement / advantage | BetCore evidence |
|---|---|
| Java 21 | Gradle Java toolchain and Java 21 runtime images |
| Spring Boot | Four independently deployable Spring Boot applications |
| Hibernate | JPA entities, relationships, optimistic versioning and repository queries |
| PostgreSQL / SQL schema | Separate service databases, constraints, indexes and Flyway migrations |
| Redis | Fixture and wallet read caching; distributed idempotency lock for bet commands |
| Apache Kafka | `bet.placed`, `event.resulted` and `bet.settled` event flow |
| Gradle | Multi-project Gradle build with shared event contracts |
| JUnit / Mockito | Odds calculation and idempotency unit tests; wallet Testcontainers integration test |
| Design patterns / clean code | Repository, service, DTO, domain-service, outbox, saga compensation and projection patterns |
| Stored functions | PostgreSQL ledger reconciliation function `fn_wallet_ledger_balance` |
| Microservices | Four bounded contexts with database ownership and REST/Kafka integration |
| JVM tuning | G1GC/container-aware memory defaults plus JFR and database tuning guide |
| Gatling | Starter load scenario for fixture and quote read throughput |

## Docker build memory troubleshooting

On Docker Desktop / WSL2 machines with limited memory, see [Docker build memory troubleshooting](docs/DOCKER-BUILD-MEMORY.md). Build the Java service images sequentially if a Gradle daemon disappears with `cannot allocate memory`.

## White page / local access recovery

Use the Windows PowerShell recovery script from the extracted project root:

```powershell
.\scripts\fix-and-start.ps1
```

It checks that Docker Desktop's Linux Engine is reachable, builds the four Spring Boot services and the React client sequentially to limit memory use, starts the Compose stack, then checks the seven browser URLs. To reuse already-built images, use:

```powershell
.\scripts\fix-and-start.ps1 -SkipBuild
```

The Spring Boot containers now expose health checks using `/actuator/health`. Betting waits for the Sportsbook and Wallet services to become healthy. The web client has a visible HTML loading fallback and an error boundary, so a failed frontend bundle or React render should show a diagnostic message instead of an unexplained white page. Each API service root (`http://localhost:8281` through `http://localhost:8284`) redirects to its Swagger UI.

The seven browser pages are listed in `docs/ACCESS-URLS.md`. Run `.\scripts\check-port-conflicts.ps1` to detect occupied host ports and `.\scripts\open-betcore.ps1` to open all seven local browser pages together.


## GitHub Pages — open the portfolio demo from GitHub

This repository includes an automatic GitHub Pages workflow. After you push it to a GitHub repository, open **Settings → Pages**, choose **GitHub Actions** as the deployment source, and run or wait for the `Deploy BetCore portfolio preview` workflow. The permanent preview URL will be:

`https://<your-github-username>.github.io/<repository-name>/`

The Pages version is an interactive, static portfolio preview. Its fixtures, demo credits, bet slips and sample bet history run in the browser and persist in that browser's local storage. GitHub Pages cannot host the Java microservices, PostgreSQL, Redis or Kafka; use Docker Compose locally for the complete backend. To access the full backend continuously from the public internet, deploy the backend stack to a cloud/VPS host and configure a public API endpoint separately.

## Dedicated BetCore local ports

BetCore uses a separate host-port range so it does not take over common ports such as `5173`, `8081`–`8084`, `3000`, or `9090` used by other local projects. The defaults are listed in `.env.example`; change the `BETCORE_*_PORT` value in your `.env` file only if Windows reports that a chosen port is already in use. Docker container-to-container ports remain unchanged.
