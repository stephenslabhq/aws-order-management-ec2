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

### Verification pending

- Docker image build and Compose startup.
- PostgreSQL-backed end-to-end smoke test.
