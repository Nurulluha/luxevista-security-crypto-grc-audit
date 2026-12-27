# LuxeVista Resort — Security, Cryptography & QA Audit Report

- **Target Application:** LuxeVista Resort (Native Android — Java, XML, SQLite)
- **Baseline Reviewed:** `DBHelper.java` (v2), `AndroidManifest.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`, `app/build.gradle.kts`, `ExampleInstrumentedTest.java`
- **Reference Standards:** OWASP Mobile Top 10 (2024 — current final release as of December 2026); Sri Lanka Personal Data Protection Act, No. 9 of 2022, as amended by Act No. 22 of 2025 (Extraordinary Gazette No. 2498/16, published 22 July 2026; Sections 2–3, Part I, and Part III commencing 1 January 2027)

## 1. Executive Summary
This audit evaluates local authentication, booking storage, backup configuration, build settings, and automated test coverage in LuxeVista Resort. Because the baseline Android app operates offline on SQLite with no backend REST API or `INTERNET` permission, REST API testing proof is documented separately in `postman/` against the public hospitality sandbox (`Restful-Booker`).

## 2. Before vs. After Findings Register

| ID | Severity | Baseline File | Finding (Before) | Framework Mapping | Remediation Status (After) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **LV-01** | Critical | `DBHelper.java` (v2) | Guest passwords stored and queried in plaintext (`values.put("password", password)` and `WHERE email = ? AND password = ?`) | OWASP Mobile `M10: Insufficient Cryptography`, `M9: Insecure Data Storage`; PDPA `s. 10` (integrity & confidentiality) | **Fixed in `remediated_app/DBHelper.java` (v3):** Salted `PBKDF2WithHmacSHA256` (600,000 iterations), 16-byte `SecureRandom` salt, constant-time `MessageDigest.isEqual()`, rejects legacy plaintext |
| **LV-02** | High | `AndroidManifest.xml`, `data_extraction_rules.xml`, `backup_rules.xml` | `android:allowBackup="true"` paired with commented-out sample backup XMLs leaves `LuxeVistaDB` without explicit cloud-backup or device-transfer exclusions | `M8: Security Misconfiguration`, `M9: Insecure Data Storage`; PDPA `s. 10` | **Fixed in `remediated_app/res/xml/`:** Added `<exclude domain="database" path="./" />` to both XML files. **Reference Manifest update:** `android:allowBackup="false"` in `remediated_app/AndroidManifest.xml` |
| **LV-03** | High | `DBHelper.java` (v2) | `bookings` table stores only free-text `guest_name` with no `user_id` ownership link; `getAllBookings()` returns every record without authentication scoping | `M3: Insecure Authentication/Authorization`, `M6: Inadequate Privacy Controls` | **Fixed in v3:** Added `user_id` FK (`ON DELETE CASCADE`) and replaced global reads with `getBookingsForUser(long userId)` |
| **LV-04** | Medium | `DBHelper.java` (v2) | `onUpgrade()` runs `DROP TABLE IF EXISTS users` and `bookings`, permanently wiping guest data on schema bumps | Data Integrity / Availability; PDPA `s. 10` (loss/destruction safeguard) | **Fixed in v3:** Replaced with incremental non-destructive `ALTER TABLE` / `CREATE TABLE IF NOT EXISTS` migrations |
| **LV-05** | Medium | `DBHelper.java` (v2) | Missing DB-layer validation (blank fields, email casing, untyped `TEXT` date/guest count), check-then-insert email race condition, and no consent/retention fields or deletion method | `M4: Insufficient Input/Output Validation`; PDPA `ss. 5, 7, 8, 9, 12` | **Fixed in v3:** Email regex + lowercase normalization, `LocalDate` validation, `CHECK (guests BETWEEN 1 AND 20)`, atomic `CONFLICT_IGNORE` insert, `consent_given` + `created_at`, and transactional `deleteUserAccount()` |
| **LV-06** | Medium | `app/build.gradle.kts` | `isMinifyEnabled = false` in `release` build (`proguard-rules.pro` unused); `minSdk = 21` predates API 26 support for `PBKDF2WithHmacSHA256` and `java.time.LocalDate` | `M7: Insufficient Binary Protections` | **Reference fix in `remediated_app/build.gradle.kts`:** Enable R8/ProGuard (`isMinifyEnabled = true`, verify keep rules before release) and raise `minSdk = 26` |
| **LV-07** | Low / QA | `ExampleInstrumentedTest.java` | Starter `useAppContext()` test only — no unit or instrumented tests covering signup, login, duplicates, bad inputs, or migrations | QA / SDLC Validation | **Documented (see Test Matrix below)** |
| **LV-08** | Hygiene | `app/build.gradle.kts` & original repo | Unused `room.runtime.android` dependency declared alongside raw `SQLiteOpenHelper`; `.idea/` files tracked in original repo; starter `TODO` comments in `fragment_service_reservation.java` | `M2: Inadequate Supply Chain Security` (dependency hygiene) | **Resolved in audit repo** (clean `.gitignore` and unused dependency commented out in reference Gradle file) |

### Positive Control Observed
- **SQL Injection Mitigation:** Baseline `checkUser()` and `isEmailExists()` already use parameterized bindings (`?` placeholders with `new String[]{...}`), preventing string-concatenation SQL injection.

## 3. QA Verification Test Matrix

| TC ID | Scenario | Input / Action | Expected Result (`DBHelper.java` v3) | Status |
| :--- | :--- | :--- | :--- | :--- |
| TC-01 | Valid registration with consent | Name, mixed-case valid email, 8+ char password, `consentGiven=true` | Returns `true`; email saved lowercase; password stored as `pbkdf2_sha256$600000$...` | Code reviewed (UI integration pending) |
| TC-02 | Missing consent blocked | Valid fields, `consentGiven=false` | Returns `false`; no row inserted | Code reviewed |
| TC-03 | Duplicate email rejection | Register same email again with different casing | Returns `false` atomically via `UNIQUE` + `CONFLICT_IGNORE` | Code reviewed |
| TC-04 | Wrong password / legacy plaintext | Call `authenticateUser()` with bad or unhashed password | Returns `-1` (forces reset; no plaintext fallback) | Code reviewed |
| TC-05 | Cross-guest booking isolation | Guest A inserts booking; Guest B calls `getBookingsForUser(idB)` | Guest B sees `"No bookings yet."` — never Guest A's record | Code reviewed |
| TC-06 | Invalid booking input | Blank item name, bad date `"2027-99-99"`, or `guests=0` / `25` | `insertBooking()` returns `false` | Code reviewed |
| TC-07 | Non-destructive v2 → v3 upgrade | Upgrade DB containing existing `users` and `bookings` rows | Existing records preserved (no `DROP TABLE`) | Device test pending |
| TC-08 | Account deletion cascade | Call `deleteUserAccount(userId)` | User row and linked bookings deleted in one transaction | Code reviewed |

## 4. Known Engineering Limitations
- **Local storage vs. backend architecture:** Hardening SQLite protects against casual extraction only alongside Android device encryption, backup exclusions, and (for production) server-side auth or SQLCipher / Android Keystore wrapping.
- **UI thread performance:** `PBKDF2WithHmacSHA256` at 600,000 iterations must run on a background thread (`ExecutorService`) and be benchmarked on target hardware to avoid ANR freezes.
- **Integration status:** `remediated_app/` contains hardened reference files rather than a rewritten Android UI; Activities must be updated to call `authenticateUser()`, collect `consentGiven`, and pass `userId`.
