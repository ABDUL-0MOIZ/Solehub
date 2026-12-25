# Order Service

Order Service customer orders own karta hai. Yeh Product Service se current catalog/variant verify karta hai aur Inventory Service se stock reserve, release aur commit karwata hai. Is service ki apni PostgreSQL database `solehub_orders` hai; doosri services ke database tables share nahin hote.

## Order lifecycle

1. Authenticated customer `POST /api/v1/orders` ko `Idempotency-Key` header ke sath call karta hai.
2. Order Service JWT subject (email) se customer identity leta hai; request body mein customer email qabool nahin karta.
3. Product Service se product ka `ACTIVE` status aur variant ka active SKU/price verify hota hai. Order mein price, SKU, size aur color ka immutable snapshot save hota hai.
4. Order `RESERVING` status ke sath PostgreSQL mein pehle persist hota hai. Phir har order item ke liye Inventory Service ko deterministic reference se stock reserve request jati hai.
5. Tamam items reserve hon to order `RESERVED` hota hai. Definite stock/catalog failure par pehle se liye holds release karke order `RESERVATION_FAILED` mark hota hai.
6. Agar downstream timeout/5xx aaye to order `RESERVING` rehta hai; caller same idempotency key se retry kar sakta hai. Inventory reservation idempotency retry ko duplicate stock hold se bachati hai.
7. Customer apna RESERVED order cancel kar sakta hai. Payment Service reserved total charge karta hai. Confirmed payment ke baad woh private Order Service endpoint call karta hai, jo Inventory reservations commit karke order ko `FULFILLED` karta hai. Manual staff fulfil endpoint operational recovery ke liye hai.
8. Inventory ke `Reservation expired` Kafka event par order `RESERVATION_FAILED` ho jata hai. Consumer duplicate event ko safely dobara process kar sakta hai.

DB aur Inventory HTTP request ek distributed transaction nahin hain. `RESERVING`, `CANCELLING`, aur `FULFILLING` states saga progress ko persist karte hain; operations retry-safe hain. Inventory reservation ka default expiry 15 minute hai.

## Order states

| State | Meaning |
| --- | --- |
| `RESERVING` | Order persisted; inventory reservation workflow chal raha hai ya same idempotency key se retry ka intezar hai. |
| `RESERVED` | Tamam item quantities Inventory mein hold hain. |
| `CANCELLING` | Inventory holds release ho rahe hain; failure par cancel endpoint retry karein. |
| `CANCELLED` | Holds release ho chuke hain. |
| `FULFILLING` | Inventory commits chal rahe hain; payment request ko same idempotency key se retry karke completion resume karein. |
| `FULFILLED` | Tamam held quantities on-hand stock se commit ho chuki hain. |
| `RESERVATION_FAILED` | Stock hold fail hua ya expiry event mila; is order ko dobara activate nahin kiya jata. Naye order ke liye naya idempotency key use karein. |

## API

Gateway base URL: `http://localhost:8080`. Har call mein `Authorization: Bearer <JWT>` bhejein.

| Method | Route | Access |
| --- | --- | --- |
| `POST` | `/api/v1/orders` | Authenticated user; `Idempotency-Key` required |
| `GET` | `/api/v1/orders/me` | User apne paginated orders |
| `GET` | `/api/v1/orders/{id}` | Owner, `EMPLOYEE`, ya `ADMIN` |
| `POST` | `/api/v1/orders/{id}/cancel` | Owner, `EMPLOYEE`, ya `ADMIN` |
| `GET` | `/api/v1/orders` | `EMPLOYEE` ya `ADMIN`; all orders paginated |
Payment Service ka private `POST /internal/orders/{id}/fulfill` endpoint public Gateway route se expose nahin hai aur shared internal service token ke baghair kaam nahin karta. Public staff fulfillment endpoint nahi hai, taake payment confirmation ke baghair stock commit na ho.

Example:

```http
POST /api/v1/orders
Authorization: Bearer <JWT>
Idempotency-Key: checkout-2026-12-03-abc123
Content-Type: application/json
```

```json
{
  "items": [
    {
      "productId": "<active-product-uuid>",
      "variantId": "<active-variant-uuid>",
      "warehouseCode": "KHI-01",
      "quantity": 2
    }
  ]
}
```

Retry mein wohi `Idempotency-Key` aur wohi item request bhejein. Wohi key mukhtalif items ke sath bhejne par `409 Conflict` aata hai. User kisi doosre customer ke order ID ko dekh nahin sakta; API `404` return karti hai.

## Security boundaries

- Order, Product, aur Inventory apps har inbound request par Auth Service ki RSA public key se JWT verify karte hain; sirf Gateway par bharosa nahin hota.
- JWT `role` claim `USER`, `EMPLOYEE`, ya `ADMIN` Spring authorities mein map hota hai.
- Product reads authenticated users ko milte hain; catalog changes staff/admin ko.
- Inventory stock reads authenticated users ko milte hain; initial stock, adjustment aur movement history staff/admin ke liye hain.
- Reservation endpoints JWT ke ilawa `X-Internal-Service-Token` require karte hain. Order Service request mein original verified user JWT aur private service token dono forward karta hai. Browser/client ko private token kabhi na dein.
- Order lookup mein email JWT subject se aata hai, request body se nahin. Owner check fail ho to endpoint `404` deta hai.
- Public registration hamesha `USER` banati hai; request body ka role authority nahin rakhta. Local learning setup mein pehla `ADMIN` MongoDB operator access se `userdb.User` record par role update karke bootstrap karein. Public self-promotion endpoint jaan-boojh kar nahin hai.

## Local setup

1. `.env.example` ko `.env` mein copy karein aur apne local secrets set karein. `SOLEHUBE_INTERNAL_SERVICE_TOKEN` ke liye lamba random secret rakhein; yahi value Order aur Inventory Service dono ko milni chahiye.
2. Naye PostgreSQL volume par root se `docker compose up -d postgres mongodb redis kafka` run karein. Init SQL `solehub_inventory` aur `solehub_orders` databases create karti hai.
3. Pehle Config Server (`8889`), phir Eureka (`8761`), Auth (`8089`), Product (`8083`), Inventory (`8082`), Order (`8084`), Payment (`8085`), Admin (`8086`), aur Gateway (`8080`) chalayein.
4. Auth, Product, Inventory, Order, Payment, Admin, aur Gateway apps current module folder ya parent repository folder se optional `.env` load karte hain. RSA public key path `JWT_PUBLIC_KEY_LOCATION` se set hota hai; local default `file:./public.pem` hai. Apps chalate waqt working directory aisi rakhein ke configured key path resolve ho.

PostgreSQL volume pehle se initialize ho chuka ho to Docker ke init scripts dobara run nahin honge. Existing database cluster mein `solehub_orders` ek martaba create karna hoga. Flyway phir Order schema khud migrate karega; Hibernate schema validate karega.

## Code reading guide

- HTTP routes: `controller/OrderController.java`
- Workflow/orchestration: `service/OrderService.java`
- Short DB transactions: `service/OrderPersistenceService.java`
- API response mapping: `service/OrderMapper.java`
- Data model: `model/CustomerOrder.java`, `model/OrderItem.java`, `model/OrderStatus.java`
- Product/Inventory HTTP contracts: `client/`
- JWT/role checks: `config/SecurityConfig.java`
- Caller JWT forwarding: `config/FeignAuthForwardingConfig.java`
- Inventory expiry event: `event/InventoryEventListener.java`
- Database schema: `src/main/resources/db/migration/V1__orders_schema.sql` and `V2__normalize_request_hash_type.sql`

Har layer ka seedha rule: Controller HTTP input dekhta hai; OrderService business workflow chalata hai; OrderPersistenceService chhoti DB transactions karta hai; clients doosri services se baat karte hain. HTTP calls ko DB transaction ke andar hold nahin kiya jata.
