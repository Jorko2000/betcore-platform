# End-to-end local demo

All values below are fictional demo data. Start the backend with `docker compose up --build` first.

## Demo identifiers

- Demo user: `30000000-0000-4000-8000-000000000001`
- Event 1: `10000000-0000-4000-8000-000000000001`
- Event 1 home selection: `20000000-0000-4000-8000-000000000001`
- Event 1 draw selection: `20000000-0000-4000-8000-000000000002`
- Event 1 away selection: `20000000-0000-4000-8000-000000000003`
- Event 2: `10000000-0000-4000-8000-000000000002`
- Event 2 home selection: `20000000-0000-4000-8000-000000000004`
- Event 2 draw selection: `20000000-0000-4000-8000-000000000005`
- Event 2 away selection: `20000000-0000-4000-8000-000000000006`

## 1. Inspect upcoming fixtures

```bash
curl http://localhost:8281/api/v1/events
```

## 2. Initialize the demo wallet

```bash
curl -X POST http://localhost:8282/api/v1/wallet/30000000-0000-4000-8000-000000000001/demo-credit \
  -H "Content-Type: application/json" \
  -d '{"amount":100.00,"referenceId":"portfolio-demo-credit-001"}'
```

The wallet now contains 100 fictional demo credits. This endpoint is a sandbox utility, not a payment flow.

## 3. Place a single-selection bet

```bash
curl -X POST http://localhost:8283/api/v1/bets \
  -H "Content-Type: application/json" \
  -H "X-Demo-User-Id: 30000000-0000-4000-8000-000000000001" \
  -H "Idempotency-Key: portfolio-bet-001" \
  -d '{"stake":10.00,"selectionIds":["20000000-0000-4000-8000-000000000001"]}'
```

Save the returned `id` as `BET_ID`. The service fetches the current odds itself, reserves 10 demo credits and stores the accepted odds snapshot. Repeat the exact same request with the same idempotency key: the original bet should be returned and the wallet must not be charged again.

## 4. Inspect wallet and accepted bets

```bash
curl http://localhost:8282/api/v1/wallet/30000000-0000-4000-8000-000000000001
curl http://localhost:8282/api/v1/wallet/30000000-0000-4000-8000-000000000001/ledger
curl http://localhost:8282/internal/wallets/30000000-0000-4000-8000-000000000001/ledger-balance
curl http://localhost:8283/api/v1/bets \
  -H "X-Demo-User-Id: 30000000-0000-4000-8000-000000000001"
```

The ledger function recomputes the balance from immutable ledger entries and can be compared with the wallet's stored balance.

## 5. Declare a demo event result

To win the example bet, select the home outcome used in the bet:

```bash
curl -X POST http://localhost:8281/api/v1/demo/events/10000000-0000-4000-8000-000000000001/result \
  -H "Content-Type: application/json" \
  -d '{"winningSelectionId":"20000000-0000-4000-8000-000000000001"}'
```

Sportsbook commits the result and its outbox row. The event is published to Kafka, Settlement updates its projection and credits the wallet using an idempotent payout reference. Settlement then emits `bet.settled`, and Betting updates its own status projection.

## 6. Verify settlement

```bash
curl http://localhost:8284/internal/settlements/BET_ID
curl http://localhost:8282/api/v1/wallet/30000000-0000-4000-8000-000000000001
curl http://localhost:8283/api/v1/bets \
  -H "X-Demo-User-Id: 30000000-0000-4000-8000-000000000001"
```

Replace `BET_ID` with the ID returned in step 3. Because settlement is asynchronous, retry the GET after the Kafka consumers process both messages.

## Useful endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `:8081/api/v1/events` | Open fixtures and markets |
| GET | `:8081/api/v1/selections/{id}` | Authoritative selection quote |
| PATCH | `:8081/api/v1/demo/selections/{id}/odds` | Demo-only odds update |
| POST | `:8081/api/v1/demo/events/{id}/result` | Demo-only result declaration |
| POST | `:8082/api/v1/wallet/{userId}/demo-credit` | Sandbox credit initialization |
| GET | `:8082/api/v1/wallet/{userId}/ledger` | Wallet ledger audit trail |
| POST | `:8083/api/v1/bets` | Place an idempotent bet |
| GET | `:8083/api/v1/bets` | User bet history |
| GET | `:8084/internal/settlements/{betId}` | Settlement projection status |

The `X-Demo-User-Id` header is a local demonstration shortcut, **not authentication**. Do not expose this environment publicly.
