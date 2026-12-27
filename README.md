# LuxeVista Resort — Security, Cryptography, QA & GRC Audit

A portfolio audit and reference remediation of **LuxeVista Resort** (my native Android Java/SQLite resort booking application), bridging **application security**, **applied cryptography**, **QA test engineering**, and **data/AI governance (GRC)**.

- **Author:** M.I.N. Luha (BSc (Hons) Business Information Systems)
- **Original App Repo:** https://github.com/Nurulluha/LuxeVistaResort *(preserved unmodified)*
- **Last Updated:** December 2026

> **Scope Note:** `remediated_app/` contains hardened reference versions of the core persistence and backup configuration files (`DBHelper.java` v3 and backup exclusion XMLs), not a full UI rewrite. Integrating `DBHelper.java` v3 into Android Activities requires `minSdk = 26`, passing user consent/session `userId` values, and executing password hashing off the UI thread.

## Why This Project Exists
Rather than submitting generic toy exercises, this repository audits a real university project across three domains tied to my degree coursework (**Cyber Security & Cryptography** and **Professional & Ethical Issues in IT**):
1. **Security & QA Engineering:** Code review and remediation mapped to **OWASP Mobile Top 10 (2024)**, plus REST API testing artifacts (Postman) demonstrating positive, negative, and access-control test design.
2. **Applied Cryptography & AI Provenance:** Replacing plaintext SQLite password storage with salted **PBKDF2-HMAC-SHA256**, plus a standalone Python release gate (`crypto_gate/provenance_gate.py`) demonstrating **SHA-256 + Ed25519** tamper detection inspired by **C2PA 2.5**.
3. **GRC, Privacy & AI Ethics:** Mapping LuxeVista guest personal data to **Sri Lanka PDPA (No. 9 of 2022, as amended by Act No. 22 of 2025)** obligations commencing **1 January 2027**, paired with a forward-looking AI Concierge DPIA aligned with **EU AI Act Article 50**.

## Repository Structure

| Path | Contents |
| :--- | :--- |
| `remediated_app/` | Hardened `DBHelper.java` (v3), `res/xml/backup_rules.xml`, and `res/xml/data_extraction_rules.xml` |
| `baseline_app/` | Unmodified snapshot of audited source files for before/after review *(add if not yet uploaded)* |
| `crypto_gate/provenance_gate.py` | Python Ed25519 + SHA-256 signing & disclosure CI/CD release-gate prototype |
| `postman/` | Public hospitality-domain REST API test collection & screenshots *(Restful-Booker sandbox; add if not yet uploaded)* |
| `docs/LUXEVISTA_SECURITY_QA_AUDIT.md` | Full before/after findings register, OWASP Mobile Top 10 (2024) mapping & QA test matrix |
| `docs/PDPA_ROPA_AND_DPIA.md` | Records of Processing Activities (PDPA Parts I & III) + AI Concierge DPIA |
| `docs/CIS6004_GOVERNANCE_BRIEF.md` | Updated governance brief (corrected ACM 2018 clauses, EU AI Act updates & C2PA 2.5) |

## Quick Highlight of Key Remediations
- **Critical (`M10` / `M9`):** Replaced plaintext password storage and querying with salted `PBKDF2WithHmacSHA256` + constant-time comparison (`MessageDigest.isEqual`).
- **High (`M8` / `M9`):** Excluded the SQLite `database` directory from cloud backup and device-to-device transfer in both `data_extraction_rules.xml` (API 31+) and `backup_rules.xml` (legacy Android).
- **High (`M3` / `M6`):** Added `user_id` foreign-key ownership to `bookings`, replacing global `getAllBookings()` exposure with user-scoped `getBookingsForUser(long userId)` and transactional `deleteUserAccount(long userId)`.
- **Medium (`M4` & Integrity):** Replaced destructive `DROP TABLE` upgrades with non-destructive `ALTER TABLE` migrations, normalized emails, enforced `CHECK` & input constraints, added `consent_given` / `created_at` fields, and used atomic `CONFLICT_IGNORE` inserts.

## Running the Cryptography & Disclosure Gate
```bash
pip install cryptography
python crypto_gate/provenance_gate.py
