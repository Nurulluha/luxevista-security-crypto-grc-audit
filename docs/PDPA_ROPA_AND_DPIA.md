# LuxeVista Resort — PDPA RoPA & AI Concierge DPIA (Governance Artifact)

- **Jurisdiction Focus:** Sri Lanka **Personal Data Protection Act, No. 9 of 2022**, as amended by the **Personal Data Protection (Amendment) Act, No. 22 of 2025**
- **Commencement Status (as of December 2026):** Under **Extraordinary Gazette No. 2498/16 (22 July 2026)**, **Sections 2 & 3, Part I** (core processing duties), and **Part III** (DPO, processor contracts, breach notification, DPIAs, cross-border transfers) commence on **1 January 2027**. **Part II** (data subject rights), **Part IV** (solicited messages), and **Part VII** (administrative penalties) do not yet have an appointed commencement date; readiness controls below prepare for both phases.

## 1. Simplified Records of Processing Activities (RoPA) — PDPA Part I (`ss. 5–12`)

| Data Element (SQLite Table) | Purpose (`s. 6`) | Lawful Basis (`s. 5` Concept) | Minimisation (`s. 7`) | Accuracy (`s. 8`) & Retention (`s. 9`) | Security Control (`s. 10`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `users.name`, `users.email` | Account creation, login, booking correspondence | Contract performance / explicit consent (`consent_given`) | Only name & email collected (no NIC/DOB stored) | Normalized lowercase email; add user edit & configurable retention expiry (e.g., delete inactive accounts after 24 months) | Backup exclusions, user-scoped queries, parameterized SQL |
| `users.password` | Local authentication | Security / contract necessity | Stored solely as derived hash + random salt | Never displayed or logged | `PBKDF2WithHmacSHA256` (600,000 iterations), constant-time verification |
| `users.consent_given`, `users.created_at` | Audit evidence of consent & account age | Accountability / Data Protection Management Programme (`s. 12`) | Minimal boolean + ISO timestamp | Updated on re-consent or account deletion | Integrity preserved via non-destructive migrations |
| `bookings.user_id`, `guest_name`, `item_name`, `booking_date`, `guests` | Room, spa, dining & cabana reservations | Contract performance | Minimal booking details; free-text `guest_name` flagged to eventually derive from `users` | ISO date validation + `guests` range constraint (1–20); purge post-stay per resort accounting rules | Foreign-key ownership (`user_id`), scoped reads, `ON DELETE CASCADE` on erasure |

### Transparency (`s. 11`) & Part III Readiness Gaps (if moving to production)
- **Privacy Notice (`s. 11`):** Add an in-app notice at signup describing data collected, purpose, retention period, and deletion contact before accepting `consent_given`.
- **DPO (`s. 20`) & Breach Notification (`s. 23`):** Evaluate whether processing scale triggers DPO appointment; define an internal incident-response runbook to notify the Data Protection Authority where required.
- **Processor Contracts (`ss. 21–22`) & Cross-Border Transfers (`s. 26`, as replaced in 2025):** Before migrating off local SQLite to Firebase/AWS/payment gateways, execute written processor contracts and apply **Cross-Border Data Flows Directives No. 1 of 2026** safeguards where data leaves Sri Lanka.

## 2. Forward-Looking DPIA — Proposed "AI Guest Concierge" Feature
*(Prepared per PDPA `s. 24` risk-assessment concepts and aligned with EU AI Act Article 50 transparency duties.)*

- **Proposed Processing:** Adding an AI chatbot to answer room/dining questions and generating promotional resort visuals/welcome messages.
- **Key Risks Identified:**
  1. **Unannounced AI Interaction / Deception:** Guests may assume they are chatting with resort staff or viewing unedited photography.
  2. **Over-collection / Leakage:** Guest emails, booking dates, or complaints pasted into prompts could be sent to external LLM processors.
  3. **Tampered Promotional Assets:** Removing AI-generation labels before publication breaks verifiability ("Liar's Dividend" / authenticity risk).
- **Mitigations & Technical Controls:**
  1. **Transparency Disclosure:** Prominently label the chatbot and AI-generated promos before interaction/viewing (aligns with **EU AI Act Article 50**, effective 2 August 2026, and PDPA `s. 11`).
  2. **Data Minimisation & Vendor Governance:** Block raw `users` credentials and unnecessary PII from LLM prompts; require processor contracts (`ss. 21–22`) and cross-border checks (`s. 26`).
  3. **Cryptographic Provenance Release Gate:** Sign AI-generated promo metadata with SHA-256 + Ed25519 (demonstrated in `crypto_gate/provenance_gate.py`) and block publication if hashes, signatures, or disclosure labels fail — noting **C2PA 2.5 (October 2026)** for enterprise-scale manifests.
  4. **Human Escalation:** Provide one-tap handoff to human reception staff for complaints, billing, or accessibility requests.
