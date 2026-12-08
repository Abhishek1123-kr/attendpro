# AttendPro System Architecture

## 1. High-Level Overview

AttendPro uses a strict **3-tier client-server architecture**:

```mermaid
flowchart LR
    A["Android App (Kotlin + Jetpack Compose + CameraX/ML Kit + Room)"] -->|HTTPS REST + JWT Bearer| B["Spring Boot 3 API (Java 21 + Spring Security + JPA + Flyway)"]
    B -->|JDBC / InnoDB Transactions| C["MySQL 8 Database (20 Normalized Tables)"]
```

- **Android never connects directly to MySQL.** All reads, writes, barcode verification, attendance locking, and RBAC checks execute on the Spring Boot backend.
- **Standalone Prototype Policy:** AttendPro generates one-tap copyable roll-number lists, Android ShareSheet payloads, CSVs, and PDFs for entry into the college's existing ERP portal rather than claiming unauthenticated direct ERP writes.

---

## 2. Backend Architecture (Spring Boot)

- **Packages (`com.attendpro`)**:
  - `config/`: `SecurityConfig` (stateless JWT, CORS, role URL matchers + `@EnableMethodSecurity`), `AppProperties`, `OpenApiConfig`, `DemoDataSeeder` (runs only when `attendpro.demo.enabled=true`).
  - `security/`: `JwtService` (HS256 signed short-lived access + rotating refresh tokens), `JwtAuthenticationFilter`, `RateLimitFilter` (token-bucket per IP on `/api/v1/auth/login`), `UserPrincipal`.
  - `entity/` & `repository/`: JPA entities mapped cleanly to Flyway `V1__init_schema.sql`.
  - `service/`:
    - `AttendanceService`: Validates barcode regex, student active state, class assignment, lecture `OPEN` status, and duplicates (`(lecture_session_id, student_id)` unique index + `idempotency_key` unique index).
    - `EventService`: Separate `EVENT_APPROVED` workflow with mandatory faculty reason, blocking self-approval.
    - `AttendanceLockService`: `@Scheduled(cron = "0 30 23 * * *", zone = "Asia/Kolkata")` executes daily at **11:30 PM IST**, idempotently recording `lock_job_executions`, closing/locking sessions, marking unscanned students `ABSENT`, and sending notifications. Also runs a catch-up sweep for missed prior dates.
    - `AuditLogService`: Writes immutable audit entries on login, student creation/ID replacement, attendance correction, event approvals, daily locks, and admin lock reopening.
  - `controller/`: Versioned REST controllers under `/api/v1/...`.

---

## 3. Android Architecture (Clean Architecture + MVVM)

- **Packages (`com.attendpro`)**:
  - `domain/model/`: Pure Kotlin domain models (`UserRole`, `ScanOutcome`, `AttendanceStatus`, `LectureStatus`, `ThemeMode`).
  - `data/local/`:
    - `SessionPreferences`: `EncryptedSharedPreferences` for JWT access/refresh tokens + `DataStore` for theme mode, onboarding state, server base URL, and configurable barcode pattern.
    - `AttendProDatabase` + `PendingScanDao` + `PendingScanEntity`: Room DB storing offline scans as `PENDING_SYNC` until reconciled via `/api/v1/attendance/sync-batch`.
  - `data/remote/`: Retrofit `AttendProApi`, OkHttp `AuthInterceptor` (auto-injects `Authorization` header and refreshes expired JWTs via `/api/v1/auth/refresh`), `DtoMappers`.
  - `data/repository/`: `AuthRepository`, `StudentRepository`, `AttendanceRepository`, `EventRepository`, `AdminAnalyticsRepository`.
  - `presentation/`:
    - `theme/`: Deep Navy (`#080D24`), Indigo (`#4F46E5`), Purple (`#9333EA`), Success Green, Warning Amber, Error Red, Pending Blue across Light and Dark Material 3 color schemes.
    - `viewmodel/`: `MainViewModel`, `AttendanceViewModel`, `ManagementViewModel`, `AttendProViewModelFactory`.
    - `screens/` & `navigation/`: 24 complete Jetpack Compose screens with edge-to-edge system bar handling, CameraX + ML Kit continuous barcode analyzer with debounce, supervised student photo verification, and `ExportUtils` (Clipboard, ShareSheet, CSV, Android `PdfDocument`).

---

## 4. Barcode Scanning Sequence

```mermaid
sequenceDiagram
    participant CR as CR / Faculty
    participant Cam as CameraX + ML Kit
    participant App as AttendanceRepository
    participant API as Spring Boot /attendance/scan
    participant DB as MySQL 8 (InnoDB)

    CR->>Cam: Point camera at Student ID Card
    Cam-->>App: Raw barcode (debounced)
    App->>API: POST /scan (lectureSessionId, barcode, idempotencyKey)
    alt Online & Valid
        API->>DB: Verify student active, class match, lecture OPEN, unique constraint
        DB-->>API: Persist PRESENT_SCANNED + server timestamp
        API-->>App: MARKED_PRESENT + Student photo/details
        App-->>CR: Green ScanSuccessScreen (Verify photo visually)
    else Duplicate Scan
        API-->>App: ALREADY_SCANNED + original timestamp
        App-->>CR: Yellow DuplicateScanScreen
    else Network Unavailable
        App->>App: Save PendingScanEntity (PENDING_SYNC) in Room DB
        App-->>CR: Blue Pending Sync Notice
    end
```
