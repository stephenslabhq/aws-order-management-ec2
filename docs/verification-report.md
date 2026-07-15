# Verification report

**Date:** 13 July 2026  
**Branch:** `main` (local working tree, no remote push)  
**Recommended state:** **In progress**

## Outcome

The Cham Orders API MVP implementation is present and produces an executable Spring Boot JAR. The Java build and 16 automated tests pass with Java 21. Compose syntax, YAML documents, secrets patterns and confidentiality constraints were checked.

The project is not a Release Candidate because Docker Engine is unavailable in this workspace. The API/PostgreSQL containers, Flyway startup, runtime OpenAPI endpoint and complete HTTP smoke flow therefore remain unverified.

## Repository structure

```text
cham-orders-api/
├── .github/workflows/ci.yml
├── .mvn/wrapper/maven-wrapper.properties
├── diagrams/
│   ├── architecture.mmd
│   └── architecture.svg
├── docs/
│   ├── architecture.md
│   ├── openapi.yaml
│   └── verification-report.md
├── http/requests.http
├── src/
│   ├── main/
│   │   ├── java/com/chamtech/orders/
│   │   │   ├── auth/
│   │   │   ├── customer/
│   │   │   ├── order/
│   │   │   ├── product/
│   │   │   ├── shared/
│   │   │   └── user/
│   │   └── resources/
│   │       ├── db/migration/V1__create_cham_orders_schema.sql
│   │       └── application.yml
│   └── test/
│       ├── java/com/chamtech/orders/
│       └── resources/application-test.yml
├── .dockerignore
├── .env.example
├── .gitignore
├── CHANGELOG.md
├── compose.yaml
├── Dockerfile
├── LICENSE
├── mvnw
├── mvnw.cmd
├── pom.xml
├── README.md
└── SECURITY.md
```

## Completed functionality

- Java 21 / Spring Boot 3.5.16 feature-first modular monolith.
- Flyway-owned PostgreSQL schema for users, customers, products, orders and order items.
- JWT access login, BCrypt password hashes and local synthetic ADMIN initializer.
- `ADMIN` and `OPERATOR` permissions, including negative authorization responses.
- User creation/list/deactivation.
- Customer create/get/page/update/deactivation.
- Product create/get/page/update/deactivation.
- Multi-product order create/get/page/filter/status transition.
- Server-only `BigDecimal` totals and historical product/price snapshots.
- Rejection of client-supplied totals, empty orders and inactive/missing products.
- Consistent API errors and `X-Correlation-ID` generation/propagation.
- OpenAPI configuration, versioned snapshot and Swagger UI path.
- Dockerfile, Compose stack and reproducible HTTP flow.
- README, architecture, editable/rendered diagram, security policy, changelog and MIT license.
- GitHub Actions workflow that runs the verified Maven test build.

## Commands and actual results

| Command/check | Actual result |
| --- | --- |
| System `java -version` | Java 17.0.19; insufficient for this project. |
| System `mvn -version` | Maven was not installed. |
| System `docker --version` | Docker CLI/Engine was not installed/available. |
| Local Temurin `java -version` | Java 21.0.11 LTS installed under ignored `.tools/`. |
| Local Maven `mvn -version` | Maven 3.9.11 installed under ignored `.tools/`. |
| `./mvnw … compile` | `BUILD SUCCESS`; sources compiled with `release 21`. |
| `./mvnw … clean test` | Success: 16 tests, 0 failures, 0 errors, 0 skipped. |
| `./mvnw … clean package` | Success; executable `cham-orders-api-0.1.0-SNAPSHOT.jar` produced. |
| Compose v2.38.2 `config --quiet` | Success with synthetic environment values. |
| Compose v2.38.2 `build` | Failed before build: access to `/var/run/docker.sock` is not permitted. |
| Compose `up -d` | Not run because Docker Engine is unavailable. |
| PostgreSQL HTTP smoke flow | Not run because the stack cannot start. |
| YAML parsing | `compose.yaml`, application config, OpenAPI and CI workflow parsed successfully. |
| Sensitive-pattern scan | No private-key, common cloud-token or common VCS-token pattern found. |
| Client/confidentiality scan | No Uniandes, Universidad de los Andes, Banner, CloudHub, Monitorías or PhiDimensions identifier found. |
| Scope scan | No Lombok, Kafka, Redis or Kubernetes implementation dependency found. |
| Monetary type scan | No `double` or `float` declaration found in main Java source. |

The Maven commands used an ignored workspace-only settings file to redirect the read-only global Maven cache and trust the workspace proxy. A normal clone uses the documented commands without this local settings file.

## Test inventory

| Area | Tests | Result |
| --- | ---: | --- |
| HTTP/security/correlation | 6 | Passed |
| Authentication service | 2 | Passed |
| Order application rules | 5 | Passed |
| Order monetary domain | 1 | Passed |
| Request validation | 2 | Passed |
| **Total** | **16** | **Passed** |

## Acceptance matrix

| Criterion | Status | Evidence / remaining work |
| --- | --- | --- |
| Java 21 clean build | Cumplido | Wrapper build and executable JAR succeeded. |
| Critical automated tests pass | Cumplido | 16/16 passing. |
| No secrets or real client data | Cumplido | Placeholder configuration and scans completed. |
| Feature-first modular monolith | Cumplido | Modules under `auth`, `user`, `customer`, `product`, `order`, `shared`. |
| Authentication implementation | Cumplido | Valid/invalid login tests and JWT/BCrypt implementation. |
| Authorization by role | Cumplido | Allowed, denied and unauthenticated MockMvc tests. |
| Customer operations implemented | Cumplido | Controller/service/repository and validation present. |
| Product operations implemented | Cumplido | Controller/service/repository and role policy present. |
| Multi-item order and server total | Cumplido | Domain/application/HTTP tests pass; client total is rejected. |
| Valid/invalid state transition | Cumplido | Terminal transition test passes. |
| Pagination and status/customer filters | Cumplido | API and repository query implemented; database execution pending. |
| Consistent error/correlation contract | Cumplido | MockMvc coverage for 400/401/403 and correlation propagation. |
| Flyway/JPA persistence | No verificado | Schema and mappings compile; real PostgreSQL startup was unavailable. |
| OpenAPI/Swagger runtime | No verificado | Configuration and snapshot exist; live endpoint could not start. |
| Docker Compose syntax | Cumplido | Official Compose v2.38.2 config check passed. |
| Docker image build | No verificado | Docker daemon socket is inaccessible. |
| API + PostgreSQL startup | No verificado | Docker daemon is unavailable. |
| End-to-end smoke flow | No verificado | Requires running API and PostgreSQL. |
| Clone-clean reproducibility | No verificado | README is complete, but a separate clean-clone Docker run was impossible. |
| Stable release/tag | No cumplido | No commit, tag, release or remote push was created. |

## Reviewed sensitive areas

- No `.env` runtime file exists in the repository.
- `.env.example` contains placeholders only.
- The test JWT value is explicitly test-only and cannot configure the normal application.
- Passwords are encoded before persistence.
- JWTs, passwords and secrets are not logged.
- Error responses do not expose stack traces, SQL or internal exception messages.
- Only synthetic `.test` identities and generic portfolio data are used.

## Important technical decisions

- Modular monolith instead of microservices.
- DTO records separated from JPA entities.
- Flyway as the only schema owner and Hibernate `validate` mode.
- Stateless JWT access token without refresh token.
- Explicit deactivation rather than generic soft delete.
- `OrderItem` snapshots SKU, name and price at order creation.
- Transactions around order creation and state change.
- H2 was not used; unavailable PostgreSQL verification is reported honestly.

## Blocking item and strictly necessary next step

Run the following on a host with Docker Engine and Docker Compose v2:

```bash
cp .env.example .env
# Replace every placeholder in .env.
docker compose config
docker compose build
docker compose up -d
docker compose ps
```

Then execute [../http/requests.http](../http/requests.http) in order and record the real responses. If startup, Flyway, Swagger and every smoke step pass, validate from a clean clone, commit the repository and evaluate `Release candidate`. A public `Released` state still requires a stable `main`, changelog update and tagged public release.

