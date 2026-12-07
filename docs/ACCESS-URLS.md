# BetCore access addresses

## Seven browser addresses (Docker Compose)

| # | Component | Address | Purpose |
|---:|---|---|---|
| 1 | BetCore web client | http://localhost:5273/ | Full local sportsbook UI backed by the Java services |
| 2 | Sportsbook Service | http://localhost:8281/swagger-ui.html | Fixtures, markets and odds API |
| 3 | Wallet Service | http://localhost:8282/swagger-ui.html | Demo wallet and ledger API |
| 4 | Betting Service | http://localhost:8283/swagger-ui.html | Bet placement and bet history API |
| 5 | Settlement Service | http://localhost:8284/swagger-ui.html | Settlement API |
| 6 | Grafana | http://localhost:3300/login | Dashboards; initial login `admin` / `admin` unless changed |
| 7 | Prometheus | http://localhost:9290/graph | Metrics query UI |

The microservices still listen on ports 8081–8084 inside the Docker network. Only the Windows host ports have changed. The Nginx frontend proxies to the internal Compose service names, so the browser uses the web-client port only.

## Health endpoints

- http://localhost:8281/actuator/health
- http://localhost:8282/actuator/health
- http://localhost:8283/actuator/health
- http://localhost:8284/actuator/health

## Infrastructure host ports

- PostgreSQL: `localhost:55432` (container 5432)
- Redis: `localhost:56379` (container 6379)
- Redpanda Kafka external listener: `localhost:29093`
- Redpanda admin API: `localhost:19644`
- Local Vite development server (when run outside Compose): http://localhost:5274/

## GitHub Pages preview

After pushing to GitHub and enabling **Settings → Pages → GitHub Actions**, the workflow publishes an interactive static preview at `https://<owner>.github.io/<repository>/`. This is intended to be opened directly from the repository README. It uses sample data and browser-local demo credits; it does not connect to the Docker backend.

## Start and verify

```powershell
# From the project root, check for conflicts before building
.\scripts\check-port-conflicts.ps1

# Build one image at a time, start the stack, and test all seven browser pages
.\scripts\fix-and-start.ps1

# Open all seven local browser pages after startup
.\scripts\open-betcore.ps1
```

If a host port is already in use, edit the corresponding `BETCORE_*_PORT` value in the project `.env` file. The startup script checks all configured ports before it starts a rebuild. The check is designed for a stopped BetCore stack; the recovery script stops only this Compose project (without `-v`) before it checks ports, preserving the named database and Grafana volumes.

The Compose services use `restart: unless-stopped`. Enable **Docker Desktop → Settings → General → Start Docker Desktop when you sign in** so the local platform can restart after Windows sign-in. The PC must be on and Docker Desktop must be running for localhost addresses to work.
