# OAuth2 / OIDC Secured E-Commerce Microservices (Keycloak)

## Domain context
This project models a small e-commerce domain split into two independently deployable services. `inventory-service` owns the product catalog (identifier, name, unit price, available quantity). `order-service` owns customer orders, each composed of order lines (`ProductItem`) that reference products by identifier, quantity, and captured unit price. A browser-based Angular client consumes both services on behalf of authenticated users.

The domain is intentionally distributed: orders do not duplicate the full product record, they reference products owned by the inventory service. This reflects a common microservice boundary where one service is the source of truth for catalog data and another is the source of truth for orders.

## Problem addressed
In a distributed setup, protecting each service with isolated credentials or trusting internal network calls is insufficient. The system must answer three concrete questions consistently across components: who is the caller, what roles the caller holds, and how a downstream service can trust that identity when it is called indirectly by another service.

Without a centralized identity provider, each service would need its own authentication logic and user store, leading to duplicated security code and inconsistent authorization decisions. Without token propagation, `order-service` could not safely call `inventory-service` on behalf of the original user, and would either have to expose inventory data without user context or use a brittle shared secret.

## How the architecture resolves it
Keycloak acts as the centralized OAuth2 / OpenID Connect identity provider (`glsid-realm`). The Angular SPA (`ecom-client-angular`, public client) authenticates users with the Authorization Code flow (+ PKCE, SSO check) and receives signed JWT access tokens containing `realm_access.roles`.

Both Spring Boot services are configured as stateless OAuth2 Resource Servers. They validate JWT signatures against Keycloak's JWK Set (`http://localhost:8080/realms/glsid-realm/protocol/openid-connect/certs`), extract roles with a custom `JwtAuthConverter` that maps `realm_access.roles` to Spring Security authorities prefixed with `ROLE_`, and enforce access with method security:

- `inventory-service`: `GET /api/products` requires `ROLE_admin`; `GET /api/products/{id}` requires `ROLE_user` or `ROLE_admin`.
- `order-service`: `GET /api/orders` and `GET /api/orders/{id}` require `ROLE_user` or `ROLE_admin`.

For service-to-service calls, `order-service` uses an OpenFeign client (`InventoryRestClient`) to fetch product details for each order line. A `FeignInterceptor` reads the current `JwtAuthenticationToken` from the Spring `SecurityContextHolder` and forwards the original `Authorization: Bearer <token>` header. This token relay preserves the end-user identity and roles end-to-end, so `inventory-service` applies the same authorization rules regardless of whether the caller is the browser or `order-service`.

The data flow is:

```text
Angular SPA (:4200, keycloak-angular)
   |-- OIDC login / SSO ------------------> Keycloak (:8080, realm: glsid-realm)
   |-- GET /api/products + Bearer JWT ---> inventory-service (:8087, H2)
   '-- GET /api/orders   + Bearer JWT ---> order-service (:8088, H2)
                                                 |
                                                 | Feign + Bearer JWT relay
                                                 v
                                            inventory-service (:8087, /api/products/{id})
```

## Project structure
```text
oauth2-oidc-keycloak-microservices/
|-- docker-compose.yml                          # Keycloak 24.0.5 (start-dev, realm import)
|-- keycloak/
|   `-- glsid-realm.json                         # Realm, roles, users, clients
|-- inventory-service/                          # Spring Boot 3 / Java 21, port 8087
|   |-- pom.xml
|   `-- src/main/java/io/github/hichambenhsine/inventory/
|       |-- InventoryServiceApplication.java    # Bootstraps H2 product data
|       |-- entities/Product.java
|       |-- repo/ProductRepository.java
|       |-- security/JwtAuthConverter.java      # realm_access.roles -> ROLE_*
|       |-- security/SecurityConfig.java        # Stateless JWT resource server + CORS
|       `-- web/ProductController.java          # /api/products endpoints
|-- order-service/                              # Spring Boot 3 / Java 21, port 8088
|   |-- pom.xml
|   `-- src/main/java/io/github/hichambenhsine/order/
|       |-- OrderServiceApplication.java        # Bootstraps H2 order data, @EnableFeignClients
|       |-- entities/Order.java                 # @Table("orders"), EAGER items
|       |-- entities/ProductItem.java           # @Transient Product, WRITE_ONLY order
|       |-- entities/OrderState.java
|       |-- model/Product.java                  # Feign projection of inventory product
|       |-- repo/OrderRepository.java
|       |-- repo/ProductItemRepository.java
|       |-- clients/InventoryRestClient.java    # OpenFeign client
|       |-- security/FeignInterceptor.java      # Relays Bearer JWT to inventory-service
|       |-- security/JwtAuthConverter.java
|       |-- security/SecurityConfig.java
|       `-- web/OrderRestController.java        # /api/orders endpoints + enrichment
|-- frontend/                                   # Angular 18 (NgModule) + Bootstrap, port 4200
|   `-- src/app/
|       |-- guards/auth.guard.ts                # KeycloakAuthGuard + route role check
|       |-- models/                              # Product, Order, ProductItem interfaces
|       |-- services/                           # InventoryService, OrderService (HttpClient)
|       `-- components/                         # products, orders, order-details
|-- docs/
|   |-- class-diagram.mmd                       # Mermaid class diagram
|   `-- screenshots/                            # Place captured screenshots here
`-- README.md
```

## UML class diagram
The class diagram source is available at [`docs/class-diagram.mmd`](docs/class-diagram.mmd).

```mermaid
classDiagram
    direction LR

    class Product {
      +String id
      +String name
      +double price
      +int quantity
    }

    class ProductRepository {
      <<interface>>
      +findAll() List~Product~
      +findById(id) Optional~Product~
    }

    class ProductController {
      +getProducts() List~Product~
      +getProductById(id) Product
    }

    class Order {
      +String id
      +LocalDate date
      +OrderState state
    }

    class OrderState {
      <<enumeration>>
      PENDING
      CONFIRMED
      CANCELED
    }

    class ProductItem {
      +String id
      +String productId
      +int quantity
      +double unitPrice
    }

    class OrderRestController {
      +getOrders() List~Order~
      +getOrderById(id) Order
    }

    class InventoryRestClient {
      <<interface>>
      +getProductById(id) Product
    }

    class JwtAuthConverter {
      +convert(jwt) AbstractAuthenticationToken
    }

    class SecurityConfig {
      +securityFilterChain(http) SecurityFilterChain
      +corsConfigurationSource() CorsConfigurationSource
    }

    class FeignInterceptor {
      +apply(template) void
    }

    ProductRepository --> Product : manages
    ProductController --> ProductRepository : uses
    ProductController ..> JwtAuthConverter : secured by

    Order "1" *-- "many" ProductItem : contains
    Order --> OrderState : state
    ProductItem --> Product : transient product
    OrderRestController --> Order : returns
    OrderRestController --> InventoryRestClient : enriches products
    InventoryRestClient ..> Product : fetches
    OrderRestController ..> JwtAuthConverter : secured by
    FeignInterceptor ..> InventoryRestClient : adds Bearer JWT
```

## Keycloak provisioning
The realm is imported automatically on first start by the Keycloak container.

- Realm: `glsid-realm`
- Realm roles: `user`, `admin`
- Users (password `1234`, non-temporary):
  - `user1` / `user1@gmail.com` -> role `user`
  - `user2` / `user2@gmail.com` -> roles `user`, `admin`
- Clients:
  - `ecom-client-angular` (public, Authorization Code + Direct Access Grants, redirect `http://localhost:4200/*`, web origin `http://localhost:4200`)
  - `ecom-service-client` (confidential, service account enabled, secret `ecom-secret`)

## Prerequisites
- Java 21
- Maven 3.9+
- Node.js 20+ and npm
- Docker Desktop (for Keycloak)

## Build and test
Run backend unit tests (no Keycloak required):

```bash
cd inventory-service
mvn clean test

cd ../order-service
mvn clean test
```

Build the Angular frontend:

```bash
cd frontend
npm install
npm run build
```

## Run the full system

### 1. Start Keycloak
From the repository root:

```bash
docker compose up -d
```

Wait until the realm endpoint responds:

```bash
curl http://localhost:8080/realms/glsid-realm/.well-known/openid-configuration
```

Keycloak admin console: `http://localhost:8080` (admin / admin).

### 2. Start inventory-service (port 8087)
```bash
cd inventory-service
mvn spring-boot:run
```

### 3. Start order-service (port 8088)
```bash
cd order-service
mvn spring-boot:run
```

### 4. Start the Angular frontend (port 4200)
```bash
cd frontend
npm install
npm start
```

Open `http://localhost:4200`.

## OAuth2 / OIDC verification with curl

### Obtain an access token (password grant, user1)
```bash
curl -X POST "http://localhost:8080/realms/glsid-realm/protocol/openid-connect/token" ^
  -H "Content-Type: application/x-www-form-urlencoded" ^
  -d "grant_type=password" ^
  -d "client_id=ecom-client-angular" ^
  -d "username=user1" ^
  -d "password=1234"
```

### Obtain an access token (password grant, user2)
```bash
curl -X POST "http://localhost:8080/realms/glsid-realm/protocol/openid-connect/token" ^
  -H "Content-Type: application/x-www-form-urlencoded" ^
  -d "grant_type=password" ^
  -d "client_id=ecom-client-angular" ^
  -d "username=user2" ^
  -d "password=1234"
```

### Refresh an access token
```bash
curl -X POST "http://localhost:8080/realms/glsid-realm/protocol/openid-connect/token" ^
  -H "Content-Type: application/x-www-form-urlencoded" ^
  -d "grant_type=refresh_token" ^
  -d "client_id=ecom-client-angular" ^
  -d "refresh_token=<REFRESH_TOKEN>"
```

### Client credentials grant (service client)
```bash
curl -X POST "http://localhost:8080/realms/glsid-realm/protocol/openid-connect/token" ^
  -H "Content-Type: application/x-www-form-urlencoded" ^
  -d "grant_type=client_credentials" ^
  -d "client_id=ecom-service-client" ^
  -d "client_secret=ecom-secret"
```

### Call secured APIs
Replace `<TOKEN_USER1>` and `<TOKEN_USER2>` with the `access_token` values.

```bash
# Without token -> 401 Unauthorized
curl -i http://localhost:8087/api/products

# user1 token -> 403 Forbidden (products list requires admin)
curl -i http://localhost:8087/api/products ^
  -H "Authorization: Bearer <TOKEN_USER1>"

# user2 token -> 200 OK (admin)
curl -i http://localhost:8087/api/products ^
  -H "Authorization: Bearer <TOKEN_USER2>"

# user1 token -> 200 OK (orders list, includes enriched product details via Feign JWT relay)
curl -i http://localhost:8088/api/orders ^
  -H "Authorization: Bearer <TOKEN_USER1>"

# user2 token -> 200 OK
curl -i http://localhost:8088/api/orders ^
  -H "Authorization: Bearer <TOKEN_USER2>"
```

## Screenshots
Place captured screenshots in `docs/screenshots/` and reference them below.

| Scenario | Screenshot |
|---|---|
| Keycloak realm / clients / users | `docs/screenshots/keycloak-realm.png` |
| Angular login (Keycloak) | `docs/screenshots/login.png` |
| Products page (user2 / admin) | `docs/screenshots/products-admin.png` |
| Orders page (user1) | `docs/screenshots/orders-user1.png` |
| Order details with enriched products | `docs/screenshots/order-details.png` |
| 403 Forbidden (user1 on products) | `docs/screenshots/forbidden-user1-products.png` |

## Notes
- Both resource servers are stateless (`SessionCreationPolicy.STATELESS`) and use JWT validation only; no server-side session is created.
- CORS is restricted to `http://localhost:4200` for the Angular development server.
- H2 consoles are enabled for local inspection (`/h2-console`) and permitted by the security filter chain.
- The Angular interceptor attaches bearer tokens only to requests targeting `http://localhost:8087` and `http://localhost:8088`.

