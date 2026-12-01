# FitTrack

[![CI Build](https://github.com/Madara613/fittrack/actions/workflows/ci.yml/badge.svg)](https://github.com/Madara613/fittrack/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](https://opensource.org/licenses/MIT)
[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.4.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React 19](https://img.shields.io/badge/React-19-blue.svg)](https://react.dev/)
[![Tailwind CSS v4](https://img.shields.io/badge/Tailwind-v4-38bdf8.svg)](https://tailwindcss.com/)

FitTrack is a modern, full-stack fitness tracking web application designed to help athletes monitor workouts, set personal targets, track weight trends, and maintain daily accountability. Built with a responsive single-page React architecture and an enterprise-grade Spring Boot 3 RESTful backend, FitTrack enables users to log workouts, track caloric burn and active minutes, monitor body weight progress over time, visualize weekly target completion, and manage personal biometric data with automated BMI computation.

---

## 🌐 Live Demo & Deployment Links

- **Live Application**: [https://fittrack-nu-steel.vercel.app](https://fittrack-nu-steel.vercel.app)
- **Production Backend API**: [https://fittrack-api.onrender.com](https://fittrack-api.onrender.com) *(Health check: `/api/health`)*
- **Demo Credentials**:
  - **Email**: `test@test.com`
  - **Password**: `test1234`
- **Deployment Documentation**: See [docs/DEPLOYMENT.md](file:///c:/Users/Prince/Desktop/fittrack/docs/DEPLOYMENT.md) for complete step-by-step instructions covering Supabase Session Pooler setup, Render Docker backend hosting, Vercel frontend hosting, and uptime monitoring.

> [!NOTE]
> The backend is hosted on Render's free tier. If the instance has been idle for more than 15 minutes, the initial request may take up to a minute while the container wakes up. FitTrack's frontend includes an automatic cold-start detector that notifies you during spin-up.

---

## ✨ Features

- **JWT Authentication & Security**: Stateless authentication with JSON Web Tokens (JWT), BCrypt password hashing, and role-based route protection.
- **Workout Tracking (CRUD)**: Create, view, update, and delete workout sessions with metrics for exercise type, sets, reps, duration (minutes), calories burned, and dates.
- **Body Weight Progress Trend**: Dedicated progress check-in tracking with a responsive SVG line chart visualizing weight changes over time and calculating overall weight delta.
- **Weekly Target Commitment**: Live visual progress bar calculating workouts completed in the current calendar week against the user's custom profile target.
- **Athlete Profile & Biometrics**: Personal metrics tracking (height, weight, goal weight, weekly sessions) with real-time Body Mass Index (BMI) computation and health category classification.
- **Enterprise Connection Pooling**: Robust HikariCP connection management configured for free-tier cloud containers behind the Supabase Session Pooler.
- **Sanitized Exception Handling**: Safe, structured error responses that never leak raw SQL, database hostnames, or internal stack traces to client callers.
- **Responsive Dark Theme**: Polished dark fitness aesthetic (`#0B0B0F`) with orange-red gradient accents (`#FF4D4D` to `#FF7A45`), accessible contrast (WCAG AA), and touch targets $\ge 44$px.

---

## 🛠️ Tech Stack

### Frontend
- **Framework**: [React 19](https://react.dev/)
- **Build Tool**: [Vite 8](https://vitejs.dev/)
- **Styling**: [Tailwind CSS v4](https://tailwindcss.com/)
- **Icons**: [Lucide React](https://lucide.dev/)
- **Routing**: [React Router v7](https://reactrouter.com/)
- **Linter**: [Oxlint](https://oxc.rs/)

### Backend
- **Language**: [Java 21 (LTS)](https://www.oracle.com/java/)
- **Framework**: [Spring Boot 3.4.3](https://spring.io/projects/spring-boot)
- **Security**: [Spring Security 6](https://spring.io/projects/spring-security) with stateless JWT filter
- **Data & Persistence**: [Spring Data JPA](https://spring.io/projects/spring-data-jpa) & Hibernate 6
- **Connection Pool**: [HikariCP](https://github.com/brettwooldridge/HikariCP)
- **Build & Dependency Management**: Apache Maven (Wrapper included)

### Database & Cloud Infrastructure
- **Database**: [PostgreSQL](https://www.postgresql.org/) hosted on [Supabase](https://supabase.com/) via Supavisor Session Pooler (port 5432)
- **Backend Hosting**: [Render](https://render.com/) (multi-stage Docker container on Eclipse Temurin JRE 21)
- **Frontend Hosting**: [Vercel](https://vercel.com/) (Single Page Application with route rewrites)
- **Continuous Integration**: [GitHub Actions](https://github.com/features/actions) (automated test, lint, and build on push/PR)

---

## 📁 Project Structure

```text
fittrack/
├── .github/workflows/ci.yml                     # Continuous integration pipeline for backend & frontend
├── docs/DEPLOYMENT.md                           # End-to-end production deployment guide
├── backend/
│   ├── Dockerfile                               # Multi-stage Docker container build (JDK 21 compile -> JRE 21 run)
│   ├── pom.xml                                  # Maven dependencies, plugins, and Java 21 build definition
│   ├── .env.example                             # Environment variable template with safe placeholder values
│   └── src/
│       ├── main/java/com/fittrack/config/       # Security, CORS, and web application configurations
│       ├── main/java/com/fittrack/controller/   # REST API controllers exposing HTTP endpoints
│       ├── main/java/com/fittrack/dto/          # Request and response data transfer objects
│       ├── main/java/com/fittrack/entity/       # JPA domain entities mapped to PostgreSQL tables
│       ├── main/java/com/fittrack/exception/    # Custom domain exceptions and global REST advice handler
│       ├── main/java/com/fittrack/repository/   # Spring Data JPA interfaces for data access operations
│       ├── main/java/com/fittrack/security/     # JWT authentication filter, token provider, and user details
│       ├── main/java/com/fittrack/service/      # Transactional business logic and domain operations
│       ├── main/resources/                      # Application properties and database connection pooling config
│       └── test/                                # JUnit 5 integration and unit tests (isolated in-memory H2)
└── frontend/
    ├── index.html                               # HTML entry point with Plus Jakarta Sans typography
    ├── package.json                             # Node.js dependencies, scripts (dev, build, lint)
    ├── vercel.json                              # SPA client-side route rewrite rules for Vercel
    ├── vite.config.js                           # Vite configuration with React and Tailwind CSS plugins
    ├── .env.example                             # Frontend environment variables template
    └── src/
        ├── api/                                 # Centralized fetch client with 90s timeout and endpoints
        ├── components/                          # Reusable UI widgets: charts, progress bars, alerts, skeletons
        ├── context/                             # React authentication context and custom hooks
        ├── hooks/                               # Custom React hooks (e.g. cold-start wakeup detector)
        ├── pages/                               # View pages: AuthPage, DashboardPage, ProfilePage
        └── utils/                               # Helper functions and JWT decoding utilities
```

---

## 🗄️ Database Design

FitTrack uses a relational PostgreSQL schema. All relationships are strictly enforced with foreign keys, cascading rules, and unique constraints.

```mermaid
erDiagram
    USERS ||--o| PROFILES : "has profile"
    USERS ||--o{ WORKOUTS : "logs"
    USERS ||--o{ PROGRESS_LOGS : "records"

    USERS {
        bigint id PK "Identity Autoincrement"
        varchar name "Full Name"
        varchar email UK "Unique Login Email"
        varchar password "BCrypt Hash"
    }

    PROFILES {
        bigint id PK "Identity Autoincrement"
        bigint user_id FK "Unique Foreign Key to USERS(id)"
        double height "Height in centimeters"
        double weight "Current weight in kg"
        double goal_weight "Target weight in kg"
        integer weekly_target "Target workout sessions/week"
    }

    WORKOUTS {
        bigint id PK "Identity Autoincrement"
        bigint user_id FK "Foreign Key to USERS(id)"
        varchar type "Exercise name / category"
        integer sets "Completed sets"
        integer reps "Reps per set"
        integer duration_minutes "Duration in minutes"
        integer calories "Calories burned (kcal)"
        date date "Workout session date"
    }

    PROGRESS_LOGS {
        bigint id PK "Identity Autoincrement"
        bigint user_id FK "Foreign Key to USERS(id)"
        double weight "Weight check-in (kg)"
        date date "Check-in date"
    }
```

### Table Relationships:
1. **`users` $\rightarrow$ `profiles` (One-to-One)**: Every registered user has an optional unique profile storing physical metrics and weekly targets.
2. **`users` $\rightarrow$ `workouts` (One-to-Many)**: A user can log multiple workout sessions over time, ordered in reverse-chronological order.
3. **`users` $\rightarrow$ `progress_logs` (One-to-Many)**: A user can log recurring body weight check-ins, ordered chronologically to render progress trends.

---

## 🎨 UI/UX and Responsiveness

FitTrack’s user interface is crafted to evoke an athletic, high-energy focus while maintaining strict accessibility and responsive fluid layouts across all device form factors:

### Design Choices & Colour Palette
- **Primary Background**: Deep obsidian black (`#0B0B0F`) preventing visual fatigue during late-night gym sessions.
- **Card Panels**: Elevated carbon surfaces (`#1C1C22` and `#121217`) with subtle border highlights (`rgba(255, 255, 255, 0.08)`).
- **Brand Accents**: Vibrant flame-orange gradient (`#FF4D4D` to `#FF7A45`) used on primary interactive elements, active states, and metric trendlines.
- **Secondary & Text Contrast**: Secondary text is set to `#A1A1AA` (neutral gray) and `#D1D5DB` (light gray), delivering a contrast ratio $> 5.5:1$ meeting WCAG AA accessibility standards.
- **Interactive Focus Rings**: Every button, input, and link includes high-visibility keyboard focus rings (`focus-visible:ring-2 focus-visible:ring-[#FF4D4D]`).
- **Touch Target Assurance**: All interactive touch targets (buttons, modal close triggers, delete icons, password toggles) are explicitly sized to at least **44px $\times$ 44px** (`min-h-[44px]`).

### Responsive Layout Reflow
- **Small Mobile Phones (360px)**: 1-column layout for dashboard stat cards and workout records; compact headers and full-width modal forms.
- **Standard Phones (390px+) & Tablets (768px)**: 2-column grid reflow for stat metrics and workout cards (`min-[380px]:grid-cols-2`); modal form inputs pair side-by-side.
- **Desktop (1024px & 1440px)**: 4-column reflow for metric cards and recent workouts (`lg:grid-cols-4`); profile page expands into a 2-column form alongside a 1-column biometrics sidebar.

---

## 🔌 API Endpoints

All protected endpoints require an `Authorization: Bearer <JWT_TOKEN>` HTTP header.

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/auth/signup` | Public | Register a new user account with name, email, and password |
| `POST` | `/auth/login` | Public | Authenticate user credentials and receive JWT bearer token |
| `GET` | `/api/health` | Public | Service health check endpoint (probed by Render and uptime monitors) |
| `GET` | `/workouts` | Protected | List all logged workouts for the authenticated user |
| `POST` | `/workouts` | Protected | Record a new workout session (type, sets, reps, duration, calories, date) |
| `GET` | `/workouts/{id}` | Protected | Retrieve details of a specific workout owned by the user |
| `PUT` | `/workouts/{id}` | Protected | Update an existing workout session owned by the user |
| `DELETE` | `/workouts/{id}` | Protected | Delete a workout session owned by the user |
| `GET` | `/profile` | Protected | Retrieve physical metrics and weekly target for the authenticated user |
| `PUT` | `/profile` | Protected | Update profile measurements and goals (height, weight, goalWeight, weeklyTarget) |
| `GET` | `/progress` | Protected | List historical body weight logs ordered chronologically by date |
| `POST` | `/progress` | Protected | Record a new body weight progress check-in (weight, date) |

---

## 🗄️ Database Connectivity and Pooling

FitTrack connects to PostgreSQL (hosted on Supabase) through an enterprise-grade **HikariCP** connection pool configured for memory-constrained cloud environments (such as Render's 512 MB free tier instance) behind a session connection pooler:

- **Pool Name (`spring.datasource.hikari.pool-name` / `HIKARI_POOL_NAME`)**: Defaults to `FitTrackHikariPool`. Uniquely identifies the pool in application logs, health metrics, and thread dumps.
- **Maximum Pool Size (`spring.datasource.hikari.maximum-pool-size` / `HIKARI_MAX_POOL_SIZE`)**: Defaults to `5`. Capped at 5 connections to prevent memory exhaustion on 512 MB containers and avoid exceeding Supabase session pooler connection limits.
- **Minimum Idle (`spring.datasource.hikari.minimum-idle` / `HIKARI_MIN_IDLE`)**: Defaults to `2`. Keeps 2 warm connections available for instant response without consuming unnecessary RAM during quiet periods.
- **Connection Timeout (`spring.datasource.hikari.connection-timeout` / `HIKARI_CONNECTION_TIMEOUT`)**: Defaults to `30000` (30 seconds). Fails fast if a connection cannot be acquired within 30 seconds to prevent application threads from hanging indefinitely.
- **Idle Timeout (`spring.datasource.hikari.idle-timeout` / `HIKARI_IDLE_TIMEOUT`)**: Defaults to `300000` (5 minutes). Retires idle connections exceeding `minimum-idle` after 5 minutes, freeing database server resources.
- **Max Lifetime (`spring.datasource.hikari.max-lifetime` / `HIKARI_MAX_LIFETIME`)**: Defaults to `1200000` (20 minutes). Retires connections after 20 minutes, deliberately shorter than the Supabase pooler's idle drop threshold to eliminate broken socket errors.
- **Keepalive Time (`spring.datasource.hikari.keepalive-time` / `HIKARI_KEEPALIVE_TIME`)**: Defaults to `300000` (5 minutes). Periodically pings idle connections every 5 minutes (shorter than `max-lifetime`) to prevent cloud firewalls and NAT proxies from dropping quiet TCP connections.
- **Leak Detection Threshold (`spring.datasource.hikari.leak-detection-threshold` / `HIKARI_LEAK_DETECTION_THRESHOLD`)**: Defaults to `20000` (20 seconds). Logs a warning with a stack trace whenever a borrowed connection is not returned to the pool within 20 seconds, catching connection leaks early.

All service queries run within transactional boundaries (`@Transactional` with `readOnly = true` on query methods). Database and connection exceptions are wrapped into custom `DataAccessFailureException` instances and sanitized by `GlobalExceptionHandler` into safe HTTP 503 / 409 responses, ensuring raw SQL queries, stack traces, and database host details never leak to API clients.

---

## 🧪 Testing

FitTrack maintains comprehensive test coverage across both backend and frontend layers to guarantee reliability, data integrity, and strict environment isolation.

### 1. In-Memory H2 Database Safety & Isolation
- **Impossible to Hit Real Database**: Every `@SpringBootTest` class overrides datasource properties inline with `@SpringBootTest(properties = { "spring.datasource.url=jdbc:h2:mem:testdb;...", ... })`, preventing system environment variables (such as `SPRING_DATASOURCE_URL`) from inadvertently pointing tests to the production database.
- **Database Safety Guard**: A dedicated test component (`DatabaseSafetyChecker`) runs before the test application context initializes and asserts that the active datasource URL begins with `jdbc:h2:`. If an external URL is detected, the test runner immediately fails.

### 2. Backend Test Suite (66 Total Tests)
- **`AuthControllerTest` (8 tests)**: Registration validation, duplicate email conflict handling, login success/failure, public health endpoint.
- **`WorkoutControllerTest` (10 tests)**: User-scoped workout CRUD, unauthorized modification checks, cross-user privacy isolation.
- **`ProfileControllerTest` (4 tests)**: Profile retrieval, metric update validation, authenticated user scoping.
- **`ProgressControllerTest` (7 tests)**: Weight check-in creation, chronological date sorting, positive weight validation, user data isolation.
- **`GlobalExceptionHandlerTest` (14 tests)**: Validation errors, 409 conflict mapping, 503 database failure sanitization, 401 unauthorized handling.
- **`Service Exception Tests` (16 tests across AuthService, WorkoutService, ProfileService, ProgressService)**: Repository failure wrapping into custom `DataAccessFailureException` with SLF4J logging.
- **`DatabaseSafetyCheckerTest` (3 tests)**: Datasource URL safety assertion verification.
- **`CorsConfigTest` (2 tests)** & **`BackendApplicationTests` (2 tests)**: Context bootstrapping and CORS header policy verification.

### Running Backend Tests:
```bash
cd backend
./mvnw test        # Linux / macOS
.\mvnw.cmd test    # Windows
```

### Running Frontend Linter and Production Build:
```bash
cd frontend
npm run lint       # Runs Oxlint (0 errors, 0 warnings)
npm run build      # Produces optimized production bundle in dist/
```

### Continuous Integration (CI)
Every commit and pull request triggers [`.github/workflows/ci.yml`](file:///c:/Users/Prince/Desktop/fittrack/.github/workflows/ci.yml) to execute:
1. Backend test suite (`./mvnw test`) under JDK 21.
2. Frontend dependency verification (`npm ci`).
3. Frontend linting (`npm run lint`).
4. Production bundle build (`npm run build`).

---

## 📈 Review 1 Feedback & Improvements

During the initial milestone review, key feedback areas were identified and systematically resolved:

| Feedback Area | Issue Identified | Implemented Solution |
|---|---|---|
| **Test Database Safety** | Tests were vulnerable to hitting production database if env vars were set | Configured inline H2 datasource properties on all test suites and built `DatabaseSafetyChecker` to abort immediately if a non-H2 URL is detected. |
| **Connection Pooling & Stability** | Default pooling risked memory exhaustion on 512 MB instances behind Supabase pooler | Explicitly tuned 8 HikariCP parameters (capped pool at 5, keepalive ping at 5m, lifetime at 20m) with environment variable overrides and documented rationale. |
| **Error Sanitization** | Raw database and SQL exceptions were leaking to API callers | Implemented custom `DataAccessFailureException` service wrapping, SLF4J logging, and mapped database errors to sanitized HTTP 503/409 responses with zero SQL leaks. |
| **Frontend UI/UX & Responsiveness** | Layouts cramped on small phones; long cold-starts appeared broken | Audited layouts across 360px–1440px with responsive 1/2/4-column reflow; added 4-second cold-start notice, 90s request timeout, shimmer skeletons, and $\ge 44$px touch targets. |
| **Progress & Accountability** | Users had no visual feedback on body weight progression or weekly consistency | Added `POST /progress` and `GET /progress` endpoints, interactive SVG weight progress line chart with check-in form, and weekly workout target tracker. |

---

## 👥 Team and Contributions

| Team Member | Role | Key Contributions & Responsibilities |
|---|---|---|
| [Member 1 Name] | Full-Stack Developer | Backend REST API architecture, Spring Security JWT authentication, database entities & HikariCP pooling, test suite implementation |
| [Member 2 Name] | Frontend Developer | React 19 single-page UI, responsive Tailwind CSS layouts, SVG line chart, client-side validation, accessibility compliance |
| [Member 3 Name] | DevOps / Database Engineer | Supabase Session Pooler configuration, Render Docker containerization, Vercel deployment, GitHub Actions CI pipeline |
| [Member 4 Name] | QA / Documentation Lead | Integration testing on H2, documentation authoring (DEPLOYMENT.md), review feedback tracking, error handling validation |

---

## 💻 Run Locally

### Prerequisites
- **Java Development Kit (JDK)**: Version 21 or newer
- **Node.js**: Version 18+ and `npm`
- **PostgreSQL**: Local instance or remote database (e.g., Supabase)

### 1. Backend Setup
```bash
cd backend
cp .env.example .env
# Edit .env with your local or Supabase database credentials
./mvnw spring-boot:run        # Linux / macOS
.\mvnw.cmd spring-boot:run    # Windows
```
Backend will start on `http://localhost:8080`.

### 2. Frontend Setup
```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```
Frontend client will start on `http://localhost:5173`.
