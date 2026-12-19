"""Charts for the Checkpoint 8 report, from locust/results/summary.json."""
import json
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

d = json.load(open("locust/results/summary.json"))
U = [r["users"] for r in d]
BLUE, ORANGE, AQUA, YELLOW = "#257de0", "#f47230", "#00b894", "#f2a600"
TXT, MUTED, GRID = "#1f1f1f", "#5f5f5f", "#e6e6e6"
plt.rcParams.update({"font.family": "DejaVu Sans", "font.size": 10, "axes.edgecolor": "#bdbdbd",
                     "axes.labelcolor": MUTED, "xtick.color": MUTED, "ytick.color": MUTED,
                     "axes.spines.top": False, "axes.spines.right": False})

def style(ax, title, ylabel):
    ax.set_title(title, loc="left", color=TXT, fontsize=11, fontweight="bold")
    ax.set_xscale("log"); ax.set_xticks(U); ax.set_xticklabels(U); ax.minorticks_off()
    ax.set_xlabel("Concurrent users"); ax.set_ylabel(ylabel)
    ax.grid(axis="y", color=GRID, lw=0.8); ax.set_axisbelow(True)

def line(ax, y, color, label, end_label=True):
    ax.plot(U, y, color=color, lw=2, marker="o", ms=5, mec="white", mew=1.2, label=label)
    if end_label:
        ax.annotate(label, (U[-1], y[-1]), xytext=(6, 0), textcoords="offset points", va="center", color=TXT, fontsize=9)

# 1. response time (p95) per kind of request
fig, ax = plt.subplots(figsize=(7.6, 3.9))
groups = {"Apartments (browse)": ["GET /api/apartments", "POST /api/apartments"],
          "Search": ["GET /api/apartments?from&to (search)"],
          "Booking": ["POST /api/bookings", "PUT /api/bookings/{id}", "DELETE /api/bookings/{id}"]}
for (name, eps), c in zip(groups.items(), [BLUE, AQUA, ORANGE]):
    y = []
    for r in d:
        pe = r["per_endpoint"]; n = sum(pe[e]["n"] for e in eps if e in pe)
        y.append(sum(pe[e]["p95"] * pe[e]["n"] for e in eps if e in pe) / n)
    line(ax, y, c, name, end_label=False)
style(ax, "95th-percentile response time vs. load", "p95 response time (ms, log scale)")
ax.set_yscale("log"); ax.set_yticks([10, 30, 100, 300, 1000, 3000]); ax.set_yticklabels(["10", "30", "100", "300", "1000", "3000"]); ax.minorticks_off()
ax.legend(frameon=False, loc="upper left")
fig.tight_layout(); fig.savefig("locust/results/chart-response-time.png", dpi=160)

# 2. throughput and failures (two panels, one axis each)
fig, (a1, a2) = plt.subplots(1, 2, figsize=(8.6, 3.5))
line(a1, [r["rps"] for r in d], BLUE, "", end_label=False)
a1.plot(U, U, color=MUTED, lw=1, ls="--"); a1.annotate("1 req/s per user", (U[3], U[3]), xytext=(6, -12), textcoords="offset points", color=MUTED, fontsize=8)
style(a1, "Successful throughput", "requests / second")
line(a2, [100 * r["failures"] / r["requests"] for r in d], ORANGE, "", end_label=False)
style(a2, "Error rate", "failed requests (%)"); a2.set_ylim(-0.05, 1)
fig.tight_layout(); fig.savefig("locust/results/chart-throughput-errors.png", dpi=160)

# 3. where the time goes (share of exclusive span time per service)
fig, ax = plt.subplots(figsize=(7.6, 3.9))
svcs = [("gateway", "gateway (proxy + queueing + transfer)", BLUE), ("apartment-service", "apartment-service", AQUA), ("booking-service", "booking-service", ORANGE)]
x = range(len(U)); bottom = [0] * len(U)
for key, label, c in svcs:
    vals = [100 * r["time_share"][key] for r in d]
    bars = ax.bar(x, vals, bottom=bottom, color=c, width=0.62, edgecolor="white", linewidth=2, label=label)
    for i, (v, b) in enumerate(zip(vals, bottom)):
        if v >= 8: ax.text(i, b + v / 2, f"{v:.0f}%", ha="center", va="center", color="white", fontsize=8, fontweight="bold")
    bottom = [b + v for b, v in zip(bottom, vals)]
ax.set_xticks(list(x)); ax.set_xticklabels(U); ax.set_xlabel("Concurrent users"); ax.set_ylabel("share of traced time (%)")
ax.set_title("Where request time is spent (from Jaeger traces)", loc="left", color=TXT, fontsize=11, fontweight="bold")
ax.set_ylim(0, 100); ax.legend(frameon=False, ncol=3, loc="upper center", bbox_to_anchor=(0.5, -0.18))
fig.tight_layout(); fig.savefig("locust/results/chart-time-share.png", dpi=160)

# 4. CPU and memory per container (two panels)
fig, (a1, a2) = plt.subplots(1, 2, figsize=(8.6, 3.6))
for key, label, c in [("apartment-service", "apartment-svc", AQUA), ("booking-service", "booking-svc", ORANGE),
                      ("apartment-db", "apartment-db", YELLOW), ("gateway", "gateway", BLUE)]:
    a1.plot(U, [r["cpu"].get(key, 0) for r in d], color=c, lw=2, marker="o", ms=4, mec="white", label=label)
    a2.plot(U, [r["mem"].get(key, 0) for r in d], color=c, lw=2, marker="o", ms=4, mec="white", label=label)
style(a1, "Mean CPU per container", "CPU (% of one core)")
style(a2, "Peak memory per container", "memory (MiB)")
a1.legend(frameon=False, fontsize=8, loc="upper left")
fig.tight_layout(); fig.savefig("locust/results/chart-cpu-mem.png", dpi=160)
print("charts written")
