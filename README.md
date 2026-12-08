# AttendPro — Scan • Verify • Track

AttendPro is a full-stack college classroom and event attendance management system built with **Kotlin / Jetpack Compose (Android)**, **Java / Spring Boot 3**, and **MySQL 8 + Flyway**.

> **Standalone Prototype Disclaimer:** AttendPro is designed as a standalone college project and institutional integration prototype. It does **not** directly modify or bypass the college's official legacy ERP portal; instead, it provides one-tap roll-number copy, Android ShareSheet sharing, CSV export, and PDF report generation until official institutional API access is granted.

---

## Core Capabilities

- **Official Student ID Barcode Scanning (CameraX + ML Kit)**:
  - CRs and faculty scan student ID barcodes (`QR`, `Code128`, `Code39`, etc.) with configurable regex validation and opaque ID card tokens (`AP-ID-...`).
  - Server-authoritative validation checks student existence, active status, class match, lecture `OPEN` status, and duplicates using idempotency keys + MySQL unique constraints.
  - Displays student photograph alongside roll number and enrollment number for supervised visual verification.
  - Offline scans queue into Room DB (`PENDING_SYNC`) and synchronize via `/api/v1/attendance/sync-batch` when connectivity returns.
- **Role-Based Access Control (Enforced on Backend)**:
  - `ADMIN`: Manage students, faculty, subjects, classes, CR assignments, events, user accounts, institutional policies, immutable audit logs, and reopen locked sessions with mandatory reason.
  - `FACULTY`: Manage lectures, scan IDs, review/approve or reject event attendance with mandatory reason, view analytics, and correct records with audit reason.
  - `CR`: Scoped strictly to assigned class; scan student IDs, inspect present/absent lists, submit event participant lists (cannot self-approve), and one-tap export roll numbers.
  - `STUDENT`: View classroom vs event attendance separately, subject-wise percentages, notifications, and digital ID card details.
- **Automated Daily 11:30 PM IST Attendance Locking**:
  - Scheduled job (`Asia/Kolkata`) idempotently locks eligible sessions, marks unscanned students `ABSENT`, and logs audit trails.

---

## Project Structure

```
atteandence app/
├── android/                          # Kotlin, Jetpack Compose, Material 3, CameraX, ML Kit, Room, Retrofit
├── backend/                          # Java 21, Spring Boot 3.5.7, Spring Security + JWT, JPA, Flyway
│   └── src/main/resources/db/migration/V1__init_schema.sql
├── docs/
│   ├── DATABASE_SCHEMA.md
│   ├── API_DOCUMENTATION.md
│   ├── ARCHITECTURE.md
│   └── SETUP_GUIDE.md
├── scripts/
│   ├── setup-mysql.sql
│   └── run-backend-dev.ps1
├── .env.example
└── PROJECT_STATUS_AND_OWNER_TASKS.txt
```

---

## Documentation
- [Database Schema & ER Diagram](docs/DATABASE_SCHEMA.md)
- [REST API Reference](docs/API_DOCUMENTATION.md)
- [System Architecture](docs/ARCHITECTURE.md)
- [Setup & Run Guide](docs/SETUP_GUIDE.md)
