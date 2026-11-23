# OAuth2 OIDC Keycloak Microservices

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-18-DD0031?logo=angular&logoColor=white)
![Keycloak](https://img.shields.io/badge/Keycloak-24.0.5-4D4D4D?logo=keycloak&logoColor=white)
![OAuth2](https://img.shields.io/badge/Security-OAuth2%20%2F%20OIDC-0F172A)
![License](https://img.shields.io/badge/License-Educational-blue)

E-commerce microservices demo secured with Keycloak (OAuth2/OIDC). An Angular SPA authenticates users, calls two Spring Boot resource servers with a JWT, and `order-service` enriches orders by calling `inventory-service` through OpenFeign with the same JWT.

## Domain context
- `inventory-service` owns the product catalog (id, name, price, quantity).
- `order-service` owns orders and order lines (`ProductItem`) that reference products by id.
- The Angular frontend consumes both services on behalf of the authenticated user.

The split is intentional: inventory is the source of truth for products, orders is the source of truth for orders.

## Problem addressed
- Each service must know **who** is calling and **which roles** they have.
- Without a central IdP, authentication logic and user data would be duplicated across services.
- When `order-service` calls `inventory-service`, it must forward the user identity; otherwise inventory would have to trust internal calls blindly.

## How the architecture resolves it
- Keycloak (`glsid-realm`) is the central OAuth2/OIDC provider. The Angular SPA (`ecom-client-angular`) uses Authorization Code + PKCE and receives a JWT containing `realm_access.roles`.
- Both backends are stateless resource servers. They validate JWTs against Keycloak JWKs, map roles with `JwtAuthConverter` (`realm_access.roles` -> `ROLE_*`), and enforce access rules:
  - `inventory-service`: `GET /api/products` requires `ROLE_admin`; `GET /api/products/{id}` requires `ROLE_user` or `ROLE_admin`.
  - `order-service`: `GET /api/orders` and `GET /api/orders/{id}` require `ROLE_user` or `ROLE_admin`.
- `order-service` uses OpenFeign (`InventoryRestClient`). `FeignInterceptor` forwards the current `Authorization: Bearer <token>`, so inventory applies the same user/role checks for direct and service-to-service calls.

## Services and accounts

| Component | URL / Port | Notes |
|---|---|---|
| Keycloak | `http://localhost:8080` | Realm `glsid-realm` (auto-imported) |
| inventory-service | `http://localhost:8087` | Product API (H2) |
| order-service | `http://localhost:8088` | Order API + Feign relay (H2) |
| frontend | `http://localhost:4200` | Angular SPA |

| Username | Password | Roles | Expected access |
|---|---|---|---|
| `user1` | `1234` | `user` | Orders allowed, Products denied (`403`) |
| `user2` | `1234` | `user`, `admin` | Orders and Products allowed |

Keycloak admin console: `http://localhost:8080` (`admin` / `admin`).

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 20+ and npm
- Docker Desktop

## Run the system

### 1. Start Keycloak
```bash
docker compose up -d
```
Wait until this URL returns JSON:
```bash
curl http://localhost:8080/realms/glsid-realm/.well-known/openid-configuration
```

### 2. Start inventory-service
```bash
cd inventory-service
mvn spring-boot:run
```

### 3. Start order-service
```bash
cd order-service
mvn spring-boot:run
```

### 4. Start frontend
```bash
cd frontend
npm install
npm start
```

## GUI walkthrough

### Keycloak (admin)
1. Open `http://localhost:8080` and sign in with `admin` / `admin`.
2. Switch realm to `glsid-realm`.
3. Check:
   - **Realm roles**: `user`, `admin`
   - **Users**: `user1` (`user`), `user2` (`user`, `admin`)
   - **Clients**: `ecom-client-angular` (public), `ecom-service-client` (confidential)

### Angular app (end users)
1. Open `http://localhost:4200` and click **Login**.
2. Sign in as `user2` / `1234`:
   - Navbar shows `user2` and roles `user`, `admin`.
   - **Products** page is visible and loads `P01`–`P04`.
   - **Orders** page loads orders.
3. Log out, then sign in as `user1` / `1234`:
   - Navbar shows `user1` and role `user`.
   - **Products** menu is hidden (admin only). If `/products` is opened manually, access is blocked.
   - **Orders** page loads orders; opening an order shows product details enriched via the Feign JWT relay.

## Optional CLI verification (curl)

Get tokens:

```bash
curl -X POST "http://localhost:8080/realms/glsid-realm/protocol/openid-connect/token" -H "Content-Type: application/x-www-form-urlencoded" -d "grant_type=password&client_id=ecom-client-angular&username=user1&password=1234"

curl -X POST "http://localhost:8080/realms/glsid-realm/protocol/openid-connect/token" -H "Content-Type: application/x-www-form-urlencoded" -d "grant_type=password&client_id=ecom-client-angular&username=user2&password=1234"
```

Call APIs (replace `<TOKEN_USER1>` / `<TOKEN_USER2>`):

```bash
# No token -> 401 Unauthorized
curl -i http://localhost:8087/api/products

# user1 -> 403 Forbidden (products requires admin)
curl -i http://localhost:8087/api/products -H "Authorization: Bearer <TOKEN_USER1>"

# user2 -> 200 OK
curl -i http://localhost:8087/api/products -H "Authorization: Bearer <TOKEN_USER2>"

# user1 -> 200 OK (orders include enriched product details)
curl -i http://localhost:8088/api/orders -H "Authorization: Bearer <TOKEN_USER1>"

# user2 -> 200 OK
curl -i http://localhost:8088/api/orders -H "Authorization: Bearer <TOKEN_USER2>"
```

## Build and test

```bash
cd inventory-service
mvn clean test

cd ../order-service
mvn clean test

cd ../frontend
npm install
npm run build
```

## Stop

```bash
docker compose down
```

Stop Spring Boot and Angular with `Ctrl+C`.
