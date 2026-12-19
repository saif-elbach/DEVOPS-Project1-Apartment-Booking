#!/usr/bin/env bash
# Runs the locust scenario at increasing user counts and samples CPU/memory per container.
# usage: locust/run-load-test.sh [duration-seconds] [user counts...]
set -euo pipefail
DUR=${1:-45}; shift || true
USERS=${@:-10 20 50 100}
OUT=locust/results; mkdir -p "$OUT"
# seed 20 apartments if the system is (almost) empty
EXISTING=$(curl -s localhost:8080/api/apartments | grep -o '"id"' | wc -l)
[ "$EXISTING" -ge 20 ] || for i in $(seq 1 20); do
  curl -s -o /dev/null -X POST localhost:8080/api/apartments -H 'Content-Type: application/json' \
       -d "{\"name\":\"Seed flat $i\",\"address\":\"Via Seed $i\"}"
done
for U in $USERS; do
  echo "=== $U users for ${DUR}s"
  ( while true; do docker stats --no-stream --format '{{.Name}},{{.CPUPerc}},{{.MemUsage}}' \
      | sed "s/^/$(date +%s),/" >> "$OUT/stats_u$U.csv"; done ) & SAMPLER=$!
  date +%s > "$OUT/start_u$U"
  locust -f locust/locustfile.py --host http://localhost:8080 --headless -u "$U" -r "$U" -t "${DUR}s" \
         --csv "$OUT/u$U" --only-summary 2>&1 | grep -E '^ *(Aggregated|Type)' | head -3 || true
  date +%s > "$OUT/end_u$U"
  kill $SAMPLER 2>/dev/null || true
  sleep 5
done
