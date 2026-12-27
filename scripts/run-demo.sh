#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export MT_API="http://127.0.0.1:$(sed -n 's/^BACKEND_PORT=//p' .env | tr -d '\r')/api"
python3 tests/e2e.py
