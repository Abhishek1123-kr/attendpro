# AttendPro REST API Documentation

Base URL (local dev): `http://localhost:8080` (Android Emulator: `http://10.0.2.2:8080`)  
Interactive Swagger UI: `/swagger-ui.html`  
OpenAPI 3 Spec JSON: `/v3/api-docs`

All protected endpoints require header:
`Authorization: Bearer <accessToken>`

Standard Error Payload:
```json
{
  "timestamp": "2026-12-08T09:15:00Z",
  "status": 403,
  "code": "FORBIDDEN",
  "message": "Access is denied"
}
```

---

## 1. Authentication (`/api/v1/auth`)

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/login` | Public (Rate-limited) | Authenticate with `usernameOrEmail` & `password`; returns `accessToken`, `refreshToken`, `user` |
| `POST` | `/api/v1/auth/refresh` | Public | Rotate refresh token and issue new access + refresh tokens |
| `POST` | `/api/v1/auth/logout` | Authenticated | Revoke submitted refresh token |
| `GET` | `/api/v1/auth/me` | Authenticated | Return active user profile & assigned class/student/faculty scope |

---

## 2. Student Registry & ID Cards (`/api/v1/students`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/students` | `ADMIN`, `FACULTY`, `CR` | Paginated search (`classId`, `activeOnly`, `query`, `page`, `size`). CRs are strictly scoped to their assigned class. |
| `GET` | `/api/v1/students/{id}` | `ADMIN`, `FACULTY`, `CR`, `STUDENT` (self) | Fetch student details |
| `POST` | `/api/v1/students` | `ADMIN` | Register student; auto-generates opaque barcode (`AP-ID-...`) if omitted |
| `PUT` | `/api/v1/students/{id}` | `ADMIN` | Update student metadata or active/inactive status |
| `POST` | `/api/v1/students/{id}/replace-id-card` | `ADMIN` | Replace lost/damaged ID card barcode with mandatory reason & audit entry |
| `GET` | `/api/v1/students/{id}/id-card-history` | `ADMIN`, `FACULTY` | Fetch historical ID card replacements |
| `POST` | `/api/v1/students/import-csv` | `ADMIN` | Bulk import students from CSV (`fullName,enrollmentNumber,rollNumber,classId,semester,division,barcodeIdentifier`) |

---

## 3. Academics (`/api/v1/academics`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/academics/classes` | Authenticated | List active classes (CRs see only assigned class) |
| `POST` | `/api/v1/academics/classes/{classId}/assign-cr` | `ADMIN` | Assign an active `CR` user to a class |
| `GET` | `/api/v1/academics/class-subjects` | Authenticated | List class-subject mappings (`classId`, `mineOnly`) |

---

## 4. Classroom Attendance & Scanning (`/api/v1/attendance`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/api/v1/attendance/sessions` | `ADMIN`, `FACULTY` | Create a lecture session (`SCHEDULED` or `OPEN`) |
| `GET` | `/api/v1/attendance/sessions` | Authenticated | List lecture sessions (filterable by `classId`) |
| `POST` | `/api/v1/attendance/sessions/{sessionId}/open` | `ADMIN`, `FACULTY`, `CR` (assigned class) | Open a `SCHEDULED` session for scanning |
| `POST` | `/api/v1/attendance/sessions/{sessionId}/finalize` | `ADMIN`, `FACULTY` | Close an `OPEN` session and automatically mark unscanned students `ABSENT` |
| `POST` | `/api/v1/attendance/scan` | `ADMIN`, `FACULTY`, `CR` (assigned class) | Validate barcode against regex, student existence/active flag, class match, lecture OPEN status, and duplicates using `idempotencyKey` + DB unique constraint. Returns `ScanBarcodeResponse` (`MARKED_PRESENT`, `ALREADY_SCANNED`, `INVALID_BARCODE`, `UNKNOWN_STUDENT`, `INACTIVE_STUDENT`, `WRONG_CLASS`, `CLOSED_LECTURE`, `LOCKED_LECTURE`, `UNAUTHORIZED_CR`). |
| `POST` | `/api/v1/attendance/sync-batch` | `ADMIN`, `FACULTY`, `CR` | Reconcile offline Room-queued scans on server with idempotency deduplication |
| `POST` | `/api/v1/attendance/sessions/{sessionId}/correct` | `ADMIN`, `FACULTY` | Correct attendance with mandatory reason (blocked if `LOCKED` unless reopened by Admin) |
| `GET` | `/api/v1/attendance/sessions/{sessionId}` | `ADMIN`, `FACULTY`, `CR` | Full session summary: counts, records, and unmarked students |
| `GET` | `/api/v1/attendance/sessions/{sessionId}/absentees` | `ADMIN`, `FACULTY`, `CR` | Absent & unmarked students list |
| `GET` | `/api/v1/attendance/sessions/{sessionId}/export` | `ADMIN`, `FACULTY`, `CR` | Structured report: metadata, separate `presentRollNumbers`, `eventApprovedRollNumbers`, `absentRollNumbers`, `formattedShareText`, `csvContent` |
| `GET` | `/api/v1/attendance/history` | Authenticated | Filterable attendance history (students see only their own records) |

---

## 5. Event Attendance & Faculty Approvals (`/api/v1/events`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/events` | Authenticated | List college events with participant counts |
| `POST` | `/api/v1/events` | `ADMIN`, `FACULTY` | Create college event |
| `GET` | `/api/v1/events/{eventId}/participants` | `ADMIN`, `FACULTY`, `CR` | List event participants |
| `POST` | `/api/v1/events/{eventId}/participants` | `ADMIN`, `FACULTY`, `CR` (if enabled) | Submit event participants as `PENDING_REVIEW` |
| `POST` | `/api/v1/events/{eventId}/participants/import-csv` | `ADMIN`, `FACULTY`, `CR` (if enabled) | Bulk submit participant enrollment numbers from CSV |
| `GET` | `/api/v1/events/pending-approvals` | `ADMIN`, `FACULTY` | Queue of pending participant approvals |
| `POST` | `/api/v1/events/approve` | `ADMIN`, `FACULTY` | Approve (`EVENT_APPROVED`) or reject (`REJECTED_EVENT_REQUEST`) a participant for a specific lecture with **mandatory reason**. Self-approval by submitter/student is blocked. |
| `GET` | `/api/v1/events/history` | Authenticated | Event approval audit records |

---

## 6. Analytics, Notifications & Admin (`/api/v1/...`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/analytics/dashboard` | Authenticated | Subject-wise classroom vs effective %, monthly trends, low-attendance alert list |
| `GET` | `/api/v1/notifications` | Authenticated | Fetch user's in-app notifications |
| `POST` | `/api/v1/notifications/{id}/read` | Authenticated | Mark notification as read |
| `GET` | `/api/v1/admin/users` | `ADMIN` | List all user accounts |
| `POST` | `/api/v1/admin/users` | `ADMIN` | Create user account (BCrypt password hashing) |
| `PUT` | `/api/v1/admin/users/{userId}` | `ADMIN` | Update user role or activation state |
| `GET` | `/api/v1/admin/policy` | `ADMIN`, `FACULTY` | Read institutional attendance & lock policy |
| `PUT` | `/api/v1/admin/policy` | `ADMIN` | Update lock time, min threshold %, barcode regex, CR event policy |
| `GET` | `/api/v1/admin/audit-logs` | `ADMIN` | Paginated immutable audit logs |
| `POST` | `/api/v1/admin/sessions/{sessionId}/reopen` | `ADMIN` | Reopen a `LOCKED` session with mandatory audit reason |
| `POST` | `/api/v1/admin/lock-jobs/run` | `ADMIN` | Trigger the idempotent daily attendance lock immediately |
