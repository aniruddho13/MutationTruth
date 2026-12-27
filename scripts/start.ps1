$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
if (!(Test-Path .env)) { & "$PSScriptRoot/setup.ps1" }
docker compose up -d --build --wait --wait-timeout 300
if ($LASTEXITCODE) { throw 'Check docker compose logs for failed services' }
docker compose ps
