# Inventory Service

The Inventory Service is the source of truth for stock by product variant and warehouse. Product and variant IDs are stored as identifiers only; Inventory does not create database foreign keys into Product Service's database.

## Stock model

- `quantityOnHand`: physical units currently in the warehouse.
- `quantityReserved`: units held for active orders.
- `availableQuantity`: calculated as on hand minus reserved.
- A row is unique per variant and warehouse. Warehouse codes are uppercased; omitted query warehouse defaults to `DEFAULT`.
- Row locks protect stock changes, while a database check constraint prevents negative or over-reserved quantities.
- Reservations use a caller-supplied `referenceId`. Repeating the same request is idempotent; reusing its reference for a different quantity is rejected.
- Reservations expire after 15 minutes by default. Send an optional future `expiresAt` timestamp to choose another expiry; the scheduled worker releases expired holds.
- Each change writes an immutable movement record and a Kafka outbox row in the same PostgreSQL transaction.

## API

All routes are under `/api/v1/inventory`.

| Method and route | Purpose |
| --- | --- |
| `POST /stock` | Create a stock record for a variant/warehouse |
| `GET /stock/{variantId}?warehouseCode=DEFAULT` | Read current stock and availability |
| `GET /products/{productId}/stock` | Read stock for all variants/warehouses of a product |
| `GET /stock/{variantId}/movements` | Read the latest 100 stock movements |
| `PATCH /stock/{variantId}/adjustments?warehouseCode=DEFAULT` | Apply a signed stock correction with reason/reference |
| `POST /stock/{variantId}/reservations` | Reserve available units for an order/reference |
| `POST /reservations/{reservationId}/release` | Release an active reservation |
| `POST /reservations/{reservationId}/commit` | Fulfill an active reservation and reduce on-hand stock |

Example stock creation:

```json
{
  "productId": "product-uuid",
  "variantId": "variant-uuid",
  "sku": "SOLE-42-BLK",
  "warehouseCode": "KHI-01",
  "quantityOnHand": 25
}
```

Example reservation:

```json
{
  "referenceId": "order-10042",
  "warehouseCode": "KHI-01",
  "quantity": 2,
  "expiresAt": null
}
```

## Redis and Kafka

Redis caches individual stock reads for 30 seconds. Mutations evict the matching cache key after the PostgreSQL transaction commits. Redis is an optimization; database reads still work if Redis is unavailable.

Kafka events are published to `inventory.events` by an outbox relay. The relay sends the event key as the variant ID to preserve per-variant partition order. Payloads include an `eventId` for consumer deduplication. Delivery is at least once: consumers should be idempotent because a process can restart after Kafka acknowledges an event but before PostgreSQL marks its outbox row published.

## Local configuration

The Config Server file `inventory-service.yaml` reads `INVENTORY_DB_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, and `KAFKA_BOOTSTRAP_SERVERS`. Inventory Service optionally imports the project `.env` when launched from either the repository root or the service directory; process environment variables still override local values.

Flyway applies versioned schema migrations from `src/main/resources/db/migration`; Hibernate validates the resulting schema instead of mutating it. PostgreSQL bootstrap creates the dedicated `solehub_inventory` database on a fresh data volume using `docker/postgres/init/01-create-inventory-database.sql`. For an older data volume, create that database once before starting Inventory Service.
