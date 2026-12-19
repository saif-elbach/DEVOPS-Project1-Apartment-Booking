# Running the Apartment Booking application

Web address once started: **http://localhost:8080**
(web forms at `/`, Swagger UI at `/swagger-ui.html`, OpenAPI spec at `/v3/api-docs.yaml` and in `documentation/openapi.yaml`).

## Prerequisites
* Docker Desktop (or Docker Engine + Compose plugin)
* For running tests outside Docker: Java 17 and Maven 3.9

## From a fresh checkout
```bash
git clone https://github.com/saif-elbach/DEVOPS-Project1-Apartment-Booking.git
cd DEVOPS-Project1-Apartment-Booking/apartment-booking

# start (app + PostgreSQL); first start builds the image
docker compose up -d --build

# check that both containers are healthy
docker compose ps

# stop (data is kept in the named volume "pgdata")
docker compose down

# stop and delete all data
docker compose down -v

# run the unit and integration tests (uses an in-memory H2 DB, no Docker needed)
mvn test
```
