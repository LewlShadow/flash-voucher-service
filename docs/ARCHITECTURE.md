# Architecture & Design Decisions

## System Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        Client                               │
└────────────────────────────┬────────────────────────────────┘
                             │ POST /api/v1/claims
                             ▼
┌─────────────────────────────────────────────────────────────┐
│                   ClaimIntakeService                        │
│  1. Validate user + campaign exist                          │
│  2. Check duplicate via Redis SET                           │
│  3. Persist Claim (status=PENDING) to PostgreSQL            │
│  4. Push to Redis Sorted Set (score = loyaltyPoints)        │
│  5. Return 202 + claimId                                    │
└────────────────────────────┬────────────────────────────────┘
                             │
                    Redis Sorted Set
                 campaign:{id}:queue
                 (score = loyaltyPoints)
                             │
                             ▼ @Scheduled (100ms)
┌─────────────────────────────────────────────────────────────┐
│                  ClaimProcessorService                      │
│  1. reverseRange queue → highest-loyalty claimId            │
│  2. ZREM (atomic pop)                                       │
│  3. Delegates to ClaimTransactionService ↓                  │
└────────────────────────────┬────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────┐
│               ClaimTransactionService (@Transactional)      │
│  1. DECR campaign:{id}:remaining                            │
│     → if < 0: INCR back, reject claim                      │
│  2. SELECT voucher FOR UPDATE SKIP LOCKED                   │
│  3. voucher.claim() + claim.approve(voucher)                │
│  4. save voucher + claim + update campaign count            │
└─────────────────────────────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────┐
│                      PostgreSQL                             │
│  campaigns / users / vouchers / claims                      │
└─────────────────────────────────────────────────────────────┘
```

---

## Key Design Decisions

### 1. Why a Redis Priority Queue instead of direct DB processing?

**The problem:** When thousands of requests arrive in the same millisecond window, there is no meaningful "arrival order" at the HTTP layer. A naive approach (first DB write wins) would allocate vouchers arbitrarily, ignoring loyalty points entirely.

**The solution:** Decouple intake from processing. All simultaneous requests are collected into a Redis Sorted Set where the score is `loyaltyPoints`. The processor always picks the highest score, so priority is enforced regardless of HTTP arrival order.

**Rejected alternatives:**
- *DB-level priority with `FOR UPDATE`*: Still first-come-first-served at the lock level; doesn't enforce loyalty order under concurrent load.
- *Kafka with a priority topic*: Kafka doesn't natively support priority queues per partition. Would require a custom consumer with a priority buffer — more complex with no benefit at this scale.

---

### 2. Why two-phase (async) claiming instead of synchronous?

A synchronous claim would require holding a DB transaction open while competing with other threads for the capacity counter — leading to lock contention, timeouts, and degraded throughput under flash-sale conditions.

The async model decouples throughput (intake) from correctness (processing), allowing the service to absorb burst traffic without blocking.

**Trade-off:** The client must poll for status. This is acceptable for a flash-sale scenario where users expect a brief wait.

---

### 3. How overselling is prevented

Two layers of protection:

1. **Redis `DECR` on `campaign:{id}:remaining`** — atomic, fast. Acts as the first gate. If the counter goes negative, the operation is reversed and the claim is rejected immediately — no DB write needed.
2. **PostgreSQL `SELECT ... FOR UPDATE SKIP LOCKED`** — handles the edge case where the Redis counter and DB get out of sync (e.g., crash between Redis DECR and DB commit). The `SKIP LOCKED` hint prevents processor threads from blocking each other.

---

### 4. How duplicate claims are prevented

Two layers:

1. **Redis SET `campaign:{id}:claimed_users`** — O(1) check at intake time. Rejects the request before creating any DB record.
2. **PostgreSQL `UNIQUE(user_id, campaign_id)` constraint on `claims`** — hard guarantee even if the Redis check is bypassed (e.g., Redis eviction, cache miss).

---

### 5. Package-by-Feature with Tactical DDD

The codebase is organised by feature (`campaign/`, `claim/`, `user/`, `voucher/`) rather than by layer (`controller/`, `service/`, `repository/`). Each feature package is self-contained and owns its full vertical slice.

Tactical DDD concepts are applied without the full overhead:
- **Aggregate roots** (`Campaign`, `Claim`) enforce their own invariants via methods (`campaign.assertClaimable()`, `claim.approve()`, `claim.reject()`).
- **Application services** (`ClaimIntakeService`, `ClaimProcessorService`, `ClaimTransactionService`) orchestrate use cases without embedding business rules.
- **Domain exceptions** (`DuplicateClaimException`, `CampaignNotActiveException`, `CampaignNotFoundException`, `UserNotFoundException`, `CampaignNameConflictException`) make intent explicit.

Full DDD (bounded contexts, domain events, CQRS) was deliberately not applied — the domain is too small to justify the overhead.

---

## Data Model

```
campaigns
  id             UUID PK
  name           VARCHAR UNIQUE
  total_capacity INT
  claimed_count  INT DEFAULT 0
  status         VARCHAR(20)
  created_at     TIMESTAMP

users
  id             UUID PK
  name           VARCHAR
  loyalty_points INT
  created_at     TIMESTAMP

vouchers
  id             UUID PK
  code           VARCHAR UNIQUE
  campaign_id    UUID FK → campaigns
  status         ENUM(AVAILABLE, CLAIMED)
  claimed_at     TIMESTAMP nullable

claims
  id             UUID PK
  user_id        UUID FK → users
  campaign_id    UUID FK → campaigns
  voucher_id     UUID FK → vouchers (nullable until approved)
  status         ENUM(PENDING, APPROVED, REJECTED)
  reason         VARCHAR nullable
  created_at     TIMESTAMP
  processed_at   TIMESTAMP nullable
  UNIQUE (user_id, campaign_id)
```

---

## What I Would Do Differently in Production

| Concern | Current approach | Production approach |
|---|---|---|
| Processor scaling | Single in-process `@Scheduled` | Distributed workers with Redis-based leader election or a proper queue (SQS, RabbitMQ) |
| Priority queue | Redis Sorted Set (single node) | Redis Cluster or a dedicated priority queue service |
| Admin auth | Static `X-Admin-Key` header | OAuth2 / JWT with role-based access control |
| Claim result delivery | Client polling | WebSocket push or webhook callback |
| Observability | Spring Boot Actuator | Distributed tracing (OpenTelemetry), structured logging, Prometheus metrics on queue depth and processing latency |
| Campaign voucher codes | UUID-based strings | Integration with an external code generation/validation system |
