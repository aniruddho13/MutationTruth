$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
docker compose down
if ($LASTEXITCODE) { throw 'Unable to stop services' }
