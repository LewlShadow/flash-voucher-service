# Voucher Issuance Service

A high-performance, resilient Spring Boot service for managing flash-sale voucher campaigns. Handles thousands of concurrent claim requests while maintaining strict data integrity and priority-based allocation.

## Architecture Summary

Claims are processed in **two phases**:

1. **Intake** — Request is validated and enqueued into a Redis Sorted Set (score = user's loyalty points). Returns `202 Accepted` immediately.
2. **Processing** — A scheduled processor drains the queue in priority order (highest loyalty points first), atomically reserves capacity, and assigns a voucher.

This design ensures:
- No overselling — Redis `DECR` gates capacity atomically before any DB write
- Priority fairness — simultaneous requests are ordered by loyalty points, not HTTP arrival time
- Idempotency — duplicate claims per user/campaign are rejected before enqueuing

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for full design rationale.

## Prerequisites

- Docker & Docker Compose
- Java 17+
- Maven 3.8+

## Running the Application

**1. Start infrastructure**

```bash
docker-compose up -d
```

This starts PostgreSQL 16 and Redis 7.

**2. Run the application**

```bash
./mvnw spring-boot:run
```

The service starts on `http://localhost:8080`.

**3. Run everything in Docker (alternative)**

```bash
docker-compose --profile app up -d
```

## Running Tests

```bash
./mvnw test
```

Integration tests use Testcontainers — Docker must be running.

## Quick Smoke Test

**Step 1 — Create a campaign**

```bash
curl -X POST http://localhost:8080/api/v1/admin/campaigns \
  -H "Content-Type: application/json" \
  -H "X-Admin-Key: admin-secret" \
  -d '{"name": "BLACK_FRIDAY", "totalCapacity": 5000}'
```

**Step 2 — Seed some users**

```bash
curl -X POST http://localhost:8080/api/v1/admin/users \
  -H "Content-Type: application/json" \
  -H "X-Admin-Key: admin-secret" \
  -d '{"name": "Alice", "loyaltyPoints": 850}'

curl -X POST http://localhost:8080/api/v1/admin/users \
  -H "Content-Type: application/json" \
  -H "X-Admin-Key: admin-secret" \
  -d '{"name": "Bob", "loyaltyPoints": 200}'
```

**Step 3 — Submit claims**

```bash
curl -X POST http://localhost:8080/api/v1/claims \
  -H "Content-Type: application/json" \
  -d '{"userId": "<alice-id>", "campaignId": "<campaign-id>"}'
```

Response: `202 Accepted`
```json
{
  "data": {
    "claimId": "3f2a...",
    "status": "PENDING"
  }
}
```

**Step 4 — Poll claim status**

```bash
curl http://localhost:8080/api/v1/claims/3f2a...
```

Response when approved:
```json
{
  "data": {
    "claimId": "3f2a...",
    "status": "APPROVED",
    "voucherCode": "VOUCHER-7c91d..."
  }
}
```

See [docs/API.md](docs/API.md) for full endpoint reference, or open the interactive Swagger UI at `http://localhost:8080/swagger-ui.html` once the app is running.

## Assumptions

- Voucher codes are UUID-based strings generated at campaign creation time.
- Users are pre-seeded via the admin API (loyalty points are mocked, not pulled from an external service).
- The claim processor runs in-process on a 100ms polling interval — suitable for a single instance deployment.
- Admin endpoints are protected by a static `X-Admin-Key` header (sufficient for this exercise; production would use proper auth).
- Flyway manages schema migrations — no manual DB setup required.
