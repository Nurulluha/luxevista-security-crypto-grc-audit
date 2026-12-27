# CIS6004 Governance Brief — Corrections & Late-2026 Standards Update

A concise engineering/GRC synthesis adapted from my BSc (Hons) Business Information Systems coursework (*Professional & Ethical Issues in IT — AI Deepfakes and Disinformation*), updated for **December 2026** accuracy and linked directly to `crypto_gate/provenance_gate.py`.

## 1. Key Analytical Corrections Applied Since Coursework Submission
- **2019 Gabon Case Study:** Framed accurately as a **contested-authenticity / "Liar's Dividend" incident** amid political and health uncertainty — not asserted as a forensically confirmed AI deepfake or the sole cause of the attempted coup.
- **ACM Code of Ethics (2018) Clause Numbers:**
  - `1.6` — Respect privacy *(1.7 is Honor confidentiality)*
  - `2.5` — Give comprehensive and thorough evaluations of computer systems and their impacts, including analysis of possible risks
  - `2.9` — Design and implement systems that are robustly and usably secure
  - `3.4` — Articulate, apply, and support policies and processes that reflect the principles of the Code *(3.5 is Create opportunities for members of the organization or group to grow as professionals)*
  - `4.1` & `4.2` — Uphold/promote the Code and treat violations as inconsistent with membership
- **EU AI Act (Regulation (EU) 2024/1689, amended by Regulation (EU) 2026/1744 — Digital Omnibus on AI):**
  - Synthetic media is **not** automatically classified as Annex III "high-risk"; transparency and marking obligations fall under **Article 50**, applicable generally from **2 August 2026** (supported by EC guidelines published July 2026; transitional rules apply only to specified pre-existing systems).
  - New **Article 5 prohibitions** covering AI systems generating non-consensual intimate content (NCIC) and CSAM took effect **2 December 2026**.
  - Standalone Annex III high-risk AI obligations were postponed to **2 December 2027** (and sectoral Machinery Regulation/Annex I obligations to **2 August 2028**).
- **Machine Unlearning & Zero-Knowledge Consent:** Treated candidly as evolving mitigation/research concepts — not guaranteed proof of complete GDPR Article 17 erasure or built-in C2PA features.

## 2. Cryptographic Provenance Update — C2PA 2.5 (October 2026)
- **Why `provenance_gate.py` matters:** It demonstrates the core engineering primitives behind *Provenance by Design* and *Ethics in CI/CD* — SHA-256 content binding, Ed25519 asymmetric signing, and automated blocking when metadata/disclosure assertions are tampered with.
- **Production enterprise standard (`C2PA 2.5`, October 2026):** Adds optional post-quantum **ML-DSA (NIST FIPS 204)** signatures (while keeping classical signatures valid) and extends signed Content Credentials beyond photos/video/PDFs to **ONNX and SafeTensors AI models**, **Apache Parquet datasets**, append-only plain-text logs, captions (TTML/WebVTT), WARC archives, MIDI, and RSS/Atom feeds.
- **Critical caveat:** A valid cryptographic signature confirms **who signed an asset and whether its bytes changed** — it does **not** guarantee factual truth, safety, or absence of bias, and a missing manifest does **not** automatically mean media is fake.
