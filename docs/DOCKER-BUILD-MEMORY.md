# Docker build memory troubleshooting

The Java services are separate images, but each Dockerfile starts a Gradle build of the multi-project repository. Building all service images concurrently can use too much memory on Docker Desktop / WSL2.

## Recommended low-memory build

From the repository root, build each image sequentially:

```powershell
docker compose build sportsbook-service
docker compose build wallet-service
docker compose build betting-service
docker compose build settlement-service
docker compose build web-client
```

Then start the stack without rebuilding:

```powershell
docker compose up -d --no-build
```

## Gradle limits

The root `gradle.properties` limits the Gradle heap to 768 MB, disables parallel task execution, and limits Gradle to one worker. The service Dockerfiles also pass `--max-workers=1 --no-parallel`.

## Docker Desktop / WSL2 memory

If the host has at least 16 GB of RAM, allocate about 6–8 GB to Docker/WSL2. Do not assign more memory than the host can spare. For WSL2, a user-level `%UserProfile%\.wslconfig` can contain:

```ini
[wsl2]
memory=8GB
processors=4
swap=4GB
```

After changing `.wslconfig`, run `wsl --shutdown` in PowerShell, then restart Docker Desktop. Adjust `memory` downward on machines with less RAM.

## If the build still fails

Run one service build with plain progress to capture the real compiler/build error:

```powershell
docker compose build --progress=plain sportsbook-service
```

`CANCELED` on the other services commonly means Compose canceled their builds after one service failed; it is not necessarily a separate failure in those services.
