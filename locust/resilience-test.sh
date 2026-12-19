#!/usr/bin/env bash
# 100 users for 160 s. apartment-service is stopped from t=25s to t=55s,
# booking-service from t=80s to t=110s. Per-second results -> locust/results/res_*.csv
set -u
OUT=locust/results; mkdir -p "$OUT"; : > "$OUT/res_events.txt"
locust -f locust/locustfile.py --host http://localhost:8080 --headless -u 100 -r 50 -t 160s \
       --csv "$OUT/res" --csv-full-history --only-summary > "$OUT/res_locust.log" 2>&1 &
T0=$(date +%s); ev() { echo "$(( $(date +%s) - T0 )) $*" | tee -a "$OUT/res_events.txt"; }
sleep 25; ev "stop apartment-service";  docker compose stop -t 2 apartment-service >/dev/null 2>&1
sleep 30; ev "start apartment-service"; docker compose start apartment-service >/dev/null 2>&1
sleep 25; ev "stop booking-service";    docker compose stop -t 2 booking-service >/dev/null 2>&1
sleep 30; ev "start booking-service";   docker compose start booking-service >/dev/null 2>&1
wait
grep -E "Aggregated" "$OUT/res_locust.log" | head -1
# consistency: apartment-service's copy of the bookings must match booking-service's data
sleep 10
B=$(docker compose exec -T booking-db psql -U bookings -d bookings -tAc "select count(*) from bookings")
P=$(docker compose exec -T apartment-db psql -U apartments -d apartments -tAc "select count(*) from booked_periods")
D=$(docker compose exec -T apartment-db psql -U apartments -d apartments -tAc "select count(*) from booked_periods") 
echo "bookings in booking-db: $B | booked_periods copy in apartment-db: $P"
docker compose exec -T rabbitmq rabbitmqctl -q list_queues name messages consumers
