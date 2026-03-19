# TicketWaveBooking Test Specification

## 1. Purpose
This document defines the test approach, scope, and test cases for validating the TicketWaveBooking backend implementation.

## 2. Scope
Covered areas:
- Authentication and JWT
- Authorization and role restrictions
- Search and schedule flows
- Seat state transitions and hold expiry
- Booking lifecycle
- Payment and refund rules
- User/passenger/admin endpoints
- Error handling and validation behavior

Out of scope:
- UI testing
- Load/performance benchmarking
- External SMTP server reliability tests

## 3. Test Levels

### 3.1 Unit Tests
Primary focus on service-layer rules and utility logic using mocks.

### 3.2 Web MVC Slice Tests
Controller-level HTTP contract and method-security behavior using MockMvc.

### 3.3 Context Smoke Test
Spring Boot context startup validation under test profile.

### 3.4 Proposed Integration Tests (Recommended)
End-to-end API workflow tests on H2 to validate full booking-payment-refund lifecycle with persistence and security.

## 4. Test Environment and Tooling
- Java: 17
- Build: Maven
- Frameworks: JUnit 5, Mockito, Spring Boot Test, Spring Security Test
- Database: H2 (in-memory)
- Coverage gate (JaCoCo): 80% instruction and method (with configured exclusions)

### Execution Commands
- Run all tests: `mvn test`
- Full verification (tests + coverage rule): `mvn clean verify`

## 5. Traceability Matrix (Requirements to Tests)

| Requirement | Existing Automated Coverage | Gaps / Recommended Additional Tests |
|---|---|---|
| FR-001 Registration | AuthServiceTest, AuthControllerTest | Add invalid role input API test to verify fallback role behavior |
| FR-002 Login | AuthServiceTest, AuthControllerTest | Add wrong-password API test for 401/403 response contract |
| FR-003 JWT/AuthN | JwtUtilTest | Add JwtAuthFilter integration test with real secured endpoint |
| FR-004 Search | SearchServiceTest | Add controller test for query-param parsing and date range boundaries |
| FR-005 Schedule Mgmt | None currently | Add ScheduleController + ScheduleService tests for CRUD and roles |
| FR-006 Seat Lifecycle | SeatServiceTest | Add Booking/Seat integration test for HELD -> BOOKED and hold-expiry scheduler |
| FR-007 Passenger Mgmt | None currently | Add PassengerService + UserController tests for create/list/delete ownership |
| FR-008 Booking Creation | BookingServiceTest, BookingControllerTest | Add tests for multi-item totals and passenger ownership rules |
| FR-009 Booking Retrieval | BookingServiceTest, BookingControllerTest | Add SUPPORT role access test on GET /api/bookings/{id} |
| FR-010 Confirm/Cancel | BookingServiceTest, BookingControllerTest | Add admin/support confirm endpoint tests and unauthorized cancel edge cases |
| FR-011 Payments | PaymentServiceTest | Add PaymentController tests and payment method matrix tests |
| FR-012 Refunds | None currently | Add RefundService + RefundController tests for all refund preconditions |
| FR-013 User/Admin APIs | None currently | Add UserController/AdminController tests (paging, role update, deletion, audit) |
| FR-014 Error Handling | Indirect in tests | Add GlobalExceptionHandler integration tests for each exception mapping |
| FR-015 Seed Data | Manual startup observation | Add DataLoader integration test for first-run and skip-on-existing behavior |

## 6. Current Automated Test Inventory

### 6.1 Service Unit Tests
1. AuthServiceTest
   - Registers valid user
   - Duplicate username/email conflict handling
   - Explicit role assignment behavior
   - Successful login token generation

2. BookingServiceTest
   - Booking creation with held seat and fare calculation path
   - Confirm booking from INITIATED
   - Confirm conflict on invalid status
   - Cancel booking ownership and conflict checks
   - Retrieval by ID and by user

3. PaymentServiceTest
   - Successful payment recording
   - Auto-confirm booking after payment
   - Conflict on cancelled/confirmed booking
   - Error on insufficient payment amount
   - Retrieve payments by booking

4. SeatServiceTest
   - Hold seat success and failure states
   - Confirm/release seat status updates
   - Release expired holds scheduler behavior
   - Schedule seat listing and status updates

5. SearchServiceTest
   - Filter combinations (origin/destination/date/type/min/max price)
   - Empty result behavior

### 6.2 Security Utility Tests
6. JwtUtilTest
   - Token generation and uniqueness
   - Username extraction
   - Token validation (valid, wrong user, expired)

### 6.3 Controller Slice Tests
7. AuthControllerTest
   - Register/login success responses
   - Validation failures (400)

8. BookingControllerTest
   - Booking create success for CUSTOMER
   - Access denied for anonymous/invalid role
   - Booking retrieval and cancel endpoint behavior

### 6.4 Context Test
9. TicketWaveBookingApplicationTests
   - Spring application context loads

## 7. Detailed Test Cases (Specification)

### 7.1 Authentication and Security

**TS-AUTH-001: Register with valid payload**
- Precondition: Username/email do not exist
- Steps: POST `/api/auth/register` with valid body
- Expected: 201, token returned, role defaults to CUSTOMER unless explicit valid role provided

**TS-AUTH-002: Register duplicate username/email**
- Steps: POST register using existing identity
- Expected: 409 with conflict message

**TS-AUTH-003: Login with valid credentials**
- Steps: POST `/api/auth/login`
- Expected: 200 with JWT token

**TS-AUTH-004: Access protected endpoint without JWT**
- Steps: GET `/api/users/me` without Authorization header
- Expected: 401/403 according to configured security entrypoint/handler

**TS-AUTH-005: Access role-protected endpoint with insufficient role**
- Steps: Attempt customer to call `/api/admin/users`
- Expected: 403

### 7.2 Search and Schedules

**TS-SCH-001: Search with no filters**
- Steps: GET `/api/search`
- Expected: 200 with list (possibly empty)

**TS-SCH-002: Search with full filter set**
- Steps: GET `/api/search?origin=...&destination=...&date=...&type=...&minPrice=...&maxPrice=...`
- Expected: Results match all filter constraints

**TS-SCH-003: Create schedule as OPERATOR**
- Steps: POST `/api/schedules` with operator/admin token
- Expected: 201 and persisted schedule

**TS-SCH-004: Create schedule as CUSTOMER**
- Expected: 403

### 7.3 Seat Management

**TS-SEAT-001: Hold available seat during booking creation**
- Expected: Seat transitions to HELD with heldUntil set

**TS-SEAT-002: Hold non-available seat**
- Expected: 409 SeatNotAvailable

**TS-SEAT-003: Scheduler releases expired holds**
- Precondition: Seat HELD with heldUntil < now
- Expected: Status changes to AVAILABLE and heldUntil cleared

**TS-SEAT-004: Manual seat status update by OPERATOR/ADMIN**
- Steps: PUT `/api/seats/{id}` with status
- Expected: 200 and updated status

### 7.4 Booking Lifecycle

**TS-BKG-001: Create booking with one or more items**
- Expected: 201, status INITIATED, generated PNR, computed totalAmount

**TS-BKG-002: Confirm booking from INITIATED**
- Expected: 200, status CONFIRMED, all held seats become BOOKED

**TS-BKG-003: Confirm booking from non-INITIATED**
- Expected: 409 conflict

**TS-BKG-004: Cancel own booking**
- Expected: 200, status CANCELLED, seat release where applicable

**TS-BKG-005: Cancel booking by non-owner (service-level owner check)**
- Expected: 403 UnauthorizedOperation

### 7.5 Payment and Refund

**TS-PAY-001: Record valid payment for INITIATED booking**
- Expected: 201 payment COMPLETED, booking auto-CONFIRMED, e-ticket notification triggered

**TS-PAY-002: Payment less than booking total**
- Expected: 402 PaymentException

**TS-PAY-003: Payment for cancelled or already confirmed booking**
- Expected: 409 conflict

**TS-REF-001: Initiate refund for CONFIRMED booking with completed payment**
- Expected: 201 refund created, payment status REFUNDED, booking cancelled if needed

**TS-REF-002: Refund amount exceeds paid amount**
- Expected: 402 PaymentException

**TS-REF-003: Refund without completed payment**
- Expected: 402 PaymentException

### 7.6 User/Admin and Audit

**TS-USER-001: Get current profile**
- Steps: GET `/api/users/me`
- Expected: 200 with authenticated user data

**TS-USER-002: Manage passengers under `/api/users/me/passengers`**
- Expected: Create/list/delete operates for authenticated identity

**TS-ADM-001: Admin list users with pagination**
- Steps: GET `/api/admin/users?page=0&size=10`
- Expected: 200 paged response

**TS-ADM-002: Admin update role**
- Steps: PUT `/api/admin/users/{id}/role` with `{ "role": "SUPPORT" }`
- Expected: 200 and updated role

**TS-ADM-003: Non-admin access admin endpoints**
- Expected: 403

## 8. Entry and Exit Criteria

### Entry Criteria
- Build successful
- Database schema available (auto-DDL in test/dev)
- Test credentials/tokens available for role-based tests

### Exit Criteria
- All critical tests in Sections 7.1-7.5 pass
- No open critical defects in booking/payment/refund/security flows
- CI `mvn clean verify` passes including JaCoCo threshold

## 9. Risks and Priorities

### Priority 1 (Critical)
- Auth/JWT validity and role enforcement
- Booking-seat consistency (no overbooking)
- Payment and refund financial constraints

### Priority 2 (High)
- Search correctness and schedule operations
- Error mapping consistency

### Priority 3 (Medium)
- Notifications and seed-data behaviors
- Paging and admin convenience endpoints
