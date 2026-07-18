# API Reference

Base URL: `http://localhost:8080`

**Interactive Swagger UI:** `http://localhost:8080/swagger-ui.html`
Click **Authorize** and enter `admin-secret` to unlock admin endpoints and use "Try it out" directly.

**Raw OpenAPI spec:** `http://localhost:8080/api-docs` (importable into Postman)

---

All responses follow a consistent envelope:

```json
{
  "data": { ... },       // present on success
  "error": "message"     // present on failure
}
```

---

## Admin Endpoints

All admin endpoints require the header: `X-Admin-Key: admin-secret`

---

### Create Campaign

Creates a new voucher campaign and pre-generates its voucher pool.

```
POST /api/v1/admin/campaigns
```

**Request**

```json
{
  "name": "BLACK_FRIDAY",
  "totalCapacity": 5000
}
```

| Field | Type | Required | Description |
|---|---|---|---|
| `name` | string | yes | Unique campaign identifier |
| `totalCapacity` | integer | yes | Maximum number of vouchers (> 0) |

**Response — `201 Created`**

```json
{
  "data": {
    "id": "a1b2c3...",
    "name": "BLACK_FRIDAY",
    "totalCapacity": 5000,
    "claimedCount": 0,
    "status": "ACTIVE",
    "createdAt": "2024-11-29T10:00:00Z"
  }
}
```

**Errors**

| Status | Reason |
|---|---|
| `400` | Missing/invalid fields |
| `409` | Campaign name already exists |
| `401` | Missing or invalid `X-Admin-Key` |

---

### Create User

Seeds a mock user with loyalty points.

```
POST /api/v1/admin/users
```

**Request**

```json
{
  "name": "Alice",
  "loyaltyPoints": 850
}
```

| Field | Type | Required | Description |
|---|---|---|---|
| `name` | string | yes | Display name |
| `loyaltyPoints` | integer | yes | Priority score (>= 0) |

**Response — `201 Created`**

```json
{
  "data": {
    "id": "u9x8y7...",
    "name": "Alice",
    "loyaltyPoints": 850,
    "createdAt": "2024-11-29T10:01:00Z"
  }
}
```

**Errors**

| Status | Reason |
|---|---|
| `400` | Missing/invalid fields |
| `401` | Missing or invalid `X-Admin-Key` |

---

## Public Endpoints

---

### Submit Claim

Enqueues a voucher claim for a user. Returns immediately with `PENDING` status.

```
POST /api/v1/claims
```

**Request**

```json
{
  "userId": "u9x8y7...",
  "campaignId": "a1b2c3..."
}
```

| Field | Type | Required | Description |
|---|---|---|---|
| `userId` | UUID string | yes | ID of the claiming user |
| `campaignId` | UUID string | yes | ID of the target campaign |

**Response — `202 Accepted`**

```json
{
  "data": {
    "claimId": "c3d4e5...",
    "status": "PENDING"
  }
}
```

**Errors**

| Status | Reason |
|---|---|
| `400` | Missing/invalid fields |
| `404` | User or campaign not found |
| `409` | User has already claimed (or is pending) for this campaign |
| `410` | Campaign has ended (capacity exhausted) |

---

### Get Claim Status

Polls the result of a previously submitted claim.

```
GET /api/v1/claims/{claimId}
```

**Response — `200 OK` (pending)**

```json
{
  "data": {
    "claimId": "c3d4e5...",
    "status": "PENDING"
  }
}
```

**Response — `200 OK` (approved)**

```json
{
  "data": {
    "claimId": "c3d4e5...",
    "status": "APPROVED",
    "voucherCode": "VOUCHER-7c91d4a2-...",
    "processedAt": "2024-11-29T10:01:05Z"
  }
}
```

**Response — `200 OK` (rejected — capacity exceeded)**

```json
{
  "data": {
    "claimId": "c3d4e5...",
    "status": "REJECTED",
    "reason": "Campaign capacity exceeded",
    "processedAt": "2024-11-29T10:01:05Z"
  }
}
```

**Errors**

| Status | Reason |
|---|---|
| `404` | Claim ID not found |

---

## Error Response Format

All errors return the same envelope:

```json
{
  "error": "Human-readable message describing what went wrong"
}
```
