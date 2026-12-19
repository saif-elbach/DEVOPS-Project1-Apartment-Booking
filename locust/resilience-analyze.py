"""Per-phase success / failure rates per endpoint from a resilience run (res_stats_history.csv)."""
import csv, sys
from collections import defaultdict
d = sys.argv[1] if len(sys.argv) > 1 else "locust/results"
rows = list(csv.DictReader(open(f"{d}/res_stats_history.csv")))
t0 = int(rows[0]["Timestamp"])
ev = [l.split(" ", 1) for l in open(f"{d}/res_events.txt").read().splitlines()]
t = [int(e[0]) for e in ev]
phases = [("normal", 8, t[0]), ("apartment-service DOWN", t[0] + 3, t[1]), ("recovered", t[1] + 15, t[2]),
          ("booking-service DOWN", t[2] + 3, t[3]), ("recovered ", t[3] + 25, 160)]
# cumulative counters -> per-endpoint counts inside each phase
by = defaultdict(list)
for r in rows:
    if r["Name"] != "Aggregated" and r["Name"]:
        by[r["Name"]].append((int(r["Timestamp"]) - t0, int(r["Total Request Count"]), int(r["Total Failure Count"])))
def at(series, sec):
    best = (0, 0)
    for s, req, fail in series:
        if s <= sec: best = (req, fail)
    return best
names = sorted(by)
short = {n: n.replace(" (search)", "").replace("GET /api/apartments?from&to", "search").replace("/api/", "") for n in names}
print(f"{'phase':24}" + "".join(f"{short[n]:>22}" for n in names))
for label, a, b in phases:
    cells = []
    for n in names:
        r1, f1 = at(by[n], a); r2, f2 = at(by[n], b)
        req, fail = r2 - r1, f2 - f1
        cells.append(f"{(req-fail)/(b-a):5.1f} ok/s {100*fail/req if req else 0:3.0f}% err")
    print(f"{label:24}" + "".join(f"{c:>22}" for c in cells))
