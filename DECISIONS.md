# Decisions and Trade-offs

## System Invariants
1. **Inventory cannot be negative:** A product's inventory must never fall below zero. Concurrent checkouts competing for the same item must serialize or fail.
2. **Coupons are single-use:** A coupon cannot be redeemed by more than one successful checkout.
3. **Idempotent Checkouts:** A client retrying a checkout request with the same `Idempotency-Key` must receive the exact same response as the initial request, without charging inventory twice.

## Ambiguities and Semantics Selected
* **Cart Pricing Validation:** I decided that adding an item to a cart does *not* lock its price or reserve inventory. Price and inventory are evaluated strictly at the moment of checkout.
* **Coupon Math:** The spec requires a "10% off" coupon. I implemented this as a percentage-based discount applied to the gross total, rounding down to the nearest cent (`Math.floor`) to favor the store and ensure deterministic integer math.

## Material Design Decisions

### Decision: Idempotency Strategy
**Context:** Clients may retry a checkout request on timeout, risking duplicate orders.
**Options considered:** 
1. Rely on the client to check cart status. 
2. Implement an `Idempotency-Key` header and database table.
**Choice:** Option 2.
**Why:** An `Idempotency-Key` safely intercepts concurrent network retries. If the key exists, we immediately return the saved `responseBody` without running business logic.
**Consequences:** Requires storing request/response payloads, but guarantees safe client retries.

### Decision: Concurrency and Transaction Management
**Context:** We need to prevent race conditions when two users check out the same limited-stock item simultaneously.
**Options considered:** 
1. Application-level Java locks (`ReentrantLock`).
2. Database-level Pessimistic Write Locks.
**Choice:** Database Pessimistic Write Locks (`@Lock(LockModeType.PESSIMISTIC_WRITE)`).
**Why:** Java-level locks do not scale across multiple service instances. Database-level row locking forces concurrent transactions for the same product to queue up and execute sequentially, guaranteeing no dirty reads.
**Consequences:** Slightly slower checkout for highly contested items, but 100% data integrity.

### Decision: Money and Rounding Rules
**Context:** Floating point arithmetic (like `double` or `float`) introduces precision errors.
**Choice:** Store all prices and totals in minor units (cents) as `Integer`.
**Why:** Cents are universally supported by integer types, fast, and eliminate float precision bugs.

### Decision: In-Memory Database Choice
**Choice:** H2 In-Memory Database via Spring Boot.
**Why:** It provides real ACID-compliant transactions, unlike in-memory HashMaps. This demonstrates how the system preserves invariants in a way that trivially ports to PostgreSQL in production.

### Decision: Implemented vs. Deferred
**Implemented:** ACID transactions, pessimistic locking, idempotency keys, inventory constraints, percentage discounting, and admin coupon generation.
**Deferred:** Real JWT authentication (used a mock `x-admin` header instead) and background expiration of abandoned carts.

## AI Use
AI was used to scaffold the boilerplate for Spring Boot and generate the initial H2 database configuration.

## Next Two Hours
If given another two hours, I would implement a `GET /orders/{id}` endpoint and add a strict schema validation library (like `jakarta.validation`) for all inbound API requests.