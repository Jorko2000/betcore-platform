$ErrorActionPreference = 'Stop'

function Get-BetCorePort {
    param([string]$Name, [string]$DefaultValue)
    $envFile = Join-Path (Split-Path -Parent $PSScriptRoot) '.env'
    if (Test-Path $envFile) {
        $line = Get-Content $envFile | Where-Object { $_ -match "^\s*$([regex]::Escape($Name))\s*=" } | Select-Object -First 1
        if ($line -match '^\s*[^=]+\s*=\s*"?([^"#]+)') { return $Matches[1].Trim() }
    }
    return $DefaultValue
}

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

Write-Host "Checking all seven BetCore browser addresses..." -ForegroundColor Cyan
$failed = 0
foreach ($target in $targets) {
    try {
        $response = Invoke-WebRequest -Uri $target.Url -Method Get -TimeoutSec 10 -MaximumRedirection 8 -UseBasicParsing
        if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 400) {
            Write-Host ("[ OK ] {0} ({1})" -f $target.Name, $response.StatusCode) -ForegroundColor Green
        } else {
            $failed++
            Write-Host ("[FAIL] {0} ({1})" -f $target.Name, $response.StatusCode) -ForegroundColor Red
        }
    } catch {
        $failed++
        Write-Host ("[FAIL] {0}: {1}" -f $target.Name, $_.Exception.Message) -ForegroundColor Red
    }
    Write-Host ("       {0}" -f $target.Url) -ForegroundColor DarkGray
}

if ($failed -gt 0) {
    Write-Host "`n$failed endpoint(s) failed. Run docker compose ps and inspect the matching service logs." -ForegroundColor Yellow
    exit 1
}
Write-Host "`nAll seven browser endpoints responded." -ForegroundColor Green
