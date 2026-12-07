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


$UserId = '30000000-0000-4000-8000-000000000001'
$runId = [guid]::NewGuid().ToString()
$SportsbookPort = Get-BetCorePort 'BETCORE_SPORTSBOOK_PORT' '8281'
$WalletPort = Get-BetCorePort 'BETCORE_WALLET_PORT' '8282'
$BettingPort = Get-BetCorePort 'BETCORE_BETTING_PORT' '8283'
$SettlementPort = Get-BetCorePort 'BETCORE_SETTLEMENT_PORT' '8284'

Write-Host '1/4 Loading open sportsbook fixtures...'
$events = Invoke-RestMethod -Method Get -Uri "http://localhost:$SportsbookPort/api/v1/events"
$event = $events | Where-Object { $_.status -eq 'OPEN' } | Select-Object -First 1
if (-not $event) { throw 'No open demo events remain. Reset the local demo databases or add another fixture.' }
$selection = $event.selections | Where-Object { $_.active } | Select-Object -First 1
if (-not $selection) { throw 'The selected fixture has no active demo outcomes.' }
$events | Select-Object homeTeam, awayTeam, competition, startsAt | Format-Table

Write-Host '2/4 Adding 100 fictional demo credits...'
$credit = @{
    amount = 100.00
    referenceId = "powershell-demo-credit-$runId"
} | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:$WalletPort/api/v1/wallet/$UserId/demo-credit" `
    -ContentType 'application/json' -Body $credit | Format-List

Write-Host '3/4 Placing a 10-credit demo bet...'
$betBody = @{ stake = 10.00; selectionIds = @($selection.id) } | ConvertTo-Json
$bet = Invoke-RestMethod -Method Post -Uri "http://localhost:$BettingPort/api/v1/bets" `
    -Headers @{ 'X-Demo-User-Id' = $UserId; 'Idempotency-Key' = "powershell-demo-bet-$runId" } `
    -ContentType 'application/json' -Body $betBody
$bet | Format-List

Write-Host '4/4 Declaring the selected outcome as the demo winner...'
$resultBody = @{ winningSelectionId = $selection.id } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:$SportsbookPort/api/v1/demo/events/$($event.id)/result" `
    -ContentType 'application/json' -Body $resultBody

Write-Host "Bet ID: $($bet.id)"
Write-Host 'Settlement is asynchronous. Check: '
Write-Host "http://localhost:$SettlementPort/internal/settlements/$($bet.id)"
Write-Host "Wallet: http://localhost:$WalletPort/api/v1/wallet/$UserId"
