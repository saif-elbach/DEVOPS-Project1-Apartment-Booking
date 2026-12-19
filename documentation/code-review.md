# Code review of the microservice system (Checkpoint 6)

Review questions 1, 2, 3 and 5 from the *Code Review* slides (08-Code Review.pdf).
For each point: concrete evidence from the code, then its consequences.

## 1. Service boundaries
*What does each service do? Is any responsibility duplicated or split awkwardly?*

| Service | Responsibility | Evidence |
|---|---|---|
| gateway | single entry point, routing by path | `gateway/nginx.conf` (`location /api/apartments`, `location /api/bookings`) |
| frontend | static web forms, no business logic | `frontend/index.html` only calls relative `/api/...` URLs |
| apartment-service | apartments CRUD + availability search | `ApartmentController`, `ApartmentRepository.findAvailable` (line 13) |
| booking-service | bookings + the no-overlap rule | `BookingService.create/reschedule/cancel`, `BookingRepository.overlaps` (line 16) |

* The overlap invariant lives in exactly one place (`booking-service`), so it cannot be enforced inconsistently.
* **Awkward split (accepted):** availability is an apartment question that needs booking data. It is answered by
  apartment-service from a *copy* of booked periods (`booked_periods`), kept up to date by events. The consequence is
  eventual consistency: a search may for a few milliseconds still show an apartment that has just been booked.
  Correctness is not at risk, because the final booking is always checked by booking-service (409 on overlap).
* **Duplication:** `ApiException`, `ErrorHandler` and the event records (`Events.java`) exist in both services. This
  is deliberate: the services share no library, so each can be built alone (see point 5). The contract is the JSON shape.
  The risk is that the two copies drift apart; a contract test would catch that (see recommendation).

## 2. Communication
*How do services communicate? What happens if a request times out or another service is unavailable?*

| Interaction | Style | Why |
|---|---|---|
| booking created / updated / cancelled -> apartment-service | **RabbitMQ**, topic exchange `booking.events` | frequent changes |
| apartment deleted -> booking-service | **RabbitMQ**, topic exchange `apartment.events` | must not be lost while booking-service is down |
| "does apartment X exist?" (first booking of an apartment) | **direct REST** `GET /api/apartments/{id}` | rare, needs an immediate answer |

Failure handling, with evidence:

* Direct call has timeouts: `ApartmentClient.java` lines 26-27 (connect 2 s, read 3 s). Without them a hung
  apartment-service would block booking threads indefinitely.
* If apartment-service is unreachable, booking-service answers **503** with a clear message (`ApartmentClient.java` line 38)
  instead of a 500.
* Apartments already validated once are cached in `known_apartments` (`BookingService.java` lines 43-46), so bookings for
  known apartments keep working while apartment-service is down (verified: HTTP 201 with the service stopped).
* Queues are **durable** (`RabbitConfig.java` line 16 / line 14): events published while the consumer is down wait in
  RabbitMQ (verified: queue depth 1 while stopped, 0 after restart, availability updated).
* The listener is idempotent: it upserts by booking id (`BookingEventListener.java` lines 24-26), so redelivery is harmless.
* Weakness found during the review: if RabbitMQ itself is down, `events.publish(...)` throws inside the transaction
  (`BookingService.java` lines 57, 70, 78). Verified: the request returned **500** and the booking was rolled back.
  Data stays consistent (no booking without its event), but writes are unavailable while the broker is down.
  *Fixed now:* `AmqpException` is mapped to **503 "Message broker unavailable, nothing was saved - please retry"** in
  both `ErrorHandler`s. *Remaining:* writes still depend on the broker; see recommendation (outbox).

## 3. Data ownership
*Which service owns each piece of data? Does one service access another service's database directly?*

| Data | Owner | Database |
|---|---|---|
| apartments | apartment-service | `apartment-db` (PostgreSQL, volume `apartment-data`) |
| bookings | booking-service | `booking-db` (PostgreSQL, volume `booking-data`) |
| `booked_periods` (copy of bookings) | apartment-service (read model) | `apartment-db` |
| `known_apartments` (cache of apartment ids) | booking-service (read model) | `booking-db` |

* Each service receives only its own `DB_URL` in `docker-compose.yml`; neither has credentials for the other database.
* Verified: `select * from apartments` in `booking-db` fails with *relation does not exist*.
* Copies of foreign data are read models that are only ever written by the owner's events or API answers,
  never edited by the consumer's business logic.

## 5. Independence
*Can a service be built, tested, and deployed without changing the others? What dependencies make this difficult?*

* Each service has its own `pom.xml`, `Dockerfile`, tests and database, and no shared code module.
* `.github/workflows/services.yml` builds and tests each service separately (matrix) and only when `services/**` changes.
* Verified: `mvn test` in `services/booking-service` alone, then
  `docker compose up -d --build --no-deps --force-recreate booking-service` replaced only that container while the rest
  kept running.
* Dependencies that still make it harder:
  * the event JSON format and the `GET /api/apartments/{id}` response are implicit contracts duplicated in two code bases;
  * the gateway's `nginx.conf` must change if a service is renamed or a new route is added;
  * the frontend assumes the field `apartmentId` in bookings.

## Recommendation (question 8, for later)
Introduce a **transactional outbox** in booking-service: write the event to an `outbox` table in the same transaction
as the booking, and publish it from a scheduler. This removes the dual-write problem (a booking saved but its event lost,
or an event sent for a rolled-back booking) and lets bookings succeed while RabbitMQ is briefly unavailable.
Add a consumer-driven **contract test** for the event JSON so the duplicated `Events` records cannot drift apart.

## Second defect found while testing point 2: gateway kept stale IP addresses
`nginx.conf` used static `upstream` blocks, which nginx resolves once at startup. After `booking-service` was
recreated (new container IP), the gateway kept sending requests to the old address and answered **502** until it was
restarted. Fixed by resolving service names through Docker DNS at request time (`resolver 127.0.0.11 valid=5s` and
`proxy_pass $booking_service`). Verified: after `docker compose up --force-recreate booking-service` the gateway
answers 200 without being restarted.
