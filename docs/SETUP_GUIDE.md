# AttendPro Setup & Execution Guide

## 1. Prerequisites
- **Java**: JDK 21+ (Android Studio JBR 25 at `D:\Applications\Android studio\jbr` is verified and supported)
- **Database**: MySQL 8.0+ running on port `3306`
- **Android**: Android Studio Ladybug/Narwhal or newer with Android SDK 37 (`minSdk 26`)

---

## 2. Configure MySQL 8
1. Open MySQL CLI or Workbench as `root` / DBA user.
2. Edit `scripts/setup-mysql.sql` and replace `<REPLACE_WITH_STRONG_PASSWORD>` with a strong password.
3. Run:
   ```powershell
   mysql -u root -p < "D:\atteandence app\scripts\setup-mysql.sql"
   ```
4. Copy `.env.example` to `.env` in the workspace root (`D:\atteandence app\.env`) and set:
   - `DB_USERNAME=attendpro_app`
   - `DB_PASSWORD=<your chosen password>`
   - `JWT_SECRET=<at least 64 random characters>`
   - `ATTENDPRO_DEMO_DEFAULT_PASSWORD=<your chosen dev password>`

> **Note:** Flyway automatically applies `backend/src/main/resources/db/migration/V1__init_schema.sql` on first Spring Boot startup.

---

## 3. Run the Spring Boot Backend
Option A (PowerShell helper script):
```powershell
cd "D:\atteandence app"
.\scripts\run-backend-dev.ps1
```

Option B (Manual Gradle):
```powershell
cd "D:\atteandence app\backend"
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:DB_USERNAME = "attendpro_app"
$env:DB_PASSWORD = "<your-db-password>"
$env:JWT_SECRET = "<your-64-char-secret>"
$env:ATTENDPRO_DEMO_DEFAULT_PASSWORD = "<your-dev-demo-password>"
.\gradlew.bat bootRun
```

Once running:
- Health / Swagger UI: `http://localhost:8080/swagger-ui.html`
- Backend Integration Tests (uses embedded H2 MySQL-mode + Flyway):
  ```powershell
  cd "D:\atteandence app\backend"
  .\gradlew.bat test
  ```

---

## 4. Run the Android App
1. Open `D:\atteandence app\android` in Android Studio, OR run via Gradle:
   ```powershell
   cd "D:\atteandence app\android"
   .\gradlew.bat assembleDebug
   .\gradlew.bat testDebugUnitTest
   ```
2. Install onto emulator or connected Android device:
   ```powershell
   .\gradlew.bat installDebug
   ```
3. **Server URL on Device**:
   - **Android Emulator**: Default `http://10.0.2.2:8080/` already points to host `localhost:8080`.
   - **Physical Phone**: Tap `Server: ...` on the Login screen (or open `Settings`) and set `http://<YOUR_PC_LAN_IP>:8080/`.

---

## 5. Development Demo Accounts (`dev` profile only)
When `ATTENDPRO_DEMO_ENABLED=true` (`dev` profile), `DemoDataSeeder` creates synthetic sample institutional data (`Demo Institute of Technology`) using the password from `ATTENDPRO_DEMO_DEFAULT_PASSWORD`:
- Admin: `admin.demo`
- Faculty: `faculty.demo`
- CR (SE CSE Div A): `cr.demo`
- Student: `student.demo`
- Sample student barcode IDs: `AP-ID-CSE01` .. `AP-ID-CSE12` (SE CSE A), `AP-ID-CSEB01` .. (SE CSE B)

Disable demo seeding before production by setting `ATTENDPRO_DEMO_ENABLED=false`.
