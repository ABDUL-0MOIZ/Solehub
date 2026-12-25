# Payment Service

Payment Service `RESERVED` order ka amount Order Service se read karta hai, apni PostgreSQL database mein payment record rakhta hai, aur successful payment ke baad Order Service ko inventory commit karne ko kehta hai. Client apni taraf se payment amount nahi bhej sakta.

## Important: demo gateway

Is version mein `DemoPaymentGateway` local learning simulator hai, real payment processor nahi. `demo_approved` token payment ko approve karta hai; koi doosra non-empty token decline hota hai. Koi card number/CVV accept ya store nahi kiya jata. Live money charge karne se pehle PSP adapter (misal ke taur par Stripe/Adyen) aur verified provider webhooks implement karne honge. Provider method idempotency key receive karta hai.

## Request flow

1. Customer `POST /api/v1/payments` with Bearer JWT and `Idempotency-Key` bhejta hai.
2. Service Order Service se order fetch karti hai. Order owner aur `RESERVED` state verify hoti hai; amount saved order total hota hai.
3. `PROCESSING` payment row pehle save hoti hai. Demo provider approve/decline result deta hai; payment record update hota hai.
4. Approval par Payment Service private Order endpoint call karti hai. Order Inventory reservations commit karke `FULFILLED` state karta hai. Retry-safe order fulfillment ko repeat request par dobara call kiya ja sakta hai.

Payment Service apni `solehub_payments` database aur Flyway migration use karti hai. Orders database ke tables share nahi hote. Payment method token, JWT, ya card data database mein save nahi hota.

## API

| Method | Route | Access |
| --- | --- | --- |
| `POST` | `/api/v1/payments` | Authenticated order owner |
| `GET` | `/api/v1/payments/me` | Authenticated customer |
| `GET` | `/api/v1/payments/{id}` | Owner, `EMPLOYEE`, or `ADMIN` |

```http
POST /api/v1/payments
Authorization: Bearer <JWT>
Idempotency-Key: payment-checkout-001
Content-Type: application/json
```

```json
{"orderId":"<reserved-order-uuid>","paymentMethodToken":"demo_approved"}
```

`SUCCEEDED` payment par order fulfillment retry karne ke liye same idempotency key se same request bhejein. `DECLINED` attempt ko nayi payment attempt/key chahiye.

## Code guide

- `controller/PaymentController.java`: HTTP endpoints.
- `service/PaymentService.java`: ownership, order-state, idempotency, persistence, aur post-payment fulfillment flow.
- `service/PaymentGateway.java`: provider interface.
- `service/DemoPaymentGateway.java`: local-only fake PSP.
- `client/OrderClient.java`: JWT-forwarded Order Service requests.
- `model/Payment.java`, `model/PaymentStatus.java`: persisted payment state.
- `src/main/resources/db/migration/V1__payments_schema.sql`: payment table and idempotency constraint.
