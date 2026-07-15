# Security policy

## Supported version

This repository is an educational local MVP. Security fixes are applied to the latest state of `main`; there is no production service or support SLA.

## Reporting a vulnerability

Do not open a public issue containing an exploitable secret, token or personal data. Contact Deivid Vanegas privately through the contact method published on his GitHub profile and include a minimal reproduction using synthetic data.

## Secret handling

- Real JWT secrets, database passwords and local account passwords must be environment variables.
- `.env` is ignored; `.env.example` contains placeholders only.
- Tokens, passwords and secrets must never be written to logs, screenshots, issues or test fixtures.
- If a real secret is committed, revoke/rotate it immediately and then remove it from repository history as a separate incident-response step.

## MVP limitations

- JWT access tokens have expiration but no refresh, revocation list or key rotation workflow.
- The synthetic local ADMIN initializer must not run in production.
- TLS is expected to be terminated by deployment infrastructure; the application does not provision certificates.
- PostgreSQL-backed integration tests and a container smoke test remain pending until Docker Engine is available.

