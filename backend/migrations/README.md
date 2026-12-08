# AttendPro Flyway Migrations

Authoritative SQL migrations live on the Spring Boot classpath at:
`backend/src/main/resources/db/migration/`

- `V1__init_schema.sql` — Normalized MySQL 8 InnoDB schema containing all 18 core tables plus `student_id_card_history` and `lock_job_executions`.

No database credentials, API keys, or real student records are stored in SQL migration files.
