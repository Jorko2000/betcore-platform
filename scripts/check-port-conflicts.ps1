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

$ports = [ordered]@{
    'BetCore web client' = Get-BetCorePort 'BETCORE_WEB_PORT' '5273'
    'Sportsbook service' = Get-BetCorePort 'BETCORE_SPORTSBOOK_PORT' '8281'
    'Wallet service' = Get-BetCorePort 'BETCORE_WALLET_PORT' '8282'
    'Betting service' = Get-BetCorePort 'BETCORE_BETTING_PORT' '8283'
    'Settlement service' = Get-BetCorePort 'BETCORE_SETTLEMENT_PORT' '8284'
    'Grafana' = Get-BetCorePort 'BETCORE_GRAFANA_PORT' '3300'
    'Prometheus' = Get-BetCorePort 'BETCORE_PROMETHEUS_PORT' '9290'
    'PostgreSQL' = Get-BetCorePort 'BETCORE_POSTGRES_PORT' '55432'
    'Redis' = Get-BetCorePort 'BETCORE_REDIS_PORT' '56379'
    'Redpanda Kafka' = Get-BetCorePort 'BETCORE_REDPANDA_PORT' '29093'
    'Redpanda admin API' = Get-BetCorePort 'BETCORE_REDPANDA_ADMIN_PORT' '19644'
}

$conflicts = @()
foreach ($entry in $ports.GetEnumerator()) {
    $port = 0
    if (-not [int]::TryParse([string]$entry.Value, [ref]$port) -or $port -lt 1 -or $port -gt 65535) {
        throw "Invalid port '$($entry.Value)' for $($entry.Key). Check the matching BETCORE_* value in .env."
    }

    $listeners = @()
    if (Get-Command Get-NetTCPConnection -ErrorAction SilentlyContinue) {
        $listeners = @(Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
    } else {
        $linePattern = "^\s*TCP\s+\S+:$port\s+\S+\s+LISTENING\s+(\d+)\s*$"
        $netstatMatches = @(netstat -ano -p TCP 2>$null | Select-String -Pattern $linePattern)
        foreach ($netstatMatch in $netstatMatches) {
            if ($netstatMatch.Line -match $linePattern) {
                $listeners += [pscustomobject]@{ OwningProcess = [int]$Matches[1] }
            }
        }
    }

    foreach ($listener in $listeners) {
        $processName = 'unknown process'
        try { $processName = (Get-Process -Id $listener.OwningProcess -ErrorAction Stop).ProcessName } catch { }
        $conflicts += [pscustomobject]@{
            Service = $entry.Key
            Port = $port
            Process = $processName
            PID = $listener.OwningProcess
        }
    }
}

if ($conflicts.Count -gt 0) {
    Write-Host 'BetCore cannot start because these host ports are already in use:' -ForegroundColor Red
    $conflicts | Format-Table -AutoSize
    Write-Host 'Edit the matching BETCORE_* values in the project .env file, save it, and run the check again.' -ForegroundColor Yellow
    Write-Host 'Example: change BETCORE_WEB_PORT=5273 to BETCORE_WEB_PORT=5275 if 5275 is free.' -ForegroundColor Yellow
    throw 'One or more BetCore ports are occupied. Change the corresponding BETCORE_*_PORT values in .env, then run this check again.'
}

Write-Host 'All 11 BetCore host ports are available.' -ForegroundColor Green
