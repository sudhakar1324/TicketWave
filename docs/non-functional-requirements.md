# TicketWaveBooking Non-Functional Requirements

## 1. Purpose
This document defines the non-functional requirements (NFRs) for the TicketWaveBooking backend application.

## 2. Scope
These requirements apply to API quality attributes, operational behavior, security, reliability, and maintainability for the backend service.

## 3. Non-Functional Requirements

### NFR-001: Performance (API Latency)
**Requirement**
- For normal production load, API response times shall meet:
  - Read APIs (`GET`): p95 <= 300 ms
  - Write APIs (`POST/PUT/DELETE`): p95 <= 600 ms

**Applies to**
- `/api/search`, `/api/schedules/**`, `/api/bookings/**`, `/api/users/**`, `/api/admin/**`

**Verification**
- Load test report (k6/JMeter/Gatling) at agreed target load.

---

### NFR-002: Throughput
**Requirement**
- The service shall sustain at least 100 requests/second on a standard production instance profile without breaching NFR-001.

**Verification**
- Performance benchmark in CI/CD or pre-release environment.

---

### NFR-003: Scalability
**Requirement**
- The application shall remain stateless at runtime so horizontal scaling is possible.
- Authentication shall rely on JWT rather than in-memory sessions.

**Verification**
- Architecture review and deployment validation with 2+ service replicas.

---

### NFR-004: Availability
**Requirement**
- Target service availability shall be at least 99.5% monthly in production.
- Planned maintenance windows must be announced and excluded from SLA calculations.

**Verification**
- Uptime monitoring dashboard and monthly SLA report.

---

### NFR-005: Reliability and Transaction Integrity
**Requirement**
- Critical booking/payment/refund operations shall be transactional to prevent partial updates.
- Seat state and booking state transitions shall remain consistent under concurrent requests.

**Verification**
- Transaction-focused integration tests and concurrency test scenarios.

---

### NFR-006: Security (Authentication & Authorization)
**Requirement**
- Protected APIs shall require valid JWT bearer tokens.
- Role-based access control shall be enforced via method security.
- Unauthorized/forbidden requests shall return 401/403 as configured.

**Verification**
- Security integration tests for role matrix and token validity/expiry.

---

### NFR-007: Security (Credential and Secret Handling)
**Requirement**
- User passwords shall be stored using strong one-way hashing (BCrypt).
- JWT secret and mail credentials must be externalized for production (environment variables/secret store), not hardcoded in packaged artifacts.
- TLS (HTTPS) shall be mandatory in production.

**Verification**
- Configuration review, secret scan, and deployment policy checks.

---

### NFR-008: Input Validation and Error Contracts
**Requirement**
- All public request DTOs shall enforce bean-validation constraints.
- Validation and domain exceptions shall return structured, consistent HTTP error responses.

**Verification**
- API contract tests for 400/402/403/404/409/500 mappings.

---

### NFR-009: Data Persistence and Durability
**Requirement**
- Development may use H2 in-memory database.
- Production deployments shall use a persistent managed RDBMS.
- Data loss on service restart shall not occur in production.

**Verification**
- Environment configuration checklist and restart recovery test.

---

### NFR-010: Observability
**Requirement**
- Application shall emit structured logs for key business events (auth, booking, payment, refund, admin actions).
- Error logs shall include enough context for diagnosis without exposing secrets.
- Health checks and basic service metrics shall be available to operations.

**Verification**
- Logging review, health endpoint checks, and monitoring dashboard validation.

---

### NFR-011: Auditability
**Requirement**
- Administrative and sensitive business actions shall be traceable via audit records.
- Audit data access shall be restricted to authorized admin role.

**Verification**
- API authorization tests and audit retrieval checks.

---

### NFR-012: Maintainability
**Requirement**
- Codebase shall remain modular (controller/service/repository separation).
- Automated unit and slice tests shall remain green in CI.
- Minimum test coverage gate shall stay at >= 80% for configured coverage scope.

**Verification**
- `mvn clean verify` pass and CI quality gate report.

---

### NFR-013: Compatibility
**Requirement**
- Service shall build and run on Java 17.
- API documentation shall be available via OpenAPI/Swagger endpoint.

**Verification**
- Build pipeline check and endpoint verification (`/v3/api-docs`, `/swagger-ui.html`).

---

### NFR-014: Operability and Startup
**Requirement**
- Service startup shall complete within 30 seconds in standard environment.
- Scheduled seat hold-release job shall execute every 60 seconds when enabled.

**Verification**
- Startup logs and scheduler execution logs.

---

### NFR-015: Backup and Disaster Recovery (Production)
**Requirement**
- Production database shall support automated backups.
- Recovery objectives:
  - RPO <= 15 minutes
  - RTO <= 2 hours

**Verification**
- Backup policy evidence and periodic restore drill report.

## 4. Constraints and Assumptions
- Current project defaults to H2 in-memory and developer mail configuration; production hardening is required to meet all NFRs.
- Exact load and availability targets may be refined based on business SLA tiers and infrastructure budget.
- NFR compliance should be validated in a production-like environment, not only on local development machines.

## 5. Acceptance Summary
The application is considered NFR-compliant for release when:
- Security controls are verified (JWT, RBAC, secret handling, HTTPS in production),
- Performance and throughput targets are met at agreed load,
- Reliability and error-handling tests pass,
- Observability and audit mechanisms are operational,
- CI quality gates (build/tests/coverage) pass consistently.
