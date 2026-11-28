# Smart Parking Management System

A microservices-based **Smart Parking Management System** built with **Java 25**, **Spring Boot 4.1.2**, **Spring Cloud**, **Netflix Eureka**, **Spring Cloud Gateway (WebFlux)**, **JWT Authentication**, and **PostgreSQL 18.4**.

---

## 1. System Architecture

All client traffic enters through the **API Gateway** (`http://localhost:8080`), which validates JWT bearer tokens (except public auth endpoints) and routes requests via **Eureka Service Discovery** (`http://localhost:8761`) and **Spring Cloud LoadBalancer** to the downstream microservices.

```text
Client / Postman
       │
       │  HTTP + JWT Bearer Token
       ▼
┌──────────────────────────────────────────┐
│  API Gateway (gatewayservice :8080)      │
│  - POST /api/auth/login (Public)         │
│  - HS256 JWT Verification                │
│  - Eureka + LoadBalancer Routing         │
└───────┬────────────────┬─────────────────┘
        │                │
        ├────────────────┼──────────────────────┐
        ▼                ▼                      ▼
┌──────────────┐  ┌──────────────────┐  ┌───────────────────┐
│ Slot Service │  │ Booking Service  │  │ Payment Service   │
│ (:8081)      │◄─┤ (:8082)          │◄─┤ (:8083)           │
│ /api/slots   │  │ /api/bookings    │  │ /api/payments     │
└──────┬───────┘  └────────┬─────────┘  └─────────┬─────────┘
       │                   │                      │
       └───────────────────┼──────────────────────┘
                           ▼
               PostgreSQL 18.4 (`soap-project`)
                           ▲
       ┌───────────────────┴──────────────────────┐
       │  Eureka Discovery Server (:8761)         │
       │  Registers: SLOTSERVICE, BOOKINGSERVICE, │
       │  PAYMENTSERVICE, GATEWAYSERVICE          │
       └──────────────────────────────────────────┘
```

### Inter-Service Workflows
1. **Booking Creation (`Booking Service` → `Slot Service`)**:
   - Validates that the target slot exists (`GET http://slotservice/api/slots/{id}`) and `available == true`.
   - Saves the booking with status `BOOKED`, then calls `PATCH http://slotservice/api/slots/{id}/availability?available=false`.
   - If the slot reservation fails, Booking Service runs compensating rollback by deleting the newly created booking record and returning `409`, `502`, or `503`.
2. **Booking Cancellation (`Booking Service` → `Slot Service`)**:
   - Rejects already-cancelled bookings (`409 Conflict`).
   - Restores slot availability (`PATCH http://slotservice/api/slots/{id}/availability?available=true`) **before** persisting `status = "CANCELLED"`. If Slot Service fails or is unreachable, the booking remains `BOOKED`.
3. **Simulated Payment (`Payment Service` → `Booking Service`)**:
   - Validates amount (`> 0`) and payment method.
   - Verifies booking existence and active status (`status == "BOOKED"`) via `GET http://bookingservice/api/bookings/{id}`.
   - Rejects nonexistent (`404`) or cancelled (`409`) bookings and stores simulated payments with status `SUCCESS`.

---

## 2. Microservices Overview

| Service | Artifact / Package | Port | Eureka Application Name | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| **Eureka Server** | `eurekaserver` (`com.soa`) | `8761` | `EUREKA-SERVER` (standalone) | Service registry and discovery dashboard |
| **Slot Service** | `slotservice` (`com.soa`) | `8081` | `SLOTSERVICE` | Parking slot CRUD and availability management |
| **Booking Service** | `bookingservice` (`com.soa`) | `8082` | `BOOKINGSERVICE` | Booking creation, retrieval, and cancellation |
| **Payment Service** | `paymentservice` (`com.soa`) | `8083` | `PAYMENTSERVICE` | Simulated parking payment recording and lookup |
| **API Gateway** | `gatewayservice` (`com.soa`) | `8080` | `GATEWAYSERVICE` | Central routing, load balancing, and JWT security |

---

## 3. Technology Stack

- **Language:** Java 25
- **Frameworks:** Spring Boot `4.1.2`, Spring Cloud `2025.1.4` (`2025.1.2` for Gateway WebFlux)
- **Service Discovery & Routing:** Spring Cloud Netflix Eureka, Spring Cloud Gateway Server WebFlux, Spring Cloud LoadBalancer
- **Security:** Spring Security WebFlux + OAuth2 Resource Server JWT (`HS256`)
- **Database & ORM:** PostgreSQL `18.4`, Spring Data JPA / Hibernate
- **Build & Test:** Maven Wrapper (`./mvnw`), JUnit 5, Mockito, MockMvc, WebTestClient

---

## 4. Folder Structure

```text
SMART-PARKING-SYSTEM--main/
├── README.md
├── postman/
│   ├── Smart_Parking_Management_System.postman_collection.json
│   └── Smart_Parking_Local.postman_environment.json
├── eurekaserver/eurekaserver/
├── slotservice/slotservice/
├── bookingservice/bookingservice/
├── paymentservice/paymentservice/
└── gatewayservice/gatewayservice/
```

---

## 5. PostgreSQL Setup & Configuration

All three backend services connect to PostgreSQL using JPA/Hibernate (`spring.jpa.hibernate.ddl-auto=update`), preserving existing records across restarts.

### Default Local Configuration
- **JDBC URL:** `jdbc:postgresql://localhost:5432/soap-project`
- **Tables (auto-managed by Hibernate):** `parking_slot`, `parking_booking`, `parking_payment`
- **Configurable Environment Variables:**
  - `DB_URL` (default: `jdbc:postgresql://localhost:5432/soap-project`)
  - `DB_USERNAME` (default: `postgres`)
  - `DB_PASSWORD` (**required** — set via environment variable or git-ignored `application-local.properties`)
  - `EUREKA_INSTANCE_IP` (default: `127.0.0.1`)

### Safe Local Development Configuration (Without Committing Secrets)
No database passwords or JWT secrets are hardcoded in `application.properties`. Supply them locally using **either** approach:
- **Option A — Environment Variables (Terminal or STS Run Configuration):**
  ```bash
  export DB_PASSWORD="<your-postgres-password>"
  export JWT_SECRET="<32+-char-random-secret>"
  export JWT_DEMO_USERNAME="admin"
  export JWT_DEMO_PASSWORD="<your-local-demo-password>"
  ```
- **Option B — Git-ignored `application-local.properties`:**
  Each service imports `optional:classpath:application-local.properties,optional:file:./application-local.properties` (ignored by `.gitignore`). Create `application-local.properties` in the service directory (or `src/main/resources/`):
  - For `slotservice`, `bookingservice`, `paymentservice`:
    ```properties
    DB_PASSWORD=<your-postgres-password>
    ```
  - For `gatewayservice`:
    ```properties
    JWT_SECRET=<32+-char-random-secret>
    JWT_DEMO_PASSWORD=<your-local-demo-password>
    ```

### Create Database (If Setting Up a Fresh PostgreSQL Instance)
```sql
CREATE DATABASE "soap-project";
```
Or from terminal on macOS:
```bash
createdb -U postgres soap-project
```

---

## 6. Startup Order & Running on macOS

Start the services in the following exact order using separate terminal tabs/windows:

1. **Eureka Server (`8761`)**
   ```bash
   cd eurekaserver/eurekaserver
   ./mvnw spring-boot:run
   ```
   Verify dashboard at: `http://localhost:8761`

2. **Slot Service (`8081`)**
   ```bash
   cd slotservice/slotservice
   ./mvnw spring-boot:run
   ```

3. **Booking Service (`8082`)**
   ```bash
   cd bookingservice/bookingservice
   ./mvnw spring-boot:run
   ```

4. **Payment Service (`8083`)**
   ```bash
   cd paymentservice/paymentservice
   ./mvnw spring-boot:run
   ```

5. **API Gateway (`8080`)**
   ```bash
   cd gatewayservice/gatewayservice
   ./mvnw spring-boot:run
   ```

> **Note:** Wait ~30 seconds after all services start so Eureka and Spring Cloud LoadBalancer refresh their service caches.
> **Gateway URL:** `http://localhost:8080`
> **Eureka Dashboard:** `http://localhost:8761`

---

## 7. JWT Authentication

- **Login Endpoint (Public):** `POST http://localhost:8080/api/auth/login`
- **Required Environment Variables (or `application-local.properties`):**
  - `JWT_SECRET` (**required**, >= 32 characters for HS256)
  - `JWT_DEMO_USERNAME` (default: `admin`)
  - `JWT_DEMO_PASSWORD` (**required**)
  - `JWT_EXPIRATION_SECONDS` (default: `3600`)

### Login Request & Response
```json
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "<YOUR_CONFIGURED_JWT_DEMO_PASSWORD>"
}
```
Response (`200 OK`):
```json
{
  "token": "<GENERATED_JWT_TOKEN>",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

Use the token in all protected requests:
```http
Authorization: Bearer <GENERATED_JWT_TOKEN>
```

---

## 8. Complete API Reference (via Gateway `http://localhost:8080`)

### Authentication (`gatewayservice`)
| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | No | Authenticate and receive a Bearer JWT |

### Slot Service (`/api/slots/**` → `lb://SLOTSERVICE`)
| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/slots` | Yes | Create a new parking slot (`201`) |
| `GET` | `/api/slots` | Yes | Retrieve all parking slots (`200`) |
| `GET` | `/api/slots/{id}` | Yes | Retrieve a slot by ID (`200` / `404`) |
| `PUT` | `/api/slots/{id}` | Yes | Update slot number, vehicle type, and availability (`200`) |
| `PATCH` | `/api/slots/{id}/availability?available=true\|false` | Yes | Update slot availability (`200` / `409` if already unavailable) |
| `DELETE` | `/api/slots/{id}` | Yes | Delete a parking slot (`204`) |

#### Sample Slot JSON
```json
{
  "slotNumber": "A101",
  "vehicleType": "CAR",
  "available": true
}
```
Response (`201 Created`):
```json
{
  "id": 2,
  "slotNumber": "A101",
  "vehicleType": "CAR",
  "available": true
}
```

### Booking Service (`/api/bookings/**` → `lb://BOOKINGSERVICE`)
| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/bookings` | Yes | Create a booking for an available slot (`201`) |
| `GET` | `/api/bookings` | Yes | Retrieve all bookings (`200`) |
| `GET` | `/api/bookings/{id}` | Yes | Retrieve booking by ID (`200` / `404`) |
| `PATCH` | `/api/bookings/{id}/cancel` | Yes | Cancel a booking and restore slot availability (`200` / `409`) |

#### Sample Booking JSON
```json
{
  "slotId": 2,
  "vehicleNumber": "AP16AB1234",
  "ownerName": "Rahul Kumar"
}
```
Response (`201 Created`):
```json
{
  "id": 2,
  "slotId": 2,
  "vehicleNumber": "AP16AB1234",
  "ownerName": "Rahul Kumar",
  "bookingTime": "2026-11-26T20:11:03.4646382",
  "status": "BOOKED"
}
```

### Payment Service (`/api/payments/**` → `lb://PAYMENTSERVICE`)
| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/payments` | Yes | Create a simulated payment for an active (`BOOKED`) booking (`201`) |
| `GET` | `/api/payments` | Yes | Retrieve all payments (`200`) |
| `GET` | `/api/payments/{id}` | Yes | Retrieve payment by ID (`200` / `404`) |
| `GET` | `/api/payments/booking/{bookingId}` | Yes | Retrieve payments by booking ID (`200`) |

#### Sample Simulated Payment JSON
```json
{
  "bookingId": 3,
  "amount": 100,
  "paymentMethod": "UPI"
}
```
Response (`201 Created`):
```json
{
  "id": 2,
  "bookingId": 3,
  "amount": 100.0,
  "paymentMethod": "UPI",
  "status": "SUCCESS",
  "paymentTime": "2026-11-26T20:11:04.1133242"
}
```

#### Sample Error Response (`404` / `409` / `400` / `503`)
```json
{
  "timestamp": "2026-11-28T20:16:13.783289200Z",
  "status": 404,
  "error": "Not Found",
  "message": "Booking does not exist",
  "path": "/api/payments"
}
```

---

## 9. Postman Testing

1. Import `postman/Smart_Parking_Management_System.postman_collection.json` into Postman.
2. Import `postman/Smart_Parking_Local.postman_environment.json` and select **Smart Parking Local Environment**.
3. Set `demoPassword` in your local Postman environment to match your configured `JWT_DEMO_PASSWORD` (left blank in the exported file so no secrets are committed).
4. Run the collection using **Collection Runner** (in order `1` → `5`). The Login request automatically stores the returned JWT in `{{token}}` and subsequent requests reuse `Authorization: Bearer {{token}}`.

---

## 10. Automated Tests

Run Maven tests in each service directory (macOS):
```bash
./mvnw clean test
```
*(Requires PostgreSQL running locally on port `5432` for `@SpringBootTest` context tests.)*

### Latest Verified Automated Test Results
| Service | Command | Tests Run | Failures | Errors | Skipped | Status |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `eurekaserver` | `./mvnw clean package` | 1 | 0 | 0 | 0 | **PASS** |
| `slotservice` | `./mvnw clean package` | 15 | 0 | 0 | 0 | **PASS** |
| `bookingservice` | `./mvnw clean package` | 14 | 0 | 0 | 0 | **PASS** |
| `paymentservice` | `./mvnw clean package` | 12 | 0 | 0 | 0 | **PASS** |
| `gatewayservice` | `./mvnw clean package` | 9 | 0 | 0 | 0 | **PASS** |
| **Total** | | **51** | **0** | **0** | **0** | **ALL PASS** |

---

## 11. Known Limitations

1. **Gateway-Only JWT Enforcement:** JWT authentication is enforced at the **API Gateway** (`8080`). Direct requests to backend service ports (`8081`, `8082`, `8083`) bypass Gateway security and are not independently authenticated. In production, downstream services should either validate JWTs or be isolated on a private network/firewall accessible only from the Gateway.
2. **Simulated Payments:** Payment Service simulates transactions (`status = "SUCCESS"`) and does not integrate with an external payment processor.
3. **Shared Database:** `slotservice`, `bookingservice`, and `paymentservice` share the `soap-project` PostgreSQL database (`parking_slot`, `parking_booking`, `parking_payment`) rather than separate database schemas per service.
4. **Externalized Secrets Required:** `DB_PASSWORD`, `JWT_SECRET`, and `JWT_DEMO_PASSWORD` have no hardcoded fallbacks in `application.properties`; provide them via environment variables, `.env` (for Docker Compose), or a git-ignored `application-local.properties` file.

---

## 12. Common Errors & Solutions

- **Gateway returns `503 Service Unavailable` right after startup:** Wait 15–30 seconds for Eureka and LoadBalancer caches to refresh, and confirm all 4 client services are `UP` on `http://localhost:8761`.
- **Gateway returns `503` after Wi-Fi/network switch:** Services register with `eureka.instance.ip-address=${EUREKA_INSTANCE_IP:127.0.0.1}` so local IP changes do not break routing.
- **`401 Unauthorized` on API calls:** Ensure `Authorization: Bearer <token>` is present, not expired (`3600s` TTL), and obtained from `POST http://localhost:8080/api/auth/login`.
- **PostgreSQL connection error on startup:** Ensure PostgreSQL 18 is running on port `5432` and the `soap-project` database exists.
