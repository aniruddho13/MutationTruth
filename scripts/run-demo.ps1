$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$port = (Get-Content .env | Where-Object { $_ -match '^BACKEND_PORT=' }).Split('=')[1]
$env:MT_API = "http://127.0.0.1:$port/api"
py -3 tests/e2e.py
if ($LASTEXITCODE) { throw 'Experiment verification failed' }
