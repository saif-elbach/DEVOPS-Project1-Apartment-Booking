"""Timeline of successful requests/s (apartment endpoints vs booking endpoints) with outage windows: before vs after the gateway fix."""
import csv
from collections import defaultdict
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

AQUA, ORANGE, TXT, MUTED, GRID = "#00b894", "#f47230", "#1f1f1f", "#5f5f5f", "#e6e6e6"
plt.rcParams.update({"font.family": "DejaVu Sans", "font.size": 10, "axes.spines.top": False, "axes.spines.right": False,
                     "axes.edgecolor": "#bdbdbd", "axes.labelcolor": MUTED, "xtick.color": MUTED, "ytick.color": MUTED})

def series(d):
    rows = list(csv.DictReader(open(f"{d}/res_stats_history.csv")))
    t0 = int(rows[0]["Timestamp"])
    cum = defaultdict(dict)
    for r in rows:
        if r["Name"] in ("", "Aggregated"): continue
        g = "apartments" if "apartments" in r["Name"] else "bookings"
        t = int(r["Timestamp"]) - t0
        cum[(g, r["Name"])][t] = int(r["Total Request Count"]) - int(r["Total Failure Count"])
    out = {}
    for g in ("apartments", "bookings"):
        ts = sorted({t for (gg, _), v in cum.items() if gg == g for t in v})
        tot = []
        for t in ts:
            tot.append(sum(max((c for tt, c in v.items() if tt <= t), default=0) for (gg, _), v in cum.items() if gg == g))
        # 5-second moving rate
        rate = [(tot[i] - tot[max(0, i - 5)]) / (ts[i] - ts[max(0, i - 5)] or 1) for i in range(len(ts))]
        out[g] = (ts, rate)
    ev = [int(l.split()[0]) for l in open(f"{d}/res_events.txt")]
    return out, ev

fig, axes = plt.subplots(2, 1, figsize=(8.4, 5.6), sharex=True)
for ax, (d, title) in zip(axes, [("locust/results/res_before", "Before: gateway waits up to 60 s for a stopped service"),
                                 ("locust/results", "After: gateway fails fast (2 s connect timeout)")]):
    s, ev = series(d)
    ax.axvspan(ev[0], ev[1], color="#eeeeee"); ax.axvspan(ev[2], ev[3], color="#eeeeee")
    ax.text((ev[0] + ev[1]) / 2, 1.0, "apartment-service\nstopped", ha="center", va="top", fontsize=8, color=MUTED, transform=ax.get_xaxis_transform())
    ax.text((ev[2] + ev[3]) / 2, 1.0, "booking-service\nstopped", ha="center", va="top", fontsize=8, color=MUTED, transform=ax.get_xaxis_transform())
    ax.plot(*s["apartments"], color=AQUA, lw=2, label="apartment endpoints (browse, search, add)")
    ax.plot(*s["bookings"], color=ORANGE, lw=2, label="booking endpoints (book, reschedule, cancel)")
    ax.set_title(title, loc="left", fontsize=11, fontweight="bold", color=TXT)
    ax.set_ylabel("successful req/s"); ax.grid(axis="y", color=GRID); ax.set_ylim(0, 75)
axes[1].set_xlabel("seconds since start (100 users)")
axes[0].legend(frameon=False, fontsize=8, loc="upper right", bbox_to_anchor=(1, 0.8))
fig.tight_layout(); fig.savefig("locust/results/chart-resilience.png", dpi=160)
print("ok")
