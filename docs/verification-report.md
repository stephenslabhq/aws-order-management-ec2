# Audit remediation verification report

**Date:** 14 July 2026
**Input:** `cham-orders-api-source(3).zip`
**Independent audit baseline:** 16 passing tests
**Recommended state:** **In progress**

## Outcome

The six requested findings were addressed in source without adding functional scope or introducing new technologies. Monetary values are bounded at the HTTP, domain and database layers; the public OpenAPI YAML route is allowed; the implicit local profile was removed; unexpected errors are logged internally; documentation and smoke requests were updated; and the possible paginated-order N+1 behavior remains deliberately deferred.

The corrected source contains 24 `@Test` methods: the 16-test audited baseline plus eight regression tests. This workspace could not resolve Maven dependencies from Maven Central, so neither the corrected test suite nor the package build is reported as passing. Docker is not installed, so Compose, PostgreSQL startup and the HTTP smoke flow were not executed. The project therefore remains **In progress**, not `Release candidate` and not `Released`.

## Exact files changed

### Modified

1. `.env.example`
2. `CHANGELOG.md`
3. `README.md`
4. `docs/architecture.md`
5. `docs/openapi.yaml`
6. `docs/verification-report.md`
7. `http/requests.http`
8. `src/main/java/com/chamtech/orders/auth/security/SecurityConfig.java`
9. `src/main/java/com/chamtech/orders/order/api/CreateOrderRequest.java`
10. `src/main/java/com/chamtech/orders/order/api/OrderItemRequest.java`
11. `src/main/java/com/chamtech/orders/order/application/OrderService.java`
12. `src/main/java/com/chamtech/orders/order/persistence/OrderEntity.java`
13. `src/main/java/com/chamtech/orders/order/persistence/OrderItemEntity.java`
14. `src/main/java/com/chamtech/orders/product/api/CreateProductRequest.java`
15. `src/main/java/com/chamtech/orders/product/api/UpdateProductRequest.java`
16. `src/main/java/com/chamtech/orders/product/persistence/ProductEntity.java`
17. `src/main/java/com/chamtech/orders/shared/error/GlobalExceptionHandler.java`
18. `src/main/resources/application.yml`
19. `src/test/java/com/chamtech/orders/api/ApiSecurityAndFlowMvcTest.java`
20. `src/test/java/com/chamtech/orders/order/application/OrderServiceTest.java`
21. `src/test/java/com/chamtech/orders/order/persistence/OrderEntityTest.java`
22. `src/test/java/com/chamtech/orders/validation/RequestValidationTest.java`

### Added

23. `src/main/java/com/chamtech/orders/order/domain/OrderLimits.java`
24. `src/main/java/com/chamtech/orders/shared/domain/MonetaryLimits.java`
25. `src/main/resources/application-local.yml`
26. `src/main/resources/db/migration/V2__add_monetary_limit_constraints.sql`

No files were deleted.

## Corrections

### 1. Monetary overflow prevention

The following limits are now shared by request validation and defensive domain rules:

- Maximum product/unit price: `999999999999.99`.
- Maximum quantity per order line: `1000`.
- Maximum order lines: `100`.

Mathematical proof:

```text
maximum subtotal = 999999999999.99 × 1000
                 = 999999999999990.00

maximum total    = 999999999999990.00 × 100
                 = 99999999999999000.00

NUMERIC(19,2) maximum
                 = 99999999999999999.99

remaining margin = 999.99
```

`CreateProductRequest` and `UpdateProductRequest` now use `@DecimalMax` and 12 integer digits. `CreateOrderRequest` uses `@Size(max = 100)`, while `OrderItemRequest` retains an explicit maximum of 1000 through a shared constant.

Invalid HTTP values are rejected before service/persistence with `400 VALIDATION_ERROR` and a field-specific message. Defensive domain checks produce understandable `422` codes when DTO validation is bypassed:

- `PRODUCT_PRICE_OUT_OF_RANGE`
- `ORDER_ITEM_LIMIT_EXCEEDED`
- `ORDER_ITEM_QUANTITY_OUT_OF_RANGE`
- `ORDER_SUBTOTAL_LIMIT_EXCEEDED`
- `ORDER_TOTAL_LIMIT_EXCEEDED`

Flyway V2 adds maximum-value constraints for product price, order-item quantity, unit price, subtotal and order total. It does not enlarge database precision. The 100-line limit remains an application/domain invariant because it spans multiple rows.

### 2. Public OpenAPI YAML

`SecurityConfig` now explicitly permits `/v3/api-docs.yaml`, matching the existing public `/v3/api-docs` and Swagger UI routes. A regression test verifies that the YAML route is not answered with `401`.

### 3. README test count

The incorrect baseline statement of 15 tests was corrected to the independently verified 16. Because this remediation adds eight regression tests, the current source inventory is documented separately as 24 test methods without claiming that they passed in this workspace.

### 4. Explicit local profile

`spring.profiles.default: local` was removed. Local ADMIN properties moved to `application-local.yml`. `LocalAdminInitializer` remains protected by `@Profile("local")`, and Compose continues to set `SPRING_PROFILES_ACTIVE=local` explicitly.

### 5. Unexpected-exception logging

`GlobalExceptionHandler` now logs the correlation ID, `request.getRequestURI()` path and complete exception at error level. It does not read or log request bodies, passwords, authorization headers, complete JWTs or secrets. The HTTP response remains neutral (`500 INTERNAL_ERROR`) and contains no exception message or stack trace.

### 6. Deferred N+1 optimization

No order query was changed. The possible N+1 behavior while mapping paginated orders is documented in `README.md` and `docs/architecture.md` as a future measured optimization after the MVP.

## Tests added

| Test method | Coverage |
| --- | --- |
| `acceptsMaximumProductPriceQuantityAndOrderLineCount` | Valid HTTP request boundaries. |
| `rejectsProductPricesAboveTheMaximum` | Create/update product DTO invalid price. |
| `rejectsQuantityAndOrderLineCountAboveTheirMaximums` | Invalid quantity and 101 lines. |
| `acceptsTheoreticalMaximumTotalWithinNumeric19Scale2` | Exact maximum total, precision and scale. |
| `rejectsInvalidMonetaryAndOrderBoundariesBeforePersistence` | Domain price, quantity and line-count errors. |
| `rejectsMoreThanOneHundredItemsBeforeRepositoryAccess` | Service rejects before any repository interaction. |
| `rejectsProductPriceAboveMaximumWithSpecificValidationError` | HTTP `400 VALIDATION_ERROR` with `fieldErrors.price`. |
| `permitsYamlOpenApiRouteWithoutAuthentication` | `/v3/api-docs.yaml` is not blocked with `401`. |

## Commands executed and actual results

| Command | Actual result |
| --- | --- |
| `./mvnw --batch-mode clean test` | **Failed before Maven execution.** The wrapper could not create `/root/.m2` because it is read-only. |
| `MAVEN_USER_HOME=/tmp/cham-orders-maven MAVEN_OPTS=-Dmaven.repo.local=/tmp/cham-orders-m2 ./mvnw --batch-mode clean test` | **Failed during project resolution.** DNS could not resolve `repo.maven.apache.org`; no tests ran. |
| `./mvnw --batch-mode clean package` | **Failed before Maven execution.** The wrapper could not create `/root/.m2` because it is read-only. |
| `MAVEN_USER_HOME=/tmp/cham-orders-maven MAVEN_OPTS=-Dmaven.repo.local=/tmp/cham-orders-m2 ./mvnw --batch-mode clean package` | **Failed during project resolution.** DNS could not resolve `repo.maven.apache.org`; no compilation or package build ran. |
| `docker --version` | **Failed:** `docker: command not found`. |
| YAML parsing for application, profile, test, Compose, OpenAPI and CI files | **Passed.** |
| `pom.xml` XML parsing | **Passed.** |
| Decimal boundary calculation | **Passed:** maximum total is `99999999999999000.00`, below `NUMERIC(19,2)`. |
| Static OpenAPI assertions | **Passed:** price maximum, quantity maximum and `maxItems` match source rules. |
| Source inventory scan | **Passed:** 24 `@Test` methods; no `.env`, `target` or `.git`. |
| Default-profile scan | **Passed:** no `spring.profiles.default` or `default: local`. |
| Common private-key/cloud/VCS token pattern scan | **Passed:** no match. |

## Docker and smoke-test result

Docker was not available. Therefore these commands were **not executed**:

```bash
docker compose config
docker compose build
docker compose up -d
docker compose ps
```

The requested smoke flow was also **not executed**: login, customer creation, two product creations, order creation/total verification, order query, confirmation, invalid transition, pagination, role checks and monetary-limit checks all require a running API and PostgreSQL. `http/requests.http` now contains that reproducible sequence for execution on a Docker-capable host.

## Acceptance matrix

| Criterion | Status | Evidence / remaining work |
| --- | --- | --- |
| Maximum price `999999999999.99` in create/update requests | Implemented; runtime not verified | DTO annotations, domain invariant, OpenAPI and tests present. Run Maven suite. |
| Quantity maximum `1000` | Implemented; runtime not verified | DTO/domain/DB constraint and tests present. Run Maven/PostgreSQL flow. |
| Maximum 100 order lines | Implemented; runtime not verified | DTO, service and aggregate checks plus tests present. |
| Maximum total fits `NUMERIC(19,2)` | Statically verified | Exact Decimal calculation and domain test source prove `99999999999999000.00`. |
| Invalid values rejected before PostgreSQL with specific 4xx | Implemented; runtime not verified | `400 VALIDATION_ERROR` at HTTP boundary; specific `422` domain codes. Run MockMvc/runtime tests. |
| Flyway V2 defense-in-depth constraints | Implemented; database not verified | SQL parses by inspection; execute against PostgreSQL 17. |
| Public `/v3/api-docs.yaml` | Implemented; runtime not verified | Explicit permit matcher and regression test source. Run application and request endpoint. |
| README baseline count corrected | Met | Baseline states 16; current source inventory states 24 without false pass claim. |
| No implicit local default profile | Statically verified | Configuration parse and scan passed; Compose explicitly uses `local`. |
| Unexpected exception diagnostic logging | Implemented; runtime not verified | Correlation ID, URI path and throwable are logged; neutral response retained. |
| Sensitive values not logged by handler | Met by code inspection | Handler reads only correlation attribute, URI path and exception; no headers/bodies. |
| N+1 not optimized and documented | Met | No repository/query change; README and architecture list it as future work. |
| `clean test` passes | Not verified | Maven dependency resolution was blocked by DNS. |
| `clean package` passes | Not verified | Maven dependency resolution was blocked by DNS. |
| Docker Compose stack passes | Not verified | Docker CLI/daemon unavailable. |
| Complete HTTP smoke test passes | Not verified | Requires running Compose stack. |
| Clean source ZIP | Prepared | Packaging excludes `.env`, secrets, `target` and `.git`; archive inspection is performed before delivery. |
| Released state | Not met by design | No release/tag/public deployment requested or created. |

## Pending findings and next verification

On a connected machine with Java 21 and Docker Engine, run exactly:

```bash
./mvnw --batch-mode clean test
./mvnw --batch-mode clean package
cp .env.example .env
# Replace every placeholder in .env.
docker compose config
docker compose build
docker compose up -d
docker compose ps
```

Then execute `http/requests.http` in order, confirm Flyway V2 applied, and record the real responses. If all commands and smoke checks pass, the appropriate next state is **Release candidate**. Until then, the recommended and delivered state is **In progress**.
