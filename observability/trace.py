# Print a Jaeger trace as a timeline: python3 observability/trace.py <trace-id>
import json, sys, urllib.request
tid = sys.argv[1]
d = json.load(urllib.request.urlopen(f"http://localhost:16686/api/traces/{tid}"))["data"][0]
P = d["processes"]; sp = sorted(d["spans"], key=lambda s: s["startTime"]); t0 = sp[0]["startTime"]
print(f"trace {tid}: {len(sp)} spans, services: {', '.join(sorted({P[s['processID']]['serviceName'] for s in sp}))}")
print(f"{'start':>8} {'duration':>9}  {'service':18} operation")
for s in sp:
    err = any(t["key"] == "error" and t["value"] for t in s.get("tags", [])) or any(
        t["key"] in ("http.response.status_code", "http.status_code") and int(t["value"]) >= 500 for t in s.get("tags", []))
    print(f"{(s['startTime']-t0)/1000:7.1f}ms {s['duration']/1000:8.1f}ms  {P[s['processID']]['serviceName']:18} {s['operationName']}{'   <-- ERROR' if err else ''}")
