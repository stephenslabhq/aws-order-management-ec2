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
- Final routing/content-negotiation, OpenAPI YAML and sensitive-configuration regression tests, bringing the executed suite to 38 cases.
- Reproducible `scripts/smoke-test.sh` with non-zero failure status and no credential/token output.

### Fixed

- Prevented product, subtotal and order-total values from overflowing `NUMERIC(19,2)`.
- Made `/v3/api-docs.yaml` public alongside JSON OpenAPI and Swagger UI.
- Removed the implicit `local` default profile and isolated local ADMIN configuration.
- Added diagnostic logging for unexpected exceptions without exposing details in HTTP responses.
- Corrected the README baseline test count from 15 to 16 and documented the remediation test additions.
- Mapped unknown routes, unsupported methods and unsupported request media types to `404`, `405` and `415` with the shared `ApiError` contract.
- Replaced the permissive OpenAPI YAML security assertion with a real SpringDoc endpoint test requiring HTTP 200, YAML media type and parsed non-empty content.
- Added fail-fast rejection for empty, blank, public-placeholder and short sensitive configuration without logging values.

### Documented

- Deferred the possible paginated-order N+1 optimization until it can be measured after the MVP.

### Verification

- Java 21 clean test and clean package pass with 38 tests.
- The final changed Docker image started successfully with PostgreSQL 17.10 healthy.
- Flyway V1 and V2 were validated and applied successfully.
- Runtime OpenAPI JSON and YAML returned HTTP 200, and Swagger UI was accessible.
- `scripts/smoke-test.sh` completed with `ALL SMOKE CHECKS PASSED`, including `404 ROUTE_NOT_FOUND`, `405 METHOD_NOT_ALLOWED` and `415 UNSUPPORTED_MEDIA_TYPE`.
