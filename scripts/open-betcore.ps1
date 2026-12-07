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

$urls = @(
    "http://localhost:$(Get-BetCorePort 'BETCORE_WEB_PORT' '5273')/",
    "http://localhost:$(Get-BetCorePort 'BETCORE_SPORTSBOOK_PORT' '8281')/swagger-ui.html",
    "http://localhost:$(Get-BetCorePort 'BETCORE_WALLET_PORT' '8282')/swagger-ui.html",
    "http://localhost:$(Get-BetCorePort 'BETCORE_BETTING_PORT' '8283')/swagger-ui.html",
    "http://localhost:$(Get-BetCorePort 'BETCORE_SETTLEMENT_PORT' '8284')/swagger-ui.html",
    "http://localhost:$(Get-BetCorePort 'BETCORE_GRAFANA_PORT' '3300')/login",
    "http://localhost:$(Get-BetCorePort 'BETCORE_PROMETHEUS_PORT' '9290')/graph"
)

foreach ($url in $urls) {
    Write-Host "Opening $url" -ForegroundColor Cyan
    Start-Process $url
}
