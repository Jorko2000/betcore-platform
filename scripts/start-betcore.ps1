$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)

Write-Host 'Starting BetCore with the existing built images...' -ForegroundColor Cyan
& docker info *> $null
if ($LASTEXITCODE -ne 0) {
    throw 'Docker Engine is unavailable. Start Docker Desktop and wait for Engine running.'
}
& docker compose up -d --no-build
if ($LASTEXITCODE -ne 0) { throw 'Could not start BetCore. Run docker compose ps and inspect service logs.' }
& docker compose ps
$webPort = 5273
$envFile = Join-Path (Get-Location) '.env'
if (Test-Path $envFile) {
    $line = Get-Content $envFile | Where-Object { $_ -match '^\s*BETCORE_WEB_PORT\s*=' } | Select-Object -First 1
    if ($line -match '^\s*[^=]+\s*=\s*"?([^"#]+)') { $webPort = $Matches[1].Trim() }
}
Write-Host "`nBetCore web app: http://localhost:$webPort" -ForegroundColor Green
Write-Host 'Run .\scripts\check-urls.ps1 to verify all seven browser addresses.' -ForegroundColor Cyan
