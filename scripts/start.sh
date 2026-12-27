#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 scripts/init.py
docker compose up -d --build --wait --wait-timeout 300
docker compose ps
