#!/usr/bin/env bash
# Fires N identical bookings for a brand-new apartment at the same time.
# Correct result: exactly one 201, all others 409, no 500.
N=${1:-20}
ID=$(curl -s -X POST localhost:8080/api/apartments -H 'Content-Type: application/json' \
      -d '{"name":"Race test flat","address":"Via Concorrenza 1"}' | sed 's/.*"id":\([0-9]*\).*/\1/')
echo "new apartment id=$ID, sending $N identical bookings in parallel"
for i in $(seq 1 $N); do
  curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8080/api/bookings -H 'Content-Type: application/json' \
       -d "{\"apartmentId\":$ID,\"guestName\":\"racer$i\",\"startDate\":\"2029-01-01\",\"endDate\":\"2029-01-05\"}" &
done | sort | uniq -c
wait
echo "bookings stored for apartment $ID: $(curl -s "localhost:8080/api/bookings?apartmentId=$ID" | grep -o '"id"' | wc -l)"
