-- =============================================================================
-- AttendPro MySQL 8 Database & Least-Privilege User Setup
-- IMPORTANT: Replace <REPLACE_WITH_STRONG_PASSWORD> before executing!
-- Do NOT commit real passwords to version control.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS attendpro
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'attendpro_app'@'localhost'
  IDENTIFIED BY '<REPLACE_WITH_STRONG_PASSWORD>';

CREATE USER IF NOT EXISTS 'attendpro_app'@'127.0.0.1'
  IDENTIFIED BY '<REPLACE_WITH_STRONG_PASSWORD>';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
  ON attendpro.* TO 'attendpro_app'@'localhost';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
  ON attendpro.* TO 'attendpro_app'@'127.0.0.1';

FLUSH PRIVILEGES;
