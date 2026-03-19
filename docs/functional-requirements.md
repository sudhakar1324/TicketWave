# TicketWaveBooking Functional Requirements

## 1. Purpose
This document defines the functional requirements for the TicketWaveBooking backend application implemented in this repository.

## 2. Scope
The system provides REST APIs for:
- User registration and login with JWT authentication
- Schedule search and schedule administration
- Seat inventory and seat status updates
- Passenger profile management for users
- Booking creation, confirmation, and cancellation
- Payment recording and automatic booking confirmation
- Refund processing and payment state updates
- User administration and audit log retrieval

Out of scope for this document:
- UI requirements
- Deployment/infrastructure requirements
- Third-party payment gateway protocol details (the system records payments internally)

## 3. User Roles
The following roles are supported by the domain model:
- GUEST
- USER
- CUSTOMER
- OPERATOR
- SUPPORT
- ADMIN

Primary runtime roles used by API authorization are CUSTOMER, OPERATOR, SUPPORT, and ADMIN.

## 4. Functional Requirements

### FR-001: User Registration
**Description**
- The system shall allow anonymous clients to register via `POST /api/auth/register`.

**Inputs/Validation**
- `username`: required, 3-50 chars
- `password`: required, minimum 6 chars
- `email`: required, valid format
- `role`: optional, defaults to `CUSTOMER` when missing or invalid

**Business Rules**
- Username must be unique.
- Email must be unique.
- Password shall be stored as a BCrypt hash.

**Outputs**
- On success: HTTP 201 with JWT token, username, and role.
- On duplicates: HTTP 409 conflict.
- On invalid payload: HTTP 400 bad request.

---

### FR-002: User Login
**Description**
- The system shall allow anonymous clients to log in via `POST /api/auth/login`.

**Inputs/Validation**
- `username`: required
- `password`: required

**Outputs**
- On success: HTTP 200 with JWT token, username, and role.
- On invalid payload: HTTP 400 bad request.
- On authentication failure: HTTP 401/403 depending on security layer behavior.

---

### FR-003: JWT Authentication and Stateless Security
**Description**
- The system shall authenticate protected requests using `Authorization: Bearer <token>`.
- Security shall be stateless (no HTTP session state).

**Rules**
- JWT shall include subject(username), issue time, and expiration.
- Invalid/expired tokens shall not authenticate users.
- Requests without valid token to protected endpoints shall be rejected.

**Public Endpoints**
- `/api/auth/**`
- `/api/search`
- `/v3/api-docs/**`
- `/swagger-ui/**`
- `/swagger-ui.html`
- `/h2-console/**`

---

### FR-004: Schedule Search
**Description**
- The system shall allow anonymous/authenticated users to search schedules via `GET /api/search`.

**Filter Parameters (all optional)**
- `origin`
- `destination`
- `date` (ISO date)
- `type` (route type)
- `minPrice`
- `maxPrice`

**Business Rules**
- Date search shall match schedules in the selected date window.
- Price filters shall be applied to schedule base fare.
- Response shall include available seat count per schedule.

**Outputs**
- HTTP 200 with list (possibly empty).

---

### FR-005: Schedule Management
**Description**
- The system shall expose schedule APIs under `/api/schedules`.

**Read APIs (public)**
- `GET /api/schedules`
- `GET /api/schedules/{id}`
- `GET /api/schedules/{id}/seats`

**Write APIs (restricted)**
- `POST /api/schedules` for OPERATOR or ADMIN
- `PUT /api/schedules/{id}` for OPERATOR or ADMIN
- `DELETE /api/schedules/{id}` for ADMIN only

**Validation**
- Create/update payload shall validate routeId, departureTime, baseFare(>0), currency.

---

### FR-006: Seat Lifecycle Management
**Description**
- The system shall manage seat status with states: `AVAILABLE`, `HELD`, `BOOKED`.

**Capabilities**
- Seat status update endpoint: `PUT /api/seats/{id}` for OPERATOR or ADMIN.
- During booking creation, seats shall be put on hold.
- On booking confirmation, held seats shall become booked.
- On cancellation/refund flows, held/booked seats shall be released as applicable.
- Expired held seats shall be auto-released by scheduled background job.

**Rules**
- Only `AVAILABLE` seats can be held.
- Hold duration shall be 10 minutes.
- Auto-release check interval shall run every 60 seconds.

---

### FR-007: Passenger Management (Per User)
**Description**
- Authenticated users shall manage their passengers via:
  - `GET /api/users/me/passengers`
  - `POST /api/users/me/passengers`
  - `DELETE /api/users/me/passengers/{passengerId}`

**Rules**
- Passenger records created from this API are associated with the current authenticated user.

---

### FR-008: Booking Creation
**Description**
- CUSTOMER or ADMIN shall create bookings via `POST /api/bookings`.

**Inputs**
- `scheduleId` (required)
- `items[]` (required, at least one): each with `seatId`, `passengerId`

**Business Rules**
- User and schedule must exist.
- Booking shall start in `INITIATED` state.
- System shall generate unique PNR.
- Each booking item fare = `schedule.baseFare * seat.priceModifier` (default modifier = 1).
- `totalAmount` = sum of item fares.

**Outputs**
- HTTP 201 with booking details including PNR and item summary.

---

### FR-009: Booking Retrieval
**Description**
- Booking APIs:
  - `GET /api/bookings/{id}` for CUSTOMER/SUPPORT/ADMIN
  - `GET /api/bookings/my` for CUSTOMER/ADMIN

**Rules**
- `/my` shall return bookings for current user.

---

### FR-010: Booking Confirmation and Cancellation
**Description**
- Confirm booking: `PUT /api/bookings/{id}/confirm` for ADMIN or SUPPORT.
- Cancel booking: `PUT /api/bookings/{id}/cancel` for CUSTOMER/SUPPORT/ADMIN.

**Business Rules**
- Confirm allowed only when status is `INITIATED`.
- Cancel shall fail if booking already cancelled.
- In service layer, cancellation verifies ownership using username and rejects unauthorized owner mismatch.
- Cancelling shall release any non-available seats tied to booking items.

---

### FR-011: Payment Processing
**Description**
- Payment APIs under `/api/bookings/{id}/payments`:
  - `POST` for CUSTOMER/ADMIN
  - `GET` for CUSTOMER/SUPPORT/ADMIN

**Validation**
- `amount` required and positive
- `method` required (CREDIT_CARD/DEBIT_CARD/NET_BANKING/UPI)
- `reference` required

**Business Rules**
- Cannot pay cancelled booking.
- Cannot pay booking already confirmed/paid.
- Payment amount must be >= booking total.
- Successful payment is recorded as `COMPLETED`.
- Successful payment auto-confirms the booking.
- System sends e-ticket notification after confirmation.

---

### FR-012: Refund Processing
**Description**
- Refund APIs under `/api/bookings/{id}/refunds`:
  - `POST` for CUSTOMER/SUPPORT/ADMIN
  - `GET` for CUSTOMER/SUPPORT/ADMIN

**Validation**
- `amount` required and positive
- `policyCode` required

**Business Rules**
- Refund initiation allowed only when booking is `CONFIRMED` or `CANCELLED`.
- A completed payment must exist for the booking.
- Refund amount must not exceed payment amount.
- Payment status shall be updated to `REFUNDED`.
- If booking is not already cancelled, system cancels it.
- System sends refund confirmation notification.

---

### FR-013: User Profile and Admin Operations
**User Profile APIs**
- `GET /api/users/me` for authenticated user profile.
- `GET /api/users/{id}` for ADMIN only.

**Admin APIs (ADMIN only)**
- `GET /api/admin/users` (paged list)
- `PUT /api/admin/users/{id}/role` (role update)
- `DELETE /api/admin/users/{id}`
- `GET /api/admin/audit` (paged audit logs)

---

### FR-014: Error Handling Contract
**Description**
The system shall return structured HTTP errors through a global exception handler.

**Mappings**
- Validation errors (`MethodArgumentNotValidException`, `ConstraintViolationException`) -> 400
- `ResourceNotFoundException` -> 404
- `SeatNotAvailableException`, `BookingConflictException` -> 409
- `PaymentException` -> 402 (Payment Required)
- `UnauthorizedOperationException` -> 403
- `AccessDeniedException` -> 403
- Unhandled exceptions -> 500

---

### FR-015: Seed Data at Startup
**Description**
- On first startup (empty users table), system shall seed baseline demo data:
  - 5 users (ADMIN, OPERATOR, 2 CUSTOMERS, SUPPORT)
  - 2 routes
  - 2 schedules
  - 20 seats
- Seeding shall be skipped when data already exists.

## 5. Assumptions and Constraints
- Default runtime profile uses H2 in-memory database.
- Mail sending uses configured SMTP; mail failure is logged and does not block flow.
- API is backend-only; no frontend UI assumptions are included.
- Some role combinations are permissive by annotation and may be tightened later by policy decisions.
