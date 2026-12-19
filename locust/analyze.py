"""Turn the locust CSVs, docker stats samples and Jaeger traces of each run into one summary (JSON)."""
import csv, glob, json, os, re, urllib.request
from collections import defaultdict

R = "locust/results"
users = sorted(int(re.search(r"u(\d+)_stats.csv", f).group(1)) for f in glob.glob(f"{R}/u*_stats.csv"))
SERVICES = ["gateway", "apartment-service", "booking-service"]

def mem_mib(s):
    v, unit = re.match(r"([\d.]+)\s*([KMG]i?B)", s).groups()
    return float(v) * {"KiB": 1/1024, "MiB": 1, "GiB": 1024, "kB": 1/1000, "MB": 1, "GB": 1000}[unit]

out = []
for u in users:
    row = {"users": u}
    with open(f"{R}/u{u}_stats.csv") as f:
        rows = list(csv.DictReader(f))
    agg = next(r for r in rows if r["Name"] == "Aggregated")
    row.update(requests=int(agg["Request Count"]), failures=int(agg["Failure Count"]),
               rps=float(agg["Requests/s"]), p50=float(agg["50%"]), p95=float(agg["95%"]),
               p99=float(agg["99%"]), avg=float(agg["Average Response Time"]), max=float(agg["Max Response Time"]))
    row["per_endpoint"] = {r["Name"]: {"p95": float(r["95%"]), "max": float(r["Max Response Time"]),
                                       "avg": float(r["Average Response Time"]), "n": int(r["Request Count"])}
                           for r in rows if r["Name"] != "Aggregated"}
    # CPU / memory per container
    cpu, mem = defaultdict(list), defaultdict(list)
    for line in open(f"{R}/stats_u{u}.csv"):
        ts, name, c, m = line.strip().split(",", 3)
        svc = re.sub(r"^booking-microservices-|-1$", "", name)
        cpu[svc].append(float(c.rstrip("%"))); mem[svc].append(mem_mib(m.split("/")[0]))
    row["cpu"] = {k: sum(v) / len(v) for k, v in cpu.items()}
    row["mem"] = {k: max(v) for k, v in mem.items()}
    # where the time goes: exclusive span time per service, from Jaeger
    start, end = int(open(f"{R}/start_u{u}").read()), int(open(f"{R}/end_u{u}").read())
    url = (f"http://localhost:16686/api/traces?service=gateway&limit=3000"
           f"&start={start*1_000_000}&end={end*1_000_000}")
    traces = json.load(urllib.request.urlopen(url))["data"]
    excl = defaultdict(float)
    for t in traces:
        procs = {k: v["serviceName"] for k, v in t["processes"].items()}
        spans = {s["spanID"]: s for s in t["spans"]}
        child_time = defaultdict(float)
        for s in t["spans"]:
            for ref in s.get("references", []):
                if ref["refType"] == "CHILD_OF" and ref["spanID"] in spans:
                    p = spans[ref["spanID"]]
                    # only count synchronous children that end before their parent
                    if s["startTime"] + s["duration"] <= p["startTime"] + p["duration"]:
                        child_time[ref["spanID"]] += s["duration"]
        for s in t["spans"]:
            excl[procs[s["processID"]]] += max(0, s["duration"] - child_time[s["spanID"]])
    tot = sum(excl.values()) or 1
    row["time_share"] = {k: excl[k] / tot for k in SERVICES}
    row["traces"] = len(traces)
    out.append(row)

json.dump(out, open(f"{R}/summary.json", "w"), indent=1)
print(f"{'users':>5} {'req/s':>7} {'fail%':>6} {'p50':>6} {'p95':>6} {'p99':>6}  cpu% (gw/apt/book/apt-db/book-db/rabbit)   traces")
for r in out:
    c = r["cpu"]
    print(f"{r['users']:>5} {r['rps']:>7.1f} {100*r['failures']/r['requests']:>6.2f} {r['p50']:>6.0f} {r['p95']:>6.0f} {r['p99']:>6.0f}  "
          f"{c.get('gateway',0):5.0f} {c.get('apartment-service',0):5.0f} {c.get('booking-service',0):5.0f} "
          f"{c.get('apartment-db',0):5.0f} {c.get('booking-db',0):5.0f} {c.get('rabbitmq',0):5.0f}   {r['traces']}")
