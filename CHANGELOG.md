# Changelog

All notable changes follow Semantic Versioning and this file follows the principles of Keep a Changelog.

## [Unreleased]

### Added

- Feature-first Spring Boot modular monolith foundation.
- PostgreSQL schema and Flyway migration.
- JWT login, BCrypt password hashes and ADMIN/OPERATOR authorization.
- User, customer, product and order operations under `/api/v1`.
- Server-calculated order totals, historical item pricing and terminal state rules.
- Consistent errors and `X-Correlation-ID` propagation.
- Swagger/OpenAPI, Docker Compose, HTTP examples and architecture documentation.
- Sixteen automated tests for domain, validation, authentication, authorization and HTTP behavior.
- Flyway V2 constraints for maximum product price, quantity, subtotal and order total.
- Eight boundary and security regression tests, bringing the source inventory to 24 test methods.

### Fixed

- Prevented product, subtotal and order-total values from overflowing `NUMERIC(19,2)`.
- Made `/v3/api-docs.yaml` public alongside JSON OpenAPI and Swagger UI.
- Removed the implicit `local` default profile and isolated local ADMIN configuration.
- Added diagnostic logging for unexpected exceptions without exposing details in HTTP responses.
- Corrected the README baseline test count from 15 to 16 and documented the remediation test additions.

### Documented

- Deferred the possible paginated-order N+1 optimization until it can be measured after the MVP.

### Verification pending

- Docker image build and Compose startup.
- PostgreSQL-backed end-to-end smoke test.
