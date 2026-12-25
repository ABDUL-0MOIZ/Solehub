# SoleHub Customer Web

A React/Vite customer storefront and staff workspace for the SoleHub microservices project.

## Run locally

1. Start the SoleHub services and API Gateway. The gateway is expected at `http://localhost:8080` by default.
2. In this folder, run `npm install` and then `npm run dev`.
3. Open `http://localhost:5173`.

Set `VITE_GATEWAY_URL` in a local `.env` file when the gateway uses another address. Vite forwards `/auth` and `/api` to the gateway, so browser requests stay same-origin during development.

## Screens and flows

- Public product catalog, category filters, search, sizes, and bag.
- Account registration and sign-in through Auth Service.
- Order reservation through Order Service, then a clearly labeled **demo payment** choice through Payment Service.
- Customer order and payment history.
- Employee workspace for products, categories, brands, variants, and initial stock.
- Admin workspace adds user role management.

Product and inventory records are managed by their owning services through the gateway. The workspace requires an authenticated `EMPLOYEE` or `ADMIN` token; public registration creates a `USER`. Bootstrap the first admin using the project's Auth Service procedure.

The payment UI does not collect or process real card details. The demo result is for local integration learning only.
