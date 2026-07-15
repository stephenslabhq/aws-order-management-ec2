# Cham Orders API

Cham Orders API is a transactional backend case study from **ChamTech — Backend & Integration Engineering Lab**, the personal engineering lab of Deivid Vanegas. It demonstrates a reproducible order-management API built with Java, Spring Boot, PostgreSQL, Flyway, JWT and role-based authorization.

ChamTech is not a company or a commercial product. All names, identifiers and data in this repository are synthetic. No client code, credentials, datasets or proprietary schemas are reproduced.

## Project status

**Release candidate — final hardening verified locally.** The final Windows verification ran with Java 21, Maven Wrapper, 38 passing tests, a successful clean package, Docker Desktop, PostgreSQL 17.10, Flyway V1/V2, OpenAPI JSON/YAML returning 200, Swagger UI and the complete release-candidate smoke test. Runtime checks confirmed `404 ROUTE_NOT_FOUND`, `405 METHOD_NOT_ALLOWED` and `415 UNSUPPORTED_MEDIA_TYPE`. This version is not yet a published release.

## What the MVP implements

- Access-token authentication with JWT and BCrypt password hashes.
- `ADMIN` and `OPERATOR` authorization rules.
- Explicit activation state for users, customers and products.
- Customer and product management with paginated queries.
- Orders containing multiple products.
- Historical unit-price, product-name and SKU snapshots in every order item.
- Server-side totals using `BigDecimal`.
- Explicit limits of `999999999999.99` per product, `1000` units per line and `100` lines per order.
- `PENDING → CONFIRMED` and `PENDING → CANCELLED` transitions.
- Terminal `CONFIRMED` and `CANCELLED` states.
- Consistent errors and propagated/generated `X-Correlation-ID` values.
- PostgreSQL schema management exclusively through Flyway.
- OpenAPI JSON/YAML and Swagger UI from the running application.
- Docker Compose for the API and PostgreSQL.
- Unit, validation, authentication, authorization and MockMvc tests.

The MVP deliberately excludes inventory, payments, invoicing, shipping, public registration, password recovery, refresh tokens, order deletion, caching, messaging and external events.

## Technology

| Area | Choice |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 3.5.16 |
| Build | Maven 3.9.11 through Maven Wrapper |
| API | Spring Web, Bean Validation |
| Persistence | Spring Data JPA, PostgreSQL, Flyway |
| Security | Spring Security, BCrypt, JJWT 0.13.0 |
| Contract | springdoc-openapi 2.8.17, Swagger UI |
| Tests | JUnit 5, Mockito, Spring Security Test, MockMvc |

## Architecture

The application is a feature-first modular monolith. Each functional module owns its API, application logic, domain concepts and persistence types where needed.

```text
src/main/java/com/chamtech/orders/
├── auth/       # Login, JWT and security configuration
├── user/       # Application users and roles
├── customer/   # Owners of orders
├── product/    # Sellable product catalog
├── order/      # Orders, items, totals and status rules
└── shared/     # Errors, pagination, correlation and OpenAPI configuration
```

The request path is:

```text
HTTP Controller → Application Service → JPA Repository → PostgreSQL
```

See [docs/architecture.md](docs/architecture.md), [diagrams/architecture.mmd](diagrams/architecture.mmd) and [diagrams/architecture.svg](diagrams/architecture.svg).

## Requirements

For the recommended container workflow:

- Docker Engine with Docker Compose v2.
- Git.

For running the API directly:

- Java 21.
- PostgreSQL 17 or a compatible supported PostgreSQL version.
- Maven is not required globally; the repository includes Maven Wrapper.

## Configuration

Copy the template and replace every placeholder:

```bash
cp .env.example .env
```

| Variable | Required | Purpose |
| --- | --- | --- |
| `DB_NAME` | Compose | PostgreSQL database name. |
| `DB_USERNAME` | Yes | PostgreSQL user. |
| `DB_PASSWORD` | Yes | PostgreSQL password. |
| `DB_URL` | Direct run | JDBC URL; defaults to `jdbc:postgresql://localhost:5432/cham_orders`. |
| `JWT_SECRET` | Yes | HMAC secret with at least 32 unpredictable characters. |
| `JWT_EXPIRATION_SECONDS` | No | Access-token lifetime; defaults to `3600`. |
| `LOCAL_ADMIN_USERNAME` | Local profile | Synthetic ADMIN username; defaults to `admin`. |
| `LOCAL_ADMIN_PASSWORD` | Local profile | Synthetic local-only password. |
| `LOCAL_OPERATOR_PASSWORD` | HTTP smoke file | Synthetic OPERATOR password used only by `http/requests.http`. |
| `SERVER_PORT` | No | Host/API port; defaults to `8080`. |

`JWT_SECRET`, `DB_PASSWORD`, `LOCAL_ADMIN_PASSWORD` and `LOCAL_OPERATOR_PASSWORD` have no functional values in the repository. Startup fails before application services are created when a required value is empty, blank, contains `replace-with`, or when the JWT secret is shorter than 32 UTF-8 bytes. Local ADMIN and OPERATOR smoke credentials are validated only when the `local` profile is active. Validation errors name the variable but never include its value. The controlled `test` profile supplies synthetic non-public values. Never commit `.env`.

No Spring profile is active by default. The synthetic ADMIN initializer only exists in the `local` profile, which must be selected explicitly. Docker Compose already sets `SPRING_PROFILES_ACTIVE=local`.

## Run with Docker Compose

After editing `.env`:

```bash
docker compose config
docker compose up --build -d
docker compose ps
```

Follow the application logs without exposing environment values:

```bash
docker compose logs -f api
```

Stop the stack:

```bash
docker compose down
```

To also remove the local PostgreSQL volume and all synthetic data:

```bash
docker compose down -v
```

## Run the API directly

Start PostgreSQL first, then export the required values. Example for Bash:

```bash
export DB_URL='jdbc:postgresql://localhost:5432/cham_orders'
export DB_USERNAME='cham_orders'
export LOCAL_ADMIN_USERNAME='admin'
read -rsp 'DB_PASSWORD: ' DB_PASSWORD; echo; export DB_PASSWORD
read -rsp 'JWT_SECRET (at least 32 UTF-8 bytes): ' JWT_SECRET; echo; export JWT_SECRET
read -rsp 'LOCAL_ADMIN_PASSWORD: ' LOCAL_ADMIN_PASSWORD; echo; export LOCAL_ADMIN_PASSWORD
read -rsp 'LOCAL_OPERATOR_PASSWORD: ' LOCAL_OPERATOR_PASSWORD; echo; export LOCAL_OPERATOR_PASSWORD
export SPRING_PROFILES_ACTIVE='local'
./mvnw spring-boot:run
```

Flyway creates and validates the schema on startup. Hibernate is configured with `ddl-auto: validate`; it does not create tables.

## Synthetic local account

When the `local` profile is active, the application creates an ADMIN only if `LOCAL_ADMIN_USERNAME` does not already exist. The password comes from `LOCAL_ADMIN_PASSWORD` and is immediately stored as a BCrypt hash.

This account is intentionally limited to local demonstration. Never reuse its credentials or enable this initializer in a public/production environment.

## API documentation

After the API starts:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- OpenAPI YAML: `http://localhost:8080/v3/api-docs.yaml`
- Versioned snapshot: [docs/openapi.yaml](docs/openapi.yaml)

Swagger UI and both runtime OpenAPI representations are public; business endpoints remain authenticated.

All business endpoints use `/api/v1`.

## Main endpoints

| Method | Path | Role | Purpose |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/login` | Public | Obtain an access token. |
| `POST` | `/api/v1/users` | ADMIN | Create an application user. |
| `GET` | `/api/v1/users` | ADMIN | List application users. |
| `PATCH` | `/api/v1/users/{id}/deactivation` | ADMIN | Deactivate a user. |
| `POST` | `/api/v1/customers` | ADMIN, OPERATOR | Create a customer. |
| `GET` | `/api/v1/customers/{id}` | ADMIN, OPERATOR | Get a customer. |
| `GET` | `/api/v1/customers` | ADMIN, OPERATOR | List customers with pagination. |
| `PUT` | `/api/v1/customers/{id}` | ADMIN, OPERATOR | Update a customer. |
| `PATCH` | `/api/v1/customers/{id}/deactivation` | ADMIN, OPERATOR | Deactivate a customer. |
| `POST` | `/api/v1/products` | ADMIN | Create a product. |
| `GET` | `/api/v1/products/{id}` | ADMIN, OPERATOR | Get a product. |
| `GET` | `/api/v1/products` | ADMIN, OPERATOR | List products with pagination. |
| `PUT` | `/api/v1/products/{id}` | ADMIN | Update a product. |
| `PATCH` | `/api/v1/products/{id}/deactivation` | ADMIN | Deactivate a product. |
| `POST` | `/api/v1/orders` | ADMIN, OPERATOR | Create a multi-item order. |
| `GET` | `/api/v1/orders/{id}` | ADMIN, OPERATOR | Get an order. |
| `GET` | `/api/v1/orders` | ADMIN, OPERATOR | Page/filter by status or customer. |
| `PATCH` | `/api/v1/orders/{id}/status` | ADMIN, OPERATOR | Confirm or cancel a pending order. |

## Reproducible HTTP flow

The executable release-candidate smoke test is [scripts/smoke-test.sh](scripts/smoke-test.sh). It requires Bash and `curl`, reads required values from environment variables first and then from `.env`, never prints passwords or complete JWTs, and exits non-zero on the first failed assertion:

```bash
./scripts/smoke-test.sh
```

It covers ADMIN/OPERATOR login and authorization, customer/products/order creation, total `59.85`, correlation propagation, historical snapshots after a product update, confirmation and invalid transition, pagination, monetary limits, and the expected `404`, `405` and `415` client errors.

[http/requests.http](http/requests.http) contains an executable sequence:

1. Login.
2. Create a customer.
3. Create two products.
4. Create an order without sending a total and verify the server total.
5. Get the order.
6. Confirm the order.
7. Attempt an invalid terminal-state transition.
8. Run a paginated filtered query.
9. Verify ADMIN/OPERATOR permissions.
10. Exercise valid and invalid monetary boundaries.
11. Verify `404 ROUTE_NOT_FOUND`, `405 METHOD_NOT_ALLOWED` and `415 UNSUPPORTED_MEDIA_TYPE`.

The file reads `LOCAL_ADMIN_PASSWORD` from `.env`; it does not embed credentials.

## Correlation and errors

Clients may send `X-Correlation-ID`. Safe values are propagated to the response. Missing or malformed values are replaced with a generated UUID.

Error responses have one stable shape:

```json
{
  "code": "PRODUCT_INACTIVE",
  "message": "Product SYN-1 is inactive",
  "timestamp": "2026-07-13T20:00:00Z",
  "path": "/api/v1/orders",
  "correlationId": "chamtech-demo-001",
  "fieldErrors": {}
}
```

Passwords, complete JWTs, secrets, request bodies, authorization headers, SQL details and stack traces are never returned to clients. Unexpected exceptions are logged server-side with the correlation ID, request path and complete exception for internal diagnosis; the handler does not log headers or request bodies.

Expected routing and content-negotiation failures use the same `ApiError` contract:

- Unknown authenticated route: `404 ROUTE_NOT_FOUND`.
- Unsupported method on an existing route: `405 METHOD_NOT_ALLOWED`.
- Unsupported request `Content-Type`: `415 UNSUPPORTED_MEDIA_TYPE`.

These expected client errors are not logged as unexpected exceptions with stack traces.

## Tests

Run the verified suite:

```bash
./mvnw clean test
```

The pre-hardening project was verified with 24 passing tests. The final suite executes 38 test cases: the original coverage remains, the permissive OpenAPI assertion was replaced, and 14 cases now cover exact `404`/`405`/`415` contracts, real SpringDoc YAML generation/parsing, and fail-fast secret validation. The latest execution status is recorded in [docs/verification-report.md](docs/verification-report.md).

The suite covers:

- Exact `BigDecimal` total calculation and price snapshots.
- Rejection of client-supplied order totals.
- Valid order creation.
- Empty-order rejection.
- Unknown and inactive product rejection.
- Invalid terminal-state transition.
- DTO validation.
- Valid and invalid login behavior.
- ADMIN/OPERATOR allowed and denied access.
- Unauthenticated access.
- Critical HTTP order-creation flow with MockMvc.
- Correlation-ID propagation.
- Maximum valid and first invalid product prices.
- Maximum valid and first invalid item quantities and order line counts.
- The theoretical maximum order total in `NUMERIC(19,2)`.
- Real `/v3/api-docs.yaml` response with HTTP 200, OpenAPI YAML media type, non-empty content and parsed `openapi`, `info` and `paths` keys.
- Exact `404 ROUTE_NOT_FOUND`, `405 METHOD_NOT_ALLOWED` and `415 UNSUPPORTED_MEDIA_TYPE` responses with correlation IDs.
- Empty, blank, public-placeholder and short secret rejection plus accepted controlled test/local values.

The tests do not use H2. PostgreSQL/Testcontainers integration tests are intentionally deferred until Docker is available.

## Domain decisions

- `User` is the authenticated application operator; `Customer` owns an order. They are separate entities.
- Money uses `BigDecimal` with database scale 2. `double` and `float` are not used.
- Current product price, name and SKU are copied into `OrderItem` at creation time.
- The server alone calculates subtotals and order totals; create requests contain no total field.
- Orders require at least one item and reject unknown or inactive products.
- Order creation and state changes are transactional.
- Orders are never deleted.
- Users, customers and products are explicitly deactivated; there is no generic soft-delete mechanism.

### Monetary limits

The database uses `NUMERIC(19,2)`, whose largest positive value is `99,999,999,999,999,999.99`. The API and domain enforce:

- Maximum product/unit price: `999,999,999,999.99`.
- Maximum quantity per line: `1,000`.
- Maximum lines per order: `100`.

Therefore, the maximum subtotal is `999,999,999,999.99 × 1,000 = 999,999,999,999,990.00`, and the maximum order total is `999,999,999,999,990.00 × 100 = 99,999,999,999,999,000.00`. That total is `999.99` below the `NUMERIC(19,2)` ceiling. Bean Validation rejects invalid HTTP requests with `400 VALIDATION_ERROR`; defensive domain checks return specific `422` codes before persistence. Flyway V2 adds database constraints for defense in depth.

## Known limitations

- The final changed image and expanded smoke script were verified locally with Docker Desktop, PostgreSQL 17.10 and Flyway V1/V2. Remote CI and public deployment remain outside this Release Candidate verification.
- There is no Testcontainers suite yet.
- No public deployment is included.
- JWT is a local MVP access token without refresh or revocation support.
- Advanced search, audit history, optimistic locking and production observability are outside this MVP.
- The paginated order query can produce N+1 reads while mapping lazy relationships. It is intentionally deferred for measured optimization after the MVP; no query strategy was changed in this remediation.

## Security and disclosure

See [SECURITY.md](SECURITY.md). If a real secret is ever committed, remove it from use immediately and rotate it; deleting it from the latest commit is not sufficient.

## License

Released under the [MIT License](LICENSE).
