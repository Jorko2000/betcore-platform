param(
    [switch]$SkipBuild,
    [int]$StartupTimeoutSeconds = 240
)

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)

function Get-BetCorePort {
    param([string]$Name, [string]$DefaultValue)
    $envFile = Join-Path (Get-Location) '.env'
    if (Test-Path $envFile) {
        $line = Get-Content $envFile | Where-Object { $_ -match "^\s*$([regex]::Escape($Name))\s*=" } | Select-Object -First 1
        if ($line -match '^\s*[^=]+\s*=\s*"?([^"#]+)') { return $Matches[1].Trim() }
    }
    return $DefaultValue
}

function Invoke-DockerCommand {
    param([string[]]$Arguments, [string]$FailureMessage)
    & docker @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw $FailureMessage
    }
}

Write-Host ''
Write-Host 'BETCORE - recovery, sequential build and startup' -ForegroundColor Cyan
Write-Host 'This script preserves PostgreSQL, Redis and Grafana volumes.' -ForegroundColor DarkGray
Write-Host ''

# Prefer Docker Desktop's Linux engine context when it is available.
$contextNames = @(& docker context ls --format '{{.Name}}' 2>$null)
if ($LASTEXITCODE -eq 0 -and $contextNames -contains 'desktop-linux') {
    $activeContext = (& docker context show 2>$null | Out-String).Trim()
    if ($activeContext -ne 'desktop-linux') {
        Write-Host 'Selecting Docker Desktop Linux context...' -ForegroundColor Yellow
        Invoke-DockerCommand -Arguments @('context', 'use', 'desktop-linux') -FailureMessage 'Could not select desktop-linux context.'
    }
}

# Start Docker Desktop if its normal installation path is present.
$dockerInfo = & docker info 2>&1
if ($LASTEXITCODE -ne 0) {
    $desktopExe = Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'
    if (Test-Path $desktopExe) {
        Write-Host 'Docker Engine is unavailable. Launching Docker Desktop...' -ForegroundColor Yellow
        Start-Process -FilePath $desktopExe | Out-Null
    }

    $engineReady = $false
    for ($i = 0; $i -lt 36; $i++) {
        Start-Sleep -Seconds 5
        & docker info *> $null
        if ($LASTEXITCODE -eq 0) { $engineReady = $true; break }
        Write-Host 'Waiting for Docker Desktop Linux Engine...' -ForegroundColor DarkGray
    }
    if (-not $engineReady) {
        throw 'Docker Engine is still unavailable. Open Docker Desktop, wait until it says Engine running, then run this script again.'
    }
}

Invoke-DockerCommand -Arguments @('compose', 'config', '--quiet') -FailureMessage 'docker-compose.yml is invalid. Review the error above.'

# Stop only this Compose project before checking the host ports. The named volumes are preserved.
Write-Host "`nStopping existing BetCore containers (database and Grafana volumes are preserved)..." -ForegroundColor Cyan
Invoke-DockerCommand -Arguments @('compose', 'down', '--remove-orphans') -FailureMessage 'Could not stop the existing BetCore containers.'
& (Join-Path $PSScriptRoot 'check-port-conflicts.ps1')

if (-not $SkipBuild) {
    $env:COMPOSE_PARALLEL_LIMIT = '1'
    $buildOrder = @('sportsbook-service', 'wallet-service', 'betting-service', 'settlement-service', 'web-client')
    foreach ($service in $buildOrder) {
        Write-Host "`nBuilding $service (one image at a time)..." -ForegroundColor Cyan
        Invoke-DockerCommand -Arguments @('compose', 'build', '--progress', 'plain', $service) -FailureMessage "Build failed for $service. Review the Gradle or npm error above."
    }
}

Write-Host "`nStarting BetCore containers..." -ForegroundColor Cyan
Invoke-DockerCommand -Arguments @('compose', 'up', '-d', '--no-build', '--remove-orphans') -FailureMessage 'Compose could not start the containers.'

Write-Host "`nContainer status:" -ForegroundColor Cyan
Invoke-DockerCommand -Arguments @('compose', 'ps') -FailureMessage 'Could not read Compose container status.'

$webPort = Get-BetCorePort 'BETCORE_WEB_PORT' '5273'
$sportsbookPort = Get-BetCorePort 'BETCORE_SPORTSBOOK_PORT' '8281'
$walletPort = Get-BetCorePort 'BETCORE_WALLET_PORT' '8282'
$bettingPort = Get-BetCorePort 'BETCORE_BETTING_PORT' '8283'
$settlementPort = Get-BetCorePort 'BETCORE_SETTLEMENT_PORT' '8284'
$grafanaPort = Get-BetCorePort 'BETCORE_GRAFANA_PORT' '3300'
$prometheusPort = Get-BetCorePort 'BETCORE_PROMETHEUS_PORT' '9290'

$targets = @(
    @{ Name = 'BetCore Web Client'; Url = "http://localhost:$webPort/" },
    @{ Name = 'Sportsbook Swagger'; Url = "http://localhost:$sportsbookPort/swagger-ui.html" },
    @{ Name = 'Wallet Swagger'; Url = "http://localhost:$walletPort/swagger-ui.html" },
    @{ Name = 'Betting Swagger'; Url = "http://localhost:$bettingPort/swagger-ui.html" },
    @{ Name = 'Settlement Swagger'; Url = "http://localhost:$settlementPort/swagger-ui.html" },
    @{ Name = 'Grafana Login'; Url = "http://localhost:$grafanaPort/login" },
    @{ Name = 'Prometheus Graph'; Url = "http://localhost:$prometheusPort/graph" }
)

Write-Host "`nWaiting for the seven browser pages (timeout: $StartupTimeoutSeconds seconds)..." -ForegroundColor Cyan
$deadline = (Get-Date).AddSeconds($StartupTimeoutSeconds)
$pending = [System.Collections.Generic.List[object]]::new()
foreach ($target in $targets) { $pending.Add($target) }
$passed = @{}

while ($pending.Count -gt 0 -and (Get-Date) -lt $deadline) {
    for ($i = $pending.Count - 1; $i -ge 0; $i--) {
        $target = $pending[$i]
        try {
            $response = Invoke-WebRequest -Uri $target.Url -Method Get -TimeoutSec 6 -MaximumRedirection 8 -UseBasicParsing
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 400) {
                $passed[$target.Name] = $response.StatusCode
                Write-Host ("[ OK ] {0} ({1})" -f $target.Name, $response.StatusCode) -ForegroundColor Green
                $pending.RemoveAt($i)
            }
        }
        catch {
            # Keep polling during normal Spring Boot/Grafana startup.
        }
    }
    if ($pending.Count -gt 0) { Start-Sleep -Seconds 5 }
}

Write-Host ''
if ($pending.Count -eq 0) {
    Write-Host 'All seven browser endpoints responded. Open them with Ctrl+F5 to bypass stale browser cache.' -ForegroundColor Green
    exit 0
}

Write-Host 'The following endpoints are still unavailable:' -ForegroundColor Yellow
foreach ($target in $pending) {
    Write-Host ("[FAIL] {0}: {1}" -f $target.Name, $target.Url) -ForegroundColor Red
}
Write-Host "`nRecent service logs (last 60 lines each):" -ForegroundColor Cyan
foreach ($service in @('sportsbook-service', 'wallet-service', 'betting-service', 'settlement-service', 'web-client', 'grafana', 'prometheus')) {
    Write-Host "`n--- $service ---" -ForegroundColor DarkCyan
    & docker compose logs --tail=60 $service
}
exit 1
