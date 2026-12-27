#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -B -ntp -f backend verify
./mvnw -B -ntp -f mutation-engine verify
for sample in sample-projects/*; do
  ./mvnw -B -ntp -f "$sample" test org.pitest:pitest-maven:mutationCoverage
done
python3 tests/fixtures.py
python3 -m pytest -q analysis-service mutation-engine
(cd frontend && npm ci && npm run lint && npm test && npm run build)
