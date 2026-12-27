# LuxeVista Resort — Security, Cryptography, QA & GRC Audit

A portfolio audit and reference remediation of **LuxeVista Resort** (my native Android Java/SQLite resort booking application), bridging **application security**, **applied cryptography**, **QA test engineering**, and **data/AI governance (GRC)**.

- **Author:** M.I.N. Luha (BSc (Hons) Business Information Systems)
- **Original App Repo:** [https://github.com/Nurulluha/LuxeVistaResort](https://github.com/Nurulluha/LuxeVistaResort) *(unmodified baseline)*
- **Last Updated:** December 2026

> **Scope Note:** `remediated_app/` contains hardened reference versions of the core persistence, manifest, Gradle, and backup configuration files — not a full UI rewrite. Integrating `DBHelper.java` v3 into Android Activities requires `minSdk = 26`, passing user consent and session `userId` values, and executing password hashing off the UI thread.

## Why This Project Exists
Rather than submitting generic toy exercises, this repository audits a real university project across three domains tied to my degree coursework (**Cyber Security & Cryptography** and **Professional & Ethical Issues in IT**):
1. **Security & QA Engineering:** Code review and remediation mapped to **OWASP Mobile Top 10 (2024)**, plus REST API testing artifacts (Postman) demonstrating positive, negative, and access-control test design.
2. **Applied Cryptography & AI Provenance:** Replacing plaintext SQLite password storage with salted **PBKDF2-HMAC-SHA256**, plus a standalone Python release gate (`crypto_gate/provenance_gate.py`) demonstrating **SHA-256 + Ed25519** tamper detection inspired by **C2PA 2.5**.
3. **GRC, Privacy & AI Ethics:** Mapping LuxeVista guest personal data to **Sri Lanka PDPA (No. 9 of 2022, as amended by Act No. 22 of 2025)** obligations commencing **1 January 2027**, paired with a forward-looking AI Concierge DPIA aligned with **EU AI Act Article 50**.

## Repository Structure

| Path | Contents |
| :--- | :--- |
| [`remediated_app/`](remediated_app/) | Hardened `DBHelper.java` (v3), `AndroidManifest.xml`, `build.gradle.kts`, `res/xml/backup_rules.xml`, and `res/xml/data_extraction_rules.xml` |
| [`crypto_gate/`](crypto_gate/) | Python Ed25519 + SHA-256 signing & disclosure CI/CD release gate (`provenance_gate.py`) and captured terminal proof |
| [`postman/`](postman/) | Hospitality-domain REST API test collection (`restful-booker.postman_collection.json`) and test screenshots (`screenshots/`) |
| [`docs/LUXEVISTA_SECURITY_QA_AUDIT.md`](docs/LUXEVISTA_SECURITY_QA_AUDIT.md) | Before/after findings register, OWASP Mobile Top 10 (2024) mapping & QA test matrix |
| [`docs/PDPA_ROPA_AND_DPIA.md`](docs/PDPA_ROPA_AND_DPIA.md) | Records of Processing Activities (PDPA Parts I & III) + AI Concierge DPIA |
| [`docs/CIS6004_GOVERNANCE_BRIEF.md`](docs/CIS6004_GOVERNANCE_BRIEF.md) | Updated governance brief (corrected ACM 2018 clauses, EU AI Act updates & C2PA 2.5) |
| [`.gitignore`](.gitignore) | Android/Gradle ignores plus secrets (`.env`, `*.jks`, `*.keystore`) and Python cache rules |
| [`LICENSE`](LICENSE) | All Rights Reserved — portfolio review and evaluation terms |

*(The unmodified baseline files remain preserved in [Nurulluha/LuxeVistaResort](https://github.com/Nurulluha/LuxeVistaResort).)*

## Quick Highlight of Key Remediations
- **Critical (`M10` / `M9`):** Replaced plaintext password storage and querying with salted `PBKDF2WithHmacSHA256` (600,000 iterations) + constant-time comparison (`MessageDigest.isEqual`).
- **High (`M8` / `M9`):** Set `android:allowBackup="false"` in `remediated_app/AndroidManifest.xml` and excluded the SQLite `database` directory in both `data_extraction_rules.xml` (API 31+) and `backup_rules.xml` (legacy Android).
- **High (`M3` / `M6`):** Added `user_id` foreign-key ownership to `bookings`, replacing global `getAllBookings()` exposure with user-scoped `getBookingsForUser(long userId)` and transactional `deleteUserAccount(long userId)`.
- **Medium (`M4`, `M7` & Integrity):** Replaced destructive `DROP TABLE` upgrades with non-destructive `ALTER TABLE` migrations, normalized emails, enforced `CHECK` & input constraints, added `consent_given` / `created_at` fields, used atomic `CONFLICT_IGNORE` inserts, raised `minSdk = 26`, and enabled release R8/ProGuard minification (`isMinifyEnabled = true`).

## Running the Cryptography & Disclosure Gate
```bash
pip install cryptography
python crypto_gate/provenance_gate.py
```
*(On Windows with Python Install Manager, use `py -m pip install cryptography` and `py crypto_gate/provenance_gate.py`.)*

Expected output:
```text
PASS: Provenance, integrity & disclosure checks verified.
BLOCKED: Invalid Ed25519 signature (manifest tampered).
```

![Provenance Gate Output](crypto_gate/provenance-gate-output.png)

## API Testing Evidence (Postman — Restful-Booker Sandbox)
Because the baseline Android app runs fully offline on SQLite with no backend API, [`postman/restful-booker.postman_collection.json`](postman/restful-booker.postman_collection.json) demonstrates hospitality-domain REST API test design against the public `Restful-Booker` sandbox:
- [`01-auth-token-200.png`](postman/screenshots/01-auth-token-200.png) — `POST /auth` token generation (`200 OK`)
- [`02-create-booking-200.png`](postman/screenshots/02-create-booking-200.png) — `POST /booking` creation test
- [`03-delete-unauth-403.png`](postman/screenshots/03-delete-unauth-403.png) — Negative access-control test (`DELETE /booking/{id}` with no auth → `403 Forbidden`)

## Copyright Notice
Copyright (c) 2026 M.I.N. Luha. All Rights Reserved. Publicly visible strictly for portfolio review, academic reference, and recruitment evaluation. See [`LICENSE`](LICENSE) for full terms.
