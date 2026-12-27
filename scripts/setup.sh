#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose version
python3 scripts/init.py
docker compose config --quiet
docker compose build
