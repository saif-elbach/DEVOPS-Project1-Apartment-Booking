"""
Checkpoint 8 - performance test of the apartment booking system (through the gateway).

Run headless, e.g. 50 users for 60 s:
    locust -f locust/locustfile.py --host http://localhost:8080 --headless -u 50 -r 10 -t 60s --csv results/u50

Two user types mirror the two roles of the domain:
  * Guest (most traffic): browse, search availability, book, reschedule, cancel
  * Host  (rare): add an apartment
"""
import random
from datetime import date, timedelta

from locust import HttpUser, between, task

BASE = date(2028, 1, 1)


def random_stay():
    start = BASE + timedelta(days=random.randint(0, 3000))
    return start, start + timedelta(days=random.randint(1, 7))


class Guest(HttpUser):
    weight = 9
    wait_time = between(0.5, 2)

    def on_start(self):
        self.my_bookings = []

    @task(4)
    def browse_apartments(self):
        self.client.get("/api/apartments", name="GET /api/apartments")

    @task(3)
    def search_availability(self):
        s, e = random_stay()
        self.client.get(f"/api/apartments?from={s}&to={e}", name="GET /api/apartments?from&to (search)")

    @task(2)
    def book(self):
        apartments = self.client.get("/api/apartments", name="GET /api/apartments").json() or []
        if not apartments:
            return
        s, e = random_stay()
        body = {"apartmentId": random.choice(apartments)["id"], "guestName": "locust",
                "startDate": str(s), "endDate": str(e)}
        # 409 = dates already taken: a correct business answer, not a failure
        with self.client.post("/api/bookings", json=body, name="POST /api/bookings", catch_response=True) as r:
            if r.status_code == 201:
                self.my_bookings.append(r.json()["id"])
                r.success()
            elif r.status_code == 409:
                r.success()

    @task(1)
    def reschedule(self):
        if not self.my_bookings:
            return
        s, e = random_stay()
        with self.client.put(f"/api/bookings/{random.choice(self.my_bookings)}", json={"startDate": str(s), "endDate": str(e)},
                             name="PUT /api/bookings/{id}", catch_response=True) as r:
            if r.status_code in (200, 409):
                r.success()

    @task(1)
    def cancel(self):
        if not self.my_bookings:
            return
        bid = self.my_bookings.pop()
        self.client.delete(f"/api/bookings/{bid}", name="DELETE /api/bookings/{id}")


class Host(HttpUser):
    weight = 1
    wait_time = between(2, 5)

    @task
    def add_apartment(self):
        n = random.randint(1, 10**6)
        self.client.post("/api/apartments", json={"name": f"Load-test flat {n}", "address": f"Via Test {n}"},
                         name="POST /api/apartments")
