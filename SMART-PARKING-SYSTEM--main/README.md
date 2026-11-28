# Smart Parking Management System

## 1. Project Introduction

The **Smart Parking Management System** is a Spring Boot and Spring Cloud microservices project for managing parking slots, parking bookings, and simulated parking payments behind a central API Gateway with JWT authentication and Eureka service discovery.

---

## 2. System Architecture

```text
                    +-------------------------------+
                    |     Client / Postman / UI     |
                    +---------------+---------------+
                                    |
                                    | HTTP + JWT Bearer Token
                                    v
                    +-------------------------------+
                    |    API Gateway (:8080)        |
                    |   gatewayservice (WebFlux)    |
                    |   - /api/auth/login (Public)  |
                    |   - JWT Validation Filter     |
                    |   - LoadBalancer Routing      |
                    +--+------------+------------+--+
                       |            |            |
       /api/slots/**   |            | /api/bookings/**   | /api/payments/**
                       v            v            v
          +----------------+  +----------------+  +----------------+
          |  Slot Service  |<-|Booking Service |<-|Payment Service |
          |    (:8081)     |  |    (:8082)     |  |    (:8083)     |
          +-------+--------+  +-------+--------+  +-------+--------+
                  |                   |                   |
                  +-------------------+-------------------+
                                      |
                                      v
                        +---------------------------+
                        |  PostgreSQL 18 (5432)     |
                        |  Database: soap-project   |
                        +---------------------------+

         All 4 services register & discover via Eureka Server (:8761)
```

---

## 3. Microservice Descriptions

| Service | Application Name | Port | Purpose |
| :--- | :--- | :--- | :--- |
| **Eureka Server** | `eureka-server` | `8761` | Service registry and discovery server for all microservices. |
| **Slot Service** | `slotservice` | `8081` | Manages parking slots (`ParkingSlot`) and slot availability. |
| **Booking Service** | `bookingservice` | `8082` | Creates, retrieves, and cancels bookings (`ParkingBooking`), coordinating slot availability with Slot Service. |
| **Payment Service** | `paymentservice` | `8083` | Processes **simulated** parking payments (`ParkingPayment`) after verifying an active booking with Booking Service. |
| **API Gateway** | `gatewayservice` | `8080` | Central entry point, JWT authentication (`/api/auth/login` + Bearer validation), and Eureka load-balanced routing. |

---

## 4. Technology Stack

- **Java:** 25
- **Spring Boot:** 4.1.2
- **Spring Cloud:** 2025.1.4 (`eurekaserver`, `slotservice`, `bookingservice`, `paymentservice`) / 2025.1.2 (`gatewayservice`)
- **Service Discovery & Load Balancing:** Netflix Eureka + Spring Cloud LoadBalancer
- **API Gateway & Security:** Spring Cloud Gateway Server WebFlux + Spring Security OAuth2 Resource Server (HS256 JWT)
- **Persistence:** Spring Data JPA / Hibernate + PostgreSQL 18.4
- **Build & Test:** Maven Wrapper (`./mvnw`), JUnit 5, Spring Boot Test, MockMvc, WebTestClient, Mockito

---

## 5. Folder Structure

```text
SMART-PARKING-SYSTEM--main/
├── eurekaserver/eurekaserver/        # Eureka Discovery Server (:8761)
├── slotservice/slotservice/          # Parking Slot Service (:8081)
├── bookingservice/bookingservice/    # Parking Booking Service (:8082)
├── paymentservice/paymentservice/    # Simulated Payment Service (:8083)
├── gatewayservice/gatewayservice/    # Reactive API Gateway & JWT Auth (:8080)
├── postman/
│   ├── Smart_Parking_Management_System.postman_collection.json
│   └── Smart_Parking_Local.postman_environment.json
└── README.md
```

---

## 6. PostgreSQL Setup

`slotservice`, `bookingservice`, and `paymentservice` persist entities (`parking_slot`, `parking_booking`, `parking_payment`) to PostgreSQL database `soap-project` on `localhost:5432`.

If creating the database from scratch:

```sql
CREATE DATABASE "soap-project";
```

Default local credentials configured with environment-variable overrides in `application.properties`:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/soap-project`)
- `DB_USERNAME` (default: `postgres`)
- `DB_PASSWORD` (local dev default configured in `application.properties`; override via `DB_PASSWORD` in non-local environments)

Hibernate uses `spring.jpa.hibernate.ddl-auto=update`, so tables are created/updated automatically and data is preserved across restarts.

---

## 7. Application Configuration

All sensitive values support environment variable overrides:

| Variable | Service(s) | Purpose |
| :--- | :--- | :--- |
| `DB_URL` | Slot, Booking, Payment | PostgreSQL JDBC URL |
| `DB_USERNAME` | Slot, Booking, Payment | PostgreSQL username |
| `DB_PASSWORD` | Slot, Booking, Payment | PostgreSQL password |
| `JWT_SECRET` | API Gateway | HS256 signing secret (at least 32 characters) |
| `JWT_DEMO_USERNAME` | API Gateway | Login username (local dev default: `admin`) |
| `JWT_DEMO_PASSWORD` | API Gateway | Login password (local dev default: `Parking@123`) |
| `JWT_EXPIRATION_SECONDS` | API Gateway | Token expiry in seconds (default: `3600`) |

---

## 8. How to Start Each Service (macOS)

Open 5 terminal tabs/windows from the repository root and run each service in order:

```bash
# Terminal 1 - Eureka Server (8761)
cd eurekaserver/eurekaserver && chmod +x mvnw && ./mvnw spring-boot:run

# Terminal 2 - Slot Service (8081)
cd slotservice/slotservice && chmod +x mvnw && ./mvnw spring-boot:run

# Terminal 3 - Booking Service (8082)
cd bookingservice/bookingservice && chmod +x mvnw && ./mvnw spring-boot:run

# Terminal 4 - Payment Service (8083)
cd paymentservice/paymentservice && chmod +x mvnw && ./mvnw spring-boot:run

# Terminal 5 - API Gateway (8080)
cd gatewayservice/gatewayservice && chmod +x mvnw && ./mvnw spring-boot:run
```

To run automated tests for each service on macOS:

```bash
./mvnw clean test
```

---

## 9. Startup Order

1. **Eureka Server** (`8761`) — wait until dashboard loads.
2. **Slot Service** (`8081`) — registers as `SLOTSERVICE`.
3. **Booking Service** (`8082`) — registers as `BOOKINGSERVICE`.
4. **Payment Service** (`8083`) — registers as `PAYMENTSERVICE`.
5. **API Gateway** (`8080`) — registers as `GATEWAYSERVICE` and loads routes from Eureka.

---

## 10. Eureka Dashboard URL

- **Dashboard:** `http://localhost:8761`
- **Applications API:** `http://localhost:8761/eureka/apps`

---

## 11. Gateway URL

- **Base URL:** `http://localhost:8080`
- Configured routes:
  - `/api/slots/**` -> `lb://SLOTSERVICE`
  - `/api/bookings/**` -> `lb://BOOKINGSERVICE`
  - `/api/payments/**` -> `lb://PAYMENTSERVICE`

---

## 12. All API Endpoints (via API Gateway `http://localhost:8080`)

| Service | Method | Full URL | Auth Required | Success Status | Error Statuses |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Gateway Auth | `POST` | `http://localhost:8080/api/auth/login` | No (Public) | `200 OK` | `400`, `401` |
| Slot Service | `POST` | `http://localhost:8080/api/slots` | Yes (Bearer JWT) | `201 Created` | `400`, `401`, `409` |
| Slot Service | `GET` | `http://localhost:8080/api/slots` | Yes (Bearer JWT) | `200 OK` | `401`, `503` |
| Slot Service | `GET` | `http://localhost:8080/api/slots/{id}` | Yes (Bearer JWT) | `200 OK` | `401`, `404` |
| Slot Service | `PUT` | `http://localhost:8080/api/slots/{id}` | Yes (Bearer JWT) | `200 OK` | `400`, `401`, `404`, `409` |
| Slot Service | `PATCH` | `http://localhost:8080/api/slots/{id}/availability?available=true\|false` | Yes (Bearer JWT) | `200 OK` | `400`, `401`, `404`, `409` |
| Slot Service | `DELETE` | `http://localhost:8080/api/slots/{id}` | Yes (Bearer JWT) | `204 No Content` | `401`, `404` |
| Booking Service | `POST` | `http://localhost:8080/api/bookings` | Yes (Bearer JWT) | `201 Created` | `400`, `401`, `404`, `409`, `502`, `503` |
| Booking Service | `GET` | `http://localhost:8080/api/bookings` | Yes (Bearer JWT) | `200 OK` | `401`, `503` |
| Booking Service | `GET` | `http://localhost:8080/api/bookings/{id}` | Yes (Bearer JWT) | `200 OK` | `401`, `404` |
| Booking Service | `PATCH` | `http://localhost:8080/api/bookings/{id}/cancel` | Yes (Bearer JWT) | `200 OK` | `401`, `404`, `409`, `502`, `503` |
| Payment Service | `POST` | `http://localhost:8080/api/payments` | Yes (Bearer JWT) | `201 Created` | `400`, `401`, `404`, `409`, `502`, `503` |
| Payment Service | `GET` | `http://localhost:8080/api/payments` | Yes (Bearer JWT) | `200 OK` | `401`, `503` |
| Payment Service | `GET` | `http://localhost:8080/api/payments/{id}` | Yes (Bearer JWT) | `200 OK` | `401`, `404` |
| Payment Service | `GET` | `http://localhost:8080/api/payments/booking/{bookingId}` | Yes (Bearer JWT) | `200 OK` | `401` |

---

## 13. Sample JSON Requests & Responses

### Login (`POST /api/auth/login`)
Request:
```json
{
  "username": "admin",
  "password": "Parking@123"
}
```
Response (`200 OK`):
```json
{
  "token": "<JWT_TOKEN>",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

### Create Slot (`POST /api/slots`)
Request:
```json
{
  "slotNumber": "A-101",
  "vehicleType": "CAR",
  "available": true
}
```
Response (`201 Created`):
```json
{
  "id": 1,
  "slotNumber": "A-101",
  "vehicleType": "CAR",
  "available": true
}
```

### Create Booking (`POST /api/bookings`)
Request:
```json
{
  "slotId": 1,
  "vehicleNumber": "AP16AB1234",
  "ownerName": "Test User"
}
```
Response (`201 Created`):
```json
{
  "id": 1,
  "slotId": 1,
  "vehicleNumber": "AP16AB1234",
  "ownerName": "Test User",
  "bookingTime": "2026-11-26T20:00:00",
  "status": "BOOKED"
}
```

### Create Simulated Payment (`POST /api/payments`)
Request:
```json
{
  "bookingId": 1,
  "amount": 100,
  "paymentMethod": "UPI"
}
```
Response (`201 Created`):
```json
{
  "id": 1,
  "bookingId": 1,
  "amount": 100.0,
  "paymentMethod": "UPI",
  "status": "SUCCESS",
  "paymentTime": "2026-11-26T20:01:00"
}
```

### Error Response Example (`409 Conflict` / `404 Not Found`)
```json
{
  "timestamp": "2026-11-26T14:30:00.000+00:00",
  "path": "/api/bookings",
  "status": 409,
  "error": "Conflict",
  "message": "Parking slot is not available"
}
```

---

## 14. JWT Authentication Instructions

1. Send `POST http://localhost:8080/api/auth/login` with JSON `{ "username": "admin", "password": "Parking@123" }`.
2. Copy the returned `token` value.
3. Add header `Authorization: Bearer <token>` to all `/api/slots/**`, `/api/bookings/**`, and `/api/payments/**` requests.
4. Requests without a token, with a malformed/invalid token, or with an expired token return `401 Unauthorized`.

---

## 15. Postman Testing Instructions

1. Open Postman and import:
   - Collection: `postman/Smart_Parking_Management_System.postman_collection.json`
   - Environment: `postman/Smart_Parking_Local.postman_environment.json`
2. Select the **Smart Parking Local Environment** in the top-right environment dropdown.
3. Run **1. Authentication & Security -> Login - Valid Credentials** first (its test script automatically saves `token`), or run the entire collection via **Collection Runner**.

---

## 16. Common Errors and Solutions

- **`401 Unauthorized` on Gateway:** Missing, invalid, or expired Bearer token. Re-run `/api/auth/login`.
- **`503 Service Unavailable` from Gateway or Booking/Payment Service:** Ensure Eureka (`8761`) is running first, wait 15–30 seconds for all services to register and refresh LoadBalancer caches, and confirm the target service is `UP` on `http://localhost:8761`.
- **PostgreSQL Connection Refused:** Confirm PostgreSQL is running on `localhost:5432`, database `soap-project` exists, and `DB_USERNAME`/`DB_PASSWORD` match.
- **`409 Conflict` on Booking/Slot/Payment:** Slot is already occupied, booking is already cancelled, slot number already exists, or payment is attempted on a `CANCELLED` booking.

---

## 17. Known Limitations

1. **Direct Backend Port Access Bypasses Gateway Security:** JWT authentication is enforced at the API Gateway (`8080`). Direct requests to `http://localhost:8081/api/slots`, `http://localhost:8082/api/bookings`, and `http://localhost:8083/api/payments` bypass Gateway JWT checks because the downstream services do not validate JWTs independently (and inter-service calls use Eureka directly). In production, backend ports should be firewalled behind the Gateway or protected with service-level token validation/mTLS.
2. **Simulated Payments:** `paymentservice` records simulated payment entries (`SUCCESS`) in PostgreSQL and does **not** integrate with any real payment gateway or transfer real money.
3. **Demo In-Memory User:** Authentication uses a single configured demo account (`app.jwt.demo-username` / `app.jwt.demo-password`) rather than a user database table.
4. **Shared Database:** `slotservice`, `bookingservice`, and `paymentservice` currently share the `soap-project` PostgreSQL database (separate tables per service).

---

## 18. Test Results

### Automated Unit & Integration Tests (`mvnw clean test`)
- `eurekaserver`: **1 passed, 0 failed**
- `slotservice`: **15 passed, 0 failed** (Controller MockMvc + Service unit tests + Spring Boot JPA/PostgreSQL 18.4 context load)
- `bookingservice`: **14 passed, 0 failed** (Controller MockMvc + Service unit/compensation tests + Spring Boot JPA/PostgreSQL 18.4 context load)
- `paymentservice`: **12 passed, 0 failed** (Controller MockMvc + Service unit tests + Spring Boot JPA/PostgreSQL 18.4 context load)
- `gatewayservice`: **9 passed, 0 failed** (WebTestClient JWT login, missing/fake/expired/valid token enforcement, OPTIONS preflight, route locator verification)

### Live End-to-End API & Integration Verification (via `http://localhost:8080`)
All 5 services started cleanly and registered in Eureka (`http://localhost:8761/eureka/apps` reported `SLOTSERVICE`, `BOOKINGSERVICE`, `PAYMENTSERVICE`, and `GATEWAYSERVICE`).

- **Authentication & Security:**
  - `POST /api/auth/login` (valid `admin` / `Parking@123`): `200 OK` (returned Bearer JWT, `expiresIn: 3600`)
  - `POST /api/auth/login` (invalid password): `401 Unauthorized`
  - `GET /api/slots` (no token / fake token / expired token): `401 Unauthorized`
  - `GET /api/slots` (valid token): `200 OK`
  - `OPTIONS /api/slots`: `200 OK`
- **Slot Service (`http://localhost:8080/api/slots`):**
  - Create slot (`POST`): `201 Created`; blank `slotNumber` (`POST`): `400 Bad Request`; duplicate `slotNumber` (`POST`): `409 Conflict`
  - Get all slots (`GET`), get by ID (`GET /1`): `200 OK`; nonexistent ID (`GET /999999`): `404 Not Found`
  - Update slot (`PUT /1`): `200 OK`
  - Mark unavailable (`PATCH /1/availability?available=false`): `200 OK`; mark already unavailable (`false` again): `409 Conflict`; restore available (`true`): `200 OK`
  - Delete slot (`DELETE /1`): `204 No Content`
- **Booking Service (`http://localhost:8080/api/bookings`):**
  - Book available slot (`POST`): `201 Created` (`status: BOOKED`), slot became `available: false`
  - Book occupied slot (`POST`): `409 Conflict`; book nonexistent slot (`POST` with `slotId: 999999`): `404 Not Found`
  - Get all bookings (`GET`), get by ID (`GET /1`): `200 OK`
  - Cancel booking (`PATCH /1/cancel`): `200 OK` (`status: CANCELLED`), slot restored to `available: true`
  - Cancel already-cancelled booking (`PATCH /1/cancel`): `409 Conflict`
- **Payment Service (`http://localhost:8080/api/payments`):**
  - Simulated payment for `BOOKED` booking (`POST`): `201 Created` (`status: SUCCESS`, `amount: 100.0`, `paymentMethod: UPI`)
  - Negative amount (`POST` with `amount: -10`): `400 Bad Request`
  - Nonexistent booking (`POST` with `bookingId: 999999`): `404 Not Found`
  - Cancelled booking (`POST` after cancellation): `409 Conflict`
  - Get all (`GET`), get by ID (`GET /1`), get by booking ID (`GET /booking/1`): `200 OK`
- **Direct Backend Port Security Limitation Verified:**
  - `GET http://localhost:8081/api/slots`, `GET http://localhost:8082/api/bookings`, `GET http://localhost:8083/api/payments` without JWT all returned `200 OK`, confirming JWT enforcement is at the API Gateway (`8080`) only.
