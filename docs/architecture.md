# Architecture

## Context

Cham Orders API is an independently executable case study within ChamTech, Deivid Vanegas's personal backend and integration engineering lab. It is a modular monolith because the MVP has one cohesive transactional domain and no independently scalable capabilities that justify microservices.

## Modules

| Module | Responsibility | Direct dependencies |
| --- | --- | --- |
| `auth` | Login, JWT issuance/validation and Spring Security configuration. | `user`, `shared` |
| `user` | Application operators, roles, BCrypt hashes and local-only ADMIN initialization. | `shared` |
| `customer` | Customer lifecycle and paginated queries. | `shared` |
| `product` | Product catalog, monetary price and activation state. | `shared` |
| `order` | Order transaction, item snapshots, totals, filters and state transitions. | `user`, `customer`, `product`, `shared` |
| `shared` | Error contract, pagination, correlation and OpenAPI metadata. | None of the business modules |

DTOs remain in each module's `api` package. JPA entities remain in `persistence`; they are never used as HTTP request or response types. Application services own orchestration and transaction boundaries.

## Runtime path

1. `CorrelationIdFilter` validates or creates `X-Correlation-ID` and places it in the response and MDC.
2. `JwtAuthenticationFilter` validates a Bearer token and loads an active application user.
3. Spring Security and method authorization enforce the endpoint/role policy.
4. A controller validates and maps the HTTP input.
5. An application service applies business rules inside a transaction when state changes.
6. Spring Data JPA persists or reads PostgreSQL data.
7. Flyway is the only component allowed to create or change the schema.

## Critical order transaction

`OrderService.create` performs the entire write as one transaction:

1. Reject an empty order or more than 100 lines defensively, even though the API DTO is also validated.
2. Load and verify the active customer.
3. Resolve the active authenticated user.
4. Resolve every requested product and reject unknown or inactive products.
5. Copy SKU, name and current `BigDecimal` price into each `OrderItem`.
6. Enforce price `≤ 999999999999.99`, quantity `≤ 1000`, subtotal and aggregate monetary limits before persistence.
7. Calculate each subtotal and the complete total on the server.
8. Persist the order and all items with one aggregate cascade.

The client cannot send a total because `CreateOrderRequest` has no such field.

## State model

An order begins as `PENDING`. Only these transitions are valid:

- `PENDING → CONFIRMED`
- `PENDING → CANCELLED`

`CONFIRMED` and `CANCELLED` are terminal in the MVP. The service checks the transition before mutating the entity and returns a 422 domain error for invalid transitions.

## Security model

| Capability | ADMIN | OPERATOR |
| --- | --- | --- |
| Manage users | Yes | No |
| Manage customers | Yes | Yes |
| Consult products | Yes | Yes |
| Create/update/deactivate products | Yes | No |
| Create/consult orders | Yes | Yes |
| Change order state | Yes | Yes |

There is no public registration. Passwords are BCrypt hashes. JWT secrets are supplied only through `JWT_SECRET`; a missing or weak value prevents a usable application startup. The `local` profile may create one synthetic ADMIN using environment-provided credentials.

## Persistence

The initial migration creates:

- `app_users`
- `customers`
- `products`
- `customer_orders`
- `order_items`

Foreign keys preserve ownership and historical references. V1 check constraints protect role, state and positive monetary values. V2 adds maximum price, quantity, subtotal and total constraints as defense in depth. The 100-line aggregate limit remains an application/domain invariant because it spans rows. Indexes support customer, state and recency queries.

## Error boundary

All controlled errors contain `code`, `message`, `timestamp`, `path`, `correlationId` and `fieldErrors`. Authentication/authorization failures use the same representation whether they occur in the security filter chain or method authorization. Unexpected errors expose a neutral message only and are logged internally with correlation ID, path and complete exception; headers and bodies are not logged by the handler.

## Deferred decisions

Testcontainers, optimistic locking, full audit history, token revocation, metrics and external deployment are V1 concerns. The possible N+1 behavior in paginated order mapping is a documented future optimization that requires measurement and was intentionally left unchanged for MVP safety. Kafka, Redis, Kubernetes, payments, inventory and messaging are explicitly outside the project scope.
