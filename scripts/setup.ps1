$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
docker compose version
if ($LASTEXITCODE) { throw 'Start Docker Desktop with Linux containers first.' }
if (!(Test-Path .env)) {
    $lines = Get-Content .env.example | ForEach-Object {
        if ($_ -match 'PASSWORD=$') { $_ + [Guid]::NewGuid().ToString('N') } else { $_ }
    }
    Set-Content -Path .env -Value $lines -Encoding ascii
}
docker compose config --quiet
if ($LASTEXITCODE) { throw 'Invalid Compose configuration' }
docker compose build
if ($LASTEXITCODE) { throw 'Container build failed' }
