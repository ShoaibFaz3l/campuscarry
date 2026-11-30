# CampusCarry

A city-to-campus student procurement marketplace. A student prepays a request
into escrow, another verified student ("helper") accepts it, buys the item in
the city, and hands it over on campus — funds only release once the requester
verifies the handover with a one-time code.

**Stack:** Spring Boot 3.3 (Java 21) + PostgreSQL 16 · React 18 + TypeScript + Vite + Tailwind CSS

---

## 1. Quick start (Local Development - No Docker Required)

### 1.1 Start the Backend
You can double-click [`run-backend.bat`](file:///c:/Users/HP/Downloads/campuscarry-complete_final/campuscarry/run-backend.bat) or run:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

- API Base URL: `http://localhost:8080/api/v1`
- Swagger UI Documentation: `http://localhost:8080/api/v1/docs/swagger-ui.html`

### 1.2 Start the Frontend
You can double-click [`run-frontend.bat`](file:///c:/Users/HP/Downloads/campuscarry-complete_final/campuscarry/run-frontend.bat) or run:

```powershell
cd frontend
npm run dev
```

- Frontend App: `http://localhost:5173`

---

## 2. Docker Setup (Optional for Later)

If you wish to use Docker later:

```bash
docker compose up --build
```

---

## 3. Demo credentials

All accounts use the passwords below. Every student account is already
**student-verified**, so you can explore the marketplace, escrow, chat, and
rating flows immediately without going through onboarding.

| Role    | Email                    | Password       | Notes                                             |
|---------|---------------------------|----------------|----------------------------------------------------|
| Admin   | `admin@campus.edu`        | `Admin@123`    | Access the Admin Dashboard at `/admin`             |
| Student | `student1@campus.edu`     | `Student@123`  | Trust score 95 — clean, top-rated track record     |
| Student | `student2@campus.edu`     | `Student@123`  | Trust score 88                                     |
| Student | `student3@campus.edu`     | `Student@123`  | Trust score 76 — just above the ₹1000+ helper gate |
| Student | `student4@campus.edu`     | `Student@123`  | Trust score 45 — below the ₹1000+ helper gate      |
| Student | `student5@campus.edu` ... `student15@campus.edu` | `Student@123` | Varied scores from 40–92; see `DataInitializer` for the full breakdown |

The seed data includes 12 requests across every stage of the lifecycle:

- **4 OPEN** — calculators, lab coats, an Arduino kit, and a textbook, all
  visible on the marketplace feed and ready to accept.
- **3 IN_TRANSIT** — already accepted, with a purchase receipt uploaded and
  an in-progress chat thread.
- **3 COMPLETED** — full lifecycle including a verified handover OTP log,
  released escrow, and mutual ratings between requester and helper.
- **2 DISPUTED** — escrow frozen, with sample evidence photos attached,
  ready for an admin to resolve from the Dispute Resolution Desk.

To try the **high-value trust gate** (Phase 5): log in as `student4` (score
45) and try accepting the Arduino kit request (₹1400 budget, requires a
score ≥ 70) — it should be rejected. Log in as `student1` (score 95) instead
and it will succeed.

---

## 4. Running the test suite

```bash
cd backend
mvn test
```

Three integration tests spin up a real PostgreSQL instance via
Testcontainers (Docker must be running) so that Postgres-specific behavior —
native enums, the atomic `UPDATE ... WHERE status = 'OPEN'` acceptance
query — is exercised exactly as in production, not approximated with H2:

- **`RequestAcceptanceConcurrencyTest`** — fires 5 threads at the same OPEN
  request simultaneously; asserts exactly one succeeds and the other four
  receive `RequestAlreadyAcceptedException`.
- **`EscrowPaymentFlowTest`** — walks checkout → simulated payment success
  (funds held) → full task lifecycle → OTP verification (funds released),
  asserting the escrow status and the helper's wallet balance at each stage.
- **`AuthSecurityTest`** — confirms an unverified student's accept attempt
  is rejected with `HelperNotVerifiedException`, and that an identical
  attempt from a verified student succeeds.

---

## 5. Project layout

```
campuscarry/
├── docker-compose.yml
├── backend/
│   ├── Dockerfile                  # Maven build -> Eclipse Temurin 21 JRE
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/campuscarry/
│       │   ├── auth/ user/ request/ task/ payment/ purchase/
│       │   ├── handover/ chat/ notification/ rating/ dispute/
│       │   ├── trust/ admin/ seed/ config/ common/
│       └── main/resources/
│           ├── application.yml
│           └── db/migration/       # V1 ... V6 Flyway migrations
└── frontend/
    ├── Dockerfile                  # Node build -> Nginx Alpine
    ├── nginx.conf
    └── src/
        ├── pages/ components/ hooks/ api/ types/ store/
```

## 6. Configuration reference

All backend configuration is environment-variable driven (see
`backend/src/main/resources/application.yml` for the full list and local
defaults). The ones most relevant to running this project:

| Variable | Default | Purpose |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | `localhost` / `5432` / `campuscarry` / `campuscarry_app` / `campuscarry_dev_pw` | Database connection |
| `JWT_SECRET` | dev placeholder — **override in any real deployment** | HS256 signing key, must be ≥ 32 bytes |
| `SEED_ENABLED` | `true` | Toggles `DataInitializer` demo-data seeding |
| `APP_CORS_ORIGINS` | `http://localhost` | Allowed frontend origin(s) |
| `STORAGE_PUBLIC_BASE_URL` | `http://localhost/api/v1/files` | Public URL prefix embedded in uploaded-file links |
| `RAZORPAY_KEY_ID` | empty | Razorpay Test Key ID (e.g. `rzp_test_...`) — activates real Razorpay Test Checkout |
| `RAZORPAY_KEY_SECRET` | empty | Razorpay Test Key Secret (**never exposed to frontend**) |
| `RAZORPAY_WEBHOOK_SECRET` | empty | Razorpay Webhook secret for verifying `X-Razorpay-Signature` |

Frontend build-time configuration (`frontend/Dockerfile` build arg /
`.env` for local dev):

| Variable | Default | Purpose |
|---|---|---|
| `VITE_API_BASE_URL` | `/api/v1` (Docker) / proxied via Vite (local dev) | Base URL the frontend calls for the API |
