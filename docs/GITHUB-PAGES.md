# Publish the BetCore portfolio preview on GitHub Pages

The included workflow `.github/workflows/deploy-pages.yml` builds the React/TypeScript client in **offline portfolio demo mode** and deploys it to GitHub Pages whenever you push to `main` or `master`. It also supports manual execution through **Actions → Deploy BetCore portfolio preview → Run workflow**.

## One-time setup

1. Create a GitHub repository named **`betcore-platform`** under your account.
2. Extract the ZIP and open the inner `betcore-platform` folder. Push the **contents of this folder** to the repository root (do not upload the outer ZIP wrapper folder as an extra nesting level).
3. Ensure the default branch is `main` or `master`.
4. Open repository **Settings → Pages**.
5. Under **Build and deployment → Source**, select **GitHub Actions** and save.
6. Open **Actions** and wait for `Deploy BetCore portfolio preview` to complete successfully.
7. Open the public preview at **https://jorko2000.github.io/betcore-platform/**. GitHub also displays the published address under **Settings → Pages** and in the `github-pages` deployment environment.
8. The README contains a direct link to this address. Visitors can click it from the repository after deployment succeeds.

If you use a different GitHub owner or repository name, the Pages address will be `https://OWNER.github.io/REPOSITORY/`; update the README link accordingly.

## What the public preview does

The Pages build sets `VITE_DEMO_MODE=true`. It does not call `localhost` APIs or require Docker, Java, Kafka, PostgreSQL or Redis. It includes seeded fictional football fixtures, selectable odds, a browser-local demo wallet, bet-slip calculations, sample bet history and a local result/settlement simulation. Demo state is saved in each visitor's browser local storage. A different browser/device has separate demo state.

The preview is not a real-money gambling product and uses no payment provider or live sports feed.

## What GitHub Pages does not do

GitHub Pages hosts static files; it cannot run the Java microservices or the Docker Compose infrastructure. The complete backend runs locally with Docker Compose using the dedicated BetCore ports in `docs/ACCESS-URLS.md`. A fully live public backend requires a separate cloud host or VPS for the Java services, database and Kafka-compatible broker, plus production secrets, HTTPS, monitoring and security configuration.
