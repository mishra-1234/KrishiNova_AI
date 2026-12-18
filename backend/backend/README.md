# KrishiNova AI – Spring Boot Backend

Backend REST API for **KrishiNova AI** (SIH25044 – AI-Powered Crop Yield Prediction and Optimization).

---

## 1. Architecture & Package Structure

Layered Spring Boot architecture (`com.krishinova.backend`):

- `config` — HTTP `RestClient` timeout configuration.
- `controller` — REST endpoints (no business logic; `@AuthenticationPrincipal` & `@PreAuthorize`).
- `dto.request` / `dto.response` — Validated request payloads, paginated wrappers (`PageResponse`), and safe response DTOs (passwords never exposed).
- `entity` / `enums` — JPA entities mapped to PostgreSQL via Flyway migrations (`V1`–`V5`).
- `exception` — Domain exceptions and centralized `@RestControllerAdvice` (`GlobalExceptionHandler`).
- `repository` — Spring Data JPA repositories with ownership-scoped queries.
- `security` — Stateless JWT filter (`JwtAuthenticationFilter`), `JwtService` (HS256), `SecurityConfig`, `401`/`403` JSON handlers.
- `service` / `service.impl` — Business logic, ownership verification, `BigDecimal` financial calculations, and rule-based advisory fallbacks.
- `service.provider` — External integration interfaces for Python FastAPI AI, Weather API, Mandi Price API, and Multilingual AI Assistant.
- `util` — Email validation and shared farmer/farm lookup helpers.

---

## 2. Required Software

- **JDK 21+** (Project compiles with Maven `--release 21`; tested on JDK 24.0.1 / Maven 3.10.2 wrapper).
- **PostgreSQL 19** (`krishinova_db`).
- **Maven Wrapper** (`.\mvnw.cmd` included).
- Optional external providers: Python FastAPI AI service (`http://localhost:8000`), OpenWeather API key, Mandi market API.

---

## 3. PostgreSQL & Environment Variables

Create database `krishinova_db` in PostgreSQL, then configure `src/main/resources/application.properties` or environment variables (see `.env.example`):

| Variable | Description | Default |
|---|---|---|
| `DB_URL` | PostgreSQL JDBC URL | Configured in `application.properties` |
| `DB_USERNAME` | PostgreSQL username | Configured in `application.properties` |
| `DB_PASSWORD` | PostgreSQL password | Configured in `application.properties` |
| `JWT_SECRET` | HS256 signing secret (≥ 32 chars) | Dev fallback in `application.properties` |
| `JWT_EXPIRATION_SECONDS` | JWT lifetime in seconds | `86400` |
| `SWAGGER_ENABLED` | Enable dev Swagger paths | `true` |
| `AI_SERVICE_ENABLED` | Enable Python FastAPI calls | `false` |
| `AI_SERVICE_URL` | Python FastAPI base URL | `http://localhost:8000` |
| `AI_ASSISTANT_ENABLED` | Enable AI Assistant provider | `false` |
| `WEATHER_API_KEY` | OpenWeather API key | *(empty)* |
| `WEATHER_API_URL` | OpenWeather base URL | `https://api.openweathermap.org/data/2.5` |
| `MANDI_API_KEY` | Mandi market API key | *(empty)* |
| `MANDI_API_URL` | Mandi market base URL | *(empty)* |
| `APP_UPLOAD_DIR` | Disease image storage folder | `./uploads/disease` |

---

## 4. How to Run & Test

```powershell
cd "E:\KrishiNova AI\backend\backend"
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Server starts on **`http://localhost:8080`** (CORS enabled for `http://localhost:5173`).

---

## 5. Authentication & Security

- **Register (`POST /api/auth/register`)**: Public; always assigns `Role.FARMER`.
- **Login (`POST /api/auth/login`)**: Public; returns `data.accessToken` (`Bearer` JWT) with `userId`, `email`, and `role` claims.
- **Protected Requests**: Pass header `Authorization: Bearer <accessToken>`.
- **Role Separation**:
  - `/api/admin/**` requires `ROLE_ADMIN`.
  - `/api/farmer/**`, `/api/farms/**`, `/api/soil/**`, `/api/crop-cycles/**`, `/api/recommendations/**`, `/api/yield/**`, `/api/disease/**`, `/api/fertilizer/**`, `/api/planner/**`, `/api/finance/**`, `/api/irrigation/**`, `/api/reports/**` require `ROLE_FARMER` and enforce strict resource ownership.
- **Local Demo Limitation**: Passwords are stored and compared in plain text for local demonstration only (no BCrypt/Argon2). Replace with `PasswordEncoder` (BCrypt/Argon2) before production.

---

## 6. Complete API Reference

### Auth & Farmer Profile
- `POST /api/auth/register` — Register farmer (`201`)
- `POST /api/auth/login` — Login and get JWT (`200`)
- `GET /api/auth/profile` — Current authenticated user (`200`)
- `GET /api/farmer/profile` — Current farmer profile (`200`, `FARMER`)
- `PUT /api/farmer/profile` — Update fullName, phone, state, district, village (`200`, `FARMER`)

### Admin Management (`ADMIN` only)
- `GET /api/admin/dashboard` — Aggregate counts (`totalUsers`, `totalFarmers`, `totalAdmins`, `totalFarms`, `activeUsers`)
- `GET /api/admin/users` — List all users (passwords excluded)
- `GET /api/admin/users/{id}` — Get user details
- `PUT /api/admin/users/{id}/status` — Activate/deactivate user (`{"active": false}`; self-deactivation blocked)
- `GET /api/admin/farms` — Paginated list of all farms
- `GET /api/admin/farms/{id}` — Individual farm details

### Farm, Soil & Crops
- `POST/GET /api/farms`, `GET/PUT/DELETE /api/farms/{id}`
- `POST/GET /api/soil`, `GET /api/soil/farm/{farmId}`, `GET/PUT/DELETE /api/soil/{id}`
- `GET /api/crops`, `GET /api/crops/{id}` (master catalog seeded by Flyway `V3`)
- `POST/GET /api/crop-cycles`, `GET/PUT/DELETE /api/crop-cycles/{id}`

### Advisory & AI Integrations
- `POST /api/recommendations/crop`, `GET /api/recommendations`, `GET /api/recommendations/{id}` (calls Python FastAPI if enabled; otherwise uses clearly labelled `RULE_BASED_FALLBACK`)
- `POST /api/yield/predict`, `GET /api/yield/history`, `GET /api/yield/{id}` (uses connected ML service or `BASELINE_HEURISTIC_FALLBACK` with `predictionConfidence: null`)
- `POST /api/disease/detect` (multipart `image` ≤ 5 MB `.jpg/.png/.webp`, optional `farmId`, `cropName`; returns `503` if AI service unavailable), `GET /api/disease/history`, `GET /api/disease/{id}`
- `POST /api/fertilizer/recommend`, `GET /api/fertilizer/history`, `GET /api/fertilizer/{id}`
- `POST /api/irrigation/recommend`, `GET /api/irrigation/history`

### Weather, Mandi, Planner, Finance, Schemes, Notifications, Reports, Assistant
- `GET /api/weather/current?location=...`, `/forecast?location=...&days=5`, `/alerts?location=...` (`503` if `WEATHER_API_KEY` unset)
- `GET /api/mandi/prices`, `/prices/{cropName}`, `/markets` (`503` if no provider configured and no synced records)
- `POST/GET /api/planner/activities`, `GET/PUT/DELETE /api/planner/activities/{id}`
- `POST/GET /api/finance/expenses`, `PUT/DELETE /api/finance/expenses/{id}`, `POST/GET /api/finance/income`, `GET /api/finance/summary`
- `GET /api/schemes`, `GET /api/schemes/{id}`, `GET /api/schemes/search`
- `GET /api/notifications`, `GET /api/notifications/unread`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`, `DELETE /api/notifications/{id}`
- `GET /api/reports/farm-summary`, `/crop-summary`, `/financial-summary`, `/yield-summary`
- `POST /api/assistant/chat`, `GET /api/assistant/history` (`503` if AI assistant provider unavailable)

---

## 7. Example Requests & Responses

### Register (`POST /api/auth/register`)
```json
{
  "fullName": "Demo Farmer",
  "email": "farmer@example.com",
  "phone": "9876543210",
  "password": "<YOUR_PASSWORD>",
  "state": "Odisha",
  "district": "Ganjam",
  "village": "Brahmapur"
}
```

### Login (`POST /api/auth/login`)
```json
{
  "email": "farmer@example.com",
  "password": "<YOUR_PASSWORD>"
}
```
Response (`200 OK`):
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "<JWT_TOKEN>",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": {
      "id": 1,
      "fullName": "Demo Farmer",
      "email": "farmer@example.com",
      "role": "FARMER"
    }
  }
}
```

### Postman Collection
Import `postman/KrishiNova_AI_Backend.postman_collection.json` and set `baseUrl` (`http://localhost:8080`), `farmerToken`, and `adminToken`.
