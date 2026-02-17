# Mini-doodle
A Spring Boot + Java service that simulates a lightweight meeting scheduling platform (“mini Doodle”).

## Run locally (Gradle)
- Start Postgres (either your local install or via docker):
  - DB: `minidoodle`, user/pass: `minidoodle`/`minidoodle`
  - Default JDBC: `jdbc:postgresql://localhost:5432/minidoodle`
- Run the app:

```bash
./gradlew bootRun
```

## Run with Docker Compose
Build + run Postgres and the app:

```bash
docker compose up --build
```

App will be available on [`http://localhost:8080`](http://localhost:8080).

## OpenAPI / Swagger
- Swagger UI: [`http://localhost:8080/swagger-ui.html`](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON: [`http://localhost:8080/v3/api-docs`](http://localhost:8080/v3/api-docs)

## Metrics / Observability
This service exposes Prometheus-compatible metrics via Spring Boot Actuator:
- Prometheus endpoint: [`http://localhost:8080/actuator/prometheus`](http://localhost:8080/actuator/prometheus)

## Curl examples
Below examples assume you already have user IDs. In this project, you can enable demo seed data via Liquibase.

### Enable demo seed data
The repo includes an optional Liquibase changelog (`008-seed-demo-data.sql`) guarded by the `demo` context.
Enable it by setting:
- `spring.liquibase.contexts=demo`

For example (Gradle):
```bash
SPRING_LIQUIBASE_CONTEXTS=demo ./gradlew bootRun
```

Seeded IDs (demo context):
- Alice (organizer): `a11ce111-1111-1111-1111-111111111111`
- Bob: `b0b22222-2222-2222-2222-222222222222`
- Caleb: `ca1eb333-3333-3333-3333-333333333333`
- Alice organizer slot (BUSY 10-11, but free coverage 10-12): `aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa`
- Bob slot (FREE 10-11): `bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1`
- Caleb slot (FREE 10-11): `cccccccc-cccc-cccc-cccc-ccccccccccc1`
- Seeded meeting: `99999999-9999-9999-9999-999999999999`

To disable seeding, don't set `SPRING_LIQUIBASE_CONTEXTS` (default is no contexts).

### Create a time slot
```bash
curl -X POST "http://localhost:8080/users/a11ce111-1111-1111-1111-111111111111/slots" \
  -H "Content-Type: application/json" \
  -d '{
    "startTime": "2026-02-15T12:00:00Z",
    "endTime": "2026-02-15T13:00:00Z",
    "status": "FREE"
  }'
```

### Query availability (calendar snapshot)
```bash
curl "http://localhost:8080/users/a11ce111-1111-1111-1111-111111111111/calendar?from=2026-02-15T00:00:00Z&to=2026-02-16T00:00:00Z"
```

### Book a meeting
```bash
curl -X POST "http://localhost:8080/meetings" \
  -H "Content-Type: application/json" \
  -d '{
    "organizerId": "a11ce111-1111-1111-1111-111111111111",
    "organizerSlotId": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
    "title": "Planning",
    "description": "Discuss roadmap",
    "participantIds": ["ca1eb333-3333-3333-3333-333333333333"]  // Caleb
  }'
```

### Cancel a meeting
```bash
curl -X DELETE "http://localhost:8080/meetings/99999999-9999-9999-9999-999999999999" \
  -H "Content-Type: application/json" \
  -d '"a11ce111-1111-1111-1111-111111111111"'
```

## Exclusion constraints and race conditions
PostgreSQL exclusion constraints are used to prevent overlapping intervals at the database level (e.g., for user events / busy windows).

In the codebase:
- The DB enforces "no overlap" via exclusion constraints (e.g. `user_events_no_overlap`).
- The booking flow also uses `SELECT ... FOR UPDATE` (pessimistic lock) on the organizer slot to serialize concurrent booking of the same slot.

