# Reliable Checkout & Rewards API

A backend e-commerce checkout service built with Java 17, Spring Boot, and an H2 In-Memory Database. It enforces strict inventory constraints, idempotency, and data consistency using pessimistic database locking.

## Setup and Run Instructions

### Prerequisites
* Java 17 installed and added to your system PATH.

### Starting the Server
Run the following command in the root directory:
```bash
# On Windows
.\gradlew bootRun

# On Mac/Linux
./gradlew bootRun
```
The server will start on port `8080`. The H2 database console is available at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:ecommercedb`, User: `sa`, No Password).

### Running Automated Tests
The test suite includes integration tests verifying that idempotency prevents duplicate orders and double-charged inventory.
```bash
# On Windows
.\gradlew test

# On Mac/Linux
./gradlew test
```

## API Endpoints Overview

### Cart Management
* **`POST /carts`**: Creates a new cart. Returns `id` and `status`.
* **`POST /carts/{id}/items`**: Adds or updates an item. 
  * Body: `{"productId": "p_1", "quantity": 1}`
* **`GET /carts/{id}`**: Returns cart contents, line totals, and overall `total_cents`.

### Checkout
* **`POST /checkout`**: Finalizes an order, deducts inventory, and applies optional coupons.
  * **Required Header:** `Idempotency-Key: <unique-string>`
  * **Body:** `{"cartId": "uuid", "couponCode": null}`
  * **Errors Handled:** `409 INSUFFICIENT_INVENTORY`, `400 CART_ALREADY_CHECKED_OUT`, `400 INVALID_OR_USED_COUPON`.

### Administration
* **`POST /admin/generate-coupon`**: Generates a reward coupon if the milestone (e.g., every 5th order) is met. Requires header `x-admin: true`.
* **`GET /admin/report`**: Returns total orders, gross/net revenue, total discounts, items sold, and coupon statuses. Requires header `x-admin: true`.

## Design Decisions
See **`DECISIONS.md`** for full documentation on invariants, money handling, and transaction strategies.
