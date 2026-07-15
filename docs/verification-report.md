# Final hardening verification report

**Date:** 14 July 2026 (America/Bogota)
**Input:** `cham-orders-remediated-verified.zip`
**Pre-hardening automated baseline:** 24 passing tests
**Final automated result:** 38 passing tests
**Recommended state:** **Release candidate**

## Outcome

The requested source hardening is implemented without changing the domain, adding business endpoints or introducing application dependencies. Expected Spring MVC failures now use the shared `ApiError` contract with stable `404`, `405` and `415` codes; SpringDoc YAML is tested through its real registered endpoint; sensitive configuration is rejected before regular singleton/service creation; and an executable release-candidate smoke script is included.

`clean test` and `clean package` both pass with Java 21 and 38 executed tests. The final Windows verification built and started the changed Docker image with PostgreSQL 17.10, confirmed Flyway V1/V2, returned HTTP 200 from the runtime OpenAPI JSON and YAML endpoints, exposed Swagger UI and completed `scripts/smoke-test.sh` with `ALL SMOKE CHECKS PASSED`. Runtime error checks returned `404 ROUTE_NOT_FOUND`, `405 METHOD_NOT_ALLOWED` and `415 UNSUPPORTED_MEDIA_TYPE`. The recommended state is **Release candidate**, not yet `Released`.

## Known evidence from the previous Windows verification

The project supplied for this hardening had already been executed and verified with:

- Java 21.
- Maven Wrapper.
- 24 passing tests before final hardening.
- Docker Desktop.
- PostgreSQL 17.10 healthy.
- Flyway V1 and V2 applied.
- OpenAPI JSON returning HTTP 200.
- OpenAPI YAML returning HTTP 200.
- Swagger UI accessible.
- Principal smoke flow passing: ADMIN login; OPERATOR creation/login; customer; two products; multi-item order; server total `59.85`; correlation propagation; historical name/price snapshots; confirmation; invalid terminal transition; pagination/filtering; role authorization; maximum price; price-over-limit rejection; and quantity `1001` rejection.

This section records supplied prior evidence. It is not presented as a new execution in this workspace.

## Exact files changed

### Modified

1. `CHANGELOG.md`
2. `README.md`
3. `compose.yaml`
4. `docs/openapi.yaml`
5. `docs/verification-report.md`
6. `http/requests.http`
7. `src/main/java/com/chamtech/orders/shared/error/GlobalExceptionHandler.java`
8. `src/main/resources/application-local.yml`
9. `src/main/resources/application.yml`
10. `src/test/java/com/chamtech/orders/api/ApiSecurityAndFlowMvcTest.java`
11. `src/test/resources/application-test.yml`

### Added

12. `scripts/smoke-test.sh`
13. `src/main/java/com/chamtech/orders/shared/config/SensitiveConfigurationValidator.java`
14. `src/test/java/com/chamtech/orders/api/OpenApiYamlMvcTest.java`
15. `src/test/java/com/chamtech/orders/shared/config/SensitiveConfigurationValidatorTest.java`

No project file was deleted. The former permissive YAML assertion was replaced by a stricter real-endpoint test rather than retained alongside it.

## Corrections

### 1. Unknown route

`GlobalExceptionHandler` now handles Spring MVC's actual `NoResourceFoundException` as an expected client error:

- HTTP `404 NOT_FOUND`.
- Stable code `ROUTE_NOT_FOUND`.
- Neutral message with no Java/internal detail.
- Complete `ApiError`: `code`, `message`, `timestamp`, `path`, `correlationId`, `fieldErrors`.
- Propagated `X-Correlation-ID` response header.

The exception no longer reaches the unexpected-error branch and therefore is not logged there with a full stack trace.

### 2. Unsupported HTTP method

`HttpRequestMethodNotSupportedException` now maps to:

- HTTP `405 METHOD_NOT_ALLOWED`.
- Code `METHOD_NOT_ALLOWED`.
- The same `ApiError` and correlation contract.

### 3. Unsupported request Content-Type

`HttpMediaTypeNotSupportedException` now maps to:

- HTTP `415 UNSUPPORTED_MEDIA_TYPE`.
- Code `UNSUPPORTED_MEDIA_TYPE`.
- The same `ApiError` and correlation contract.

### 4. Strict OpenAPI YAML test

The old assertion only proved that `/v3/api-docs.yaml` was not `401`; in its sliced MVC context the actual result was `500 INTERNAL_ERROR` caused by an unregistered SpringDoc route. It was removed.

`OpenApiYamlMvcTest` starts the real application MVC/SpringDoc configuration while excluding only database/Flyway auto-configuration and replacing repository interfaces with test doubles. It requires:

- Exact HTTP 200.
- Content type compatible with `application/vnd.oai.openapi` (SpringDoc's YAML media type).
- Correlation-ID propagation.
- Non-blank response body.
- Successful YAML parsing.
- Parsed `openapi`, `info` and non-empty `paths` values.

SpringDoc remains enabled.

### 5. Fail-fast sensitive configuration

`SensitiveConfigurationValidator` is a highest-priority `BeanFactoryPostProcessor`, so it validates environment-backed properties before regular service/singleton creation. It never includes a value in its exception messages.

Validated in every profile:

- `JWT_SECRET`: non-empty, non-blank, no case-insensitive `replace-with` substring, minimum 32 UTF-8 bytes.
- `DB_PASSWORD`: non-empty, non-blank, no case-insensitive `replace-with` substring.

Additionally validated when `local` is active:

- `LOCAL_ADMIN_PASSWORD`.
- `LOCAL_OPERATOR_PASSWORD`.

Compose now passes `LOCAL_OPERATOR_PASSWORD` to the API container. The `test` profile supplies controlled synthetic JWT/database values and is not blocked.

An actual packaged-JAR startup with all four public placeholders exited with code 1 at the validation phase and reported only `JWT_SECRET must not use a public placeholder`; none of the configured values appeared in the logs.

### 6. Reproducible smoke test

`scripts/smoke-test.sh`:

- Has executable mode.
- Uses Bash, `curl` and standard Unix utilities available in Git Bash/Linux; it does not require `jq`, Python or another JSON dependency.
- Reads environment variables first and then an optional `.env` without executing the file as shell code.
- Rejects missing/public local credential placeholders.
- Does not print passwords or complete JWTs.
- Uses unique synthetic identifiers so repeat runs do not collide.
- Exits non-zero on request, status, correlation or body assertion failure.
- Removes temporary response/header files on exit.

It covers every requested capability, including updating a product after order creation and then proving the stored order name/SKU/price snapshot remains unchanged.

### 7. Documentation and contract

- README now distinguishes previous infrastructure evidence from the final hardening execution.
- Changelog records the final hardening and 38-test result.
- Static OpenAPI adds reusable/examples for `ROUTE_NOT_FOUND`, `METHOD_NOT_ALLOWED` and `UNSUPPORTED_MEDIA_TYPE` using `ApiError`.
- HTTP requests add explicit 404/405/415 cases.

## Final test inventory

| Test class | Cases | Result | Coverage |
| --- | ---: | --- | --- |
| `ApiSecurityAndFlowMvcTest` | 10 | Passed | Security, role flow, validation, correlation, exact 404/405/415 `ApiError` contracts. |
| `OpenApiYamlMvcTest` | 1 | Passed | Real SpringDoc YAML HTTP 200, content type, parsing and non-empty paths. |
| `SensitiveConfigurationValidatorTest` | 11 | Passed | Empty/blank/placeholder/short rejection and accepted controlled test/local values. |
| `RequestValidationTest` | 5 | Passed | DTO and monetary/order boundaries. |
| `AuthServiceTest` | 2 | Passed | Valid and invalid authentication. |
| `OrderEntityTest` | 3 | Passed | Exact totals, snapshots, limits. |
| `OrderServiceTest` | 6 | Passed | Order creation/rules/repository interaction boundaries. |
| **Total** | **38** | **38 passed** | **0 failures, 0 errors, 0 skipped.** |

The 23 unaffected pre-hardening cases remain unchanged. The one permissive YAML test was intentionally replaced with the strict real-endpoint case. Fourteen additional executed cases cover routing/content negotiation and sensitive configuration, producing the final count of 38.

## Commands actually executed

The final successful Maven commands were executed exactly as project commands, with `JAVA_HOME`, `PATH`, `MAVEN_USER_HOME` and `MAVEN_OPTS` set externally only to provide Java 21 and a writable workspace-local Maven cache in this sandbox:

```bash
./mvnw --batch-mode clean test
./mvnw --batch-mode clean package
```

Additional executed checks:

```bash
java -version
bash -n scripts/smoke-test.sh
stat -c '%A %n' scripts/smoke-test.sh
command -v docker
docker version
java -jar target/cham-orders-api-0.1.0-SNAPSHOT.jar --server.port=0
```

The packaged-JAR command was run with the `local` profile and the four documented public placeholder values to verify startup rejection; it intentionally exited 1.

Before editing, `clean test` was also executed successfully against the supplied source and confirmed the 24-test baseline. Initial sandbox attempts without a writable Maven cache failed before project execution; these environment setup failures are not counted as project results.

## Actual clean test result

```text
Tests run: 38, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 6.490 s
```

Java used: OpenJDK 21.0.2.

## Actual clean package result

```text
Tests run: 38, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 7.655 s
```

The repackaged artifact was created as `target/cham-orders-api-0.1.0-SNAPSHOT.jar`. `target` is excluded from the delivered source ZIP.

## Actual 404, 405 and 415 results

The final HTTP-layer MockMvc execution returned:

| Request | Actual status | Actual code | Correlation |
| --- | ---: | --- | --- |
| Authenticated `GET /api/v1/does-not-exist` | 404 | `ROUTE_NOT_FOUND` | Header and `ApiError.correlationId` matched. |
| Authenticated `PUT /api/v1/products` | 405 | `METHOD_NOT_ALLOWED` | Header and `ApiError.correlationId` matched. |
| Authenticated `POST /api/v1/products` with `text/plain` | 415 | `UNSUPPORTED_MEDIA_TYPE` | Header and `ApiError.correlationId` matched. |

Each response also contained `message`, `timestamp`, `path` and `fieldErrors`. These results were covered by Spring MVC/MockMvc tests and confirmed again through the final Docker-backed smoke test.

## Docker, PostgreSQL, Flyway, OpenAPI and smoke results

### Final Windows Docker verification

The final changed source was verified locally on Windows with Docker Desktop:

- Docker Compose configuration validation: **Passed**.
- Changed API image build: **Passed**.
- PostgreSQL image: `postgres:17-alpine`.
- PostgreSQL version: **17.10**.
- PostgreSQL health check: **Healthy**.
- Flyway validation: **2 migrations validated**.
- Flyway migration V1: **Applied successfully**.
- Flyway migration V2: **Applied successfully**.
- Spring Boot application startup: **Passed**.
- Runtime OpenAPI JSON: **HTTP 200**.
- Runtime OpenAPI YAML: **HTTP 200**.
- Swagger UI: **Accessible**.
- `scripts/smoke-test.sh`: **Passed with `ALL SMOKE CHECKS PASSED`**.
- Unknown route: **HTTP 404 / `ROUTE_NOT_FOUND`**.
- Unsupported HTTP method: **HTTP 405 / `METHOD_NOT_ALLOWED`**.
- Unsupported Content-Type: **HTTP 415 / `UNSUPPORTED_MEDIA_TYPE`**.

The Docker-backed smoke test also confirmed authentication, authorization, customer and product creation, multi-item order creation, server total `59.85`, correlation propagation, historical snapshots, state transitions, pagination and monetary boundaries.

## Secret review

- No real secret was added.
- Public placeholders remain only as intentionally invalid examples in `.env.example` and tests/documentation.
- Missing/blank/placeholder values are rejected without echoing their contents.
- JWT minimum length is checked before `JwtService` construction.
- Local ADMIN/OPERATOR values are required only with the `local` profile.
- Test values are synthetic and controlled.
- Smoke output contains status/check names only; it never prints credential values or complete access tokens.
- `.env`, `target`, `.git` and PostgreSQL data are excluded from the source ZIP.

## Acceptance matrix

| Criterion | Status | Evidence |
| --- | --- | --- |
| Unknown authenticated route returns 404 | Passed in final automated suite | `ROUTE_NOT_FOUND`, complete `ApiError`, matching correlation header/body. |
| Wrong method returns 405 | Passed in final automated suite | `METHOD_NOT_ALLOWED`, complete `ApiError`, matching correlation header/body. |
| Unsupported Content-Type returns 415 | Passed in final automated suite | `UNSUPPORTED_MEDIA_TYPE`, complete `ApiError`, matching correlation header/body. |
| Expected client errors avoid unexpected stack-trace logging | Passed by code path and test logs | Dedicated handlers precede catch-all; no unexpected-error log for the three tests. |
| Unexpected exceptions retain internal diagnostics | Passed by code inspection/regression | Catch-all still logs correlation ID, path and throwable; response remains neutral. |
| Real OpenAPI YAML returns 200 | Passed | Full MVC/SpringDoc test, exact 200. |
| OpenAPI YAML media type and content valid | Passed | Compatible media type, SnakeYAML parse, non-empty paths. |
| Unsafe placeholders/blank values rejected | Passed | 9 negative validator executions plus packaged-JAR rejection. |
| Valid controlled test/local values accepted | Passed | 2 positive context executions. |
| Smoke script complete, safe and executable | Implemented/static verification passed | All requested steps present; Bash syntax passed; executable mode set. |
| `clean test` | Passed | 38/38. |
| `clean package` | Passed | 38/38 and boot JAR repackaged. |
| Final changed Docker image/Compose | Passed | Changed API image started successfully with PostgreSQL 17.10 healthy. |
| Final PostgreSQL/Flyway run | Passed | Flyway validated and applied V1 and V2 against PostgreSQL 17.10. |
| Final expanded smoke run | Passed | `scripts/smoke-test.sh` completed with `ALL SMOKE CHECKS PASSED`, including runtime 404, 405 and 415 checks. |
| Clean source ZIP | Passed | Archive excludes `.env`, `.git`, `target`, PostgreSQL data and secrets. |

## Remaining limitations

- No functional blocker remains for the Release Candidate. Public publication, remote CI confirmation and release tagging remain separate delivery steps.
- No Testcontainers suite was added, as requested.
- Existing MVP limitations remain: no public deployment, refresh/revocation, advanced search, audit history, optimistic locking or production observability.
- The documented possible N+1 behavior in paginated order mapping remains deliberately out of this hardening scope.

## Recommended state

**Release candidate.**

The exact Docker sequence succeeded with PostgreSQL 17.10 healthy, Flyway V1/V2 applied, runtime OpenAPI JSON/YAML available, Swagger UI accessible and `scripts/smoke-test.sh` completing with `ALL SMOKE CHECKS PASSED`. The project is therefore approved as a **Release candidate**, but it is not yet a published or tagged release.
