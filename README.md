# TDB Meals Pre-Order Service

A Spring Boot 3 service for pre-ordering vegetarian meal coupons at temple board pilgrim centres and dining halls.

## Tech Stack

- Java 17, Spring Boot 3.4, Maven Wrapper
- Spring Data JPA, Hibernate (`ddl-auto: validate`)
- Liquibase SQL migrations
- H2 (file database when running locally, in-memory for tests)
- Spotless (`google-java-format`, AOSP)
- springdoc OpenAPI (`/swagger-ui.html`)
- Spring Boot Actuator (`/actuator/health`, liveness & readiness probes)

## Configuration

| Environment variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:h2:file:./data/tdb-meals;AUTO_SERVER=FALSE;LOCK_TIMEOUT=5000` | H2 JDBC URL |
| `DB_USERNAME` | `sa` | DB username |
| `DB_PASSWORD` | _(empty)_ | DB password |
| `DB_LOCK_TIMEOUT_MS` | `5000` | Database lock timeout (ms) |
| `APP_TIMEZONE` | `Asia/Kolkata` | Application business timezone |
| `ORDERS_MAX_DAYS_AHEAD` | `30` | Max booking horizon in days |

## Run Locally

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Health check: `GET http://localhost:8080/actuator/health`  
API docs: `http://localhost:8080/swagger-ui.html`

## Build, Format Check & Tests

```bash
./mvnw spotless:check verify
```

## Pull Requests

- P1 – Meals and Orders API: https://github.com/Ajinasibrahim/tdb-meals-service/pull/1
- P2 – Order Search: https://github.com/Ajinasibrahim/tdb-meals-service/pull/2
- P3 – Daily Limits: https://github.com/Ajinasibrahim/tdb-meals-service/pull/3
- P4 – Cancellation and Daily Collection: https://github.com/Ajinasibrahim/tdb-meals-service/pull/4

## Production Readiness Notes

- **Authentication & authorization:** Not yet enforced; staff/admin endpoints must be protected with JWT/OAuth2 and RBAC before production use.
- **Database verification:** Built and tested against H2. Migrations, lock timeouts, `PESSIMISTIC_WRITE` behaviour, and index query plans must be verified on the real production database before rollout.
- **Lock throughput:** Daily quota reservation uses pessimistic row locks; bursts on a single meal type/date serialize through that row and return `503` with `Retry-After` on lock timeout.
