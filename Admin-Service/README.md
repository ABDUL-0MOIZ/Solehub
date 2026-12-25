# Admin Service

Admin Service privileged user management API aur audit history deta hai. Admin JWT har route par validate hota hai; sirf `ADMIN` role requests chala sakta hai. Actual user records MongoDB mein Auth Service own karta hai, is liye Admin Service Auth APIs call karta hai aur Auth database ko directly access nahi karta.

Role update se pehle Admin Service audit row `REQUESTED` save karta hai. Auth Service update successful ho to row `SUCCEEDED` hoti hai; reject/outage par `FAILED` mark hoti hai. Password hashes API response ya audit mein shamil nahi. Auth Service self-demotion aur last-admin demotion rokta hai. Public registration se koi user khud ADMIN nahi ban sakta.

## API

| Method | Route | Access |
| --- | --- | --- |
| `GET` | `/api/v1/admin/users` | `ADMIN` |
| `PATCH` | `/api/v1/admin/users/{id}/role` | `ADMIN` |
| `GET` | `/api/v1/admin/audit` | `ADMIN` |

```http
PATCH /api/v1/admin/users/<user-id>/role
Authorization: Bearer <ADMIN-JWT>
Content-Type: application/json
```

```json
{"role":"EMPLOYEE"}
```

Allowed roles: `USER`, `EMPLOYEE`, `ADMIN`. Pehla admin local operator Auth MongoDB user record par bootstrap karta hai; uske baad Admin Service audited role changes ke liye use karein.

Admin audit ki apni `solehub_admin` PostgreSQL database aur Flyway migration hai.

## Code guide

- `controller/AdminController.java`: admin-only routes.
- `service/AdminService.java`: Auth call orchestration aur audit lifecycle.
- `client/AuthUserClient.java`: Auth Service role/user API calls with original admin JWT.
- `model/AdminAuditEntry.java` and `repository/AdminAuditRepository.java`: audit persistence.
- `config/SecurityConfig.java`: RSA JWT verification and exact `ADMIN` authority requirement.
- Auth-side privileged API: `auth-service/.../controller/AdminUserController.java`.
