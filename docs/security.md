# Security, Ballot Secrecy & Threat Modeling

## 1. Threat Model & Mitigations

| Threat | Impact | Implemented Mitigation |
| :--- | :--- | :--- |
| **Duplicate Voting** | Compromises integrity & public trust | One-Person-One-Vote enforcement. Voter record stores `has_voted = true`. Secondary ballot attempts return `HTTP 409 Conflict` and trigger K-EVIE anomaly alerts. |
| **Ballot De-anonymization** | Coercion, vote buying, loss of secret ballot | Complete decoupling of identity records from the Anonymous Ballot Vault. Cast ballots contain only choice, timestamp, and general area—never voter IDs or names. |
| **Credential Stuffing / Brute Force** | Unauthorized voter account compromise | Passwords hashed with SHA-256 and unique cryptographic salts. Constant-time string comparison (`MessageDigest.isEqual`). Failed attempt velocity triggers K-EVIE alert at 3 failed logins. |
| **Audit Log Tampering** | Concealment of illicit administrative actions | Every event is appended to a SHA-256 hash-chained ledger. Altering any historical log breaks subsequent hashes, detectable by the mathematical verification tool. |
| **Ineligible Citizen Voting** | Non-Kenyan or underage voter participation | Multi-step identity and citizenship verification validating National ID against citizenship constraints and age $\ge 18$. |

---

## 2. Password Security & Storage

Passwords are never stored in plaintext. Each account is assigned a cryptographically generated 16-byte random salt:
$$\text{Password Hash} = \text{SHA256}(\text{Plaintext Password} \parallel \text{":"} \parallel \text{Salt})$$

Verification is executed in constant time to prevent side-channel timing attacks.

---

## 3. Biometric Data Handling Policy

In compliance with data protection best practices:
- **No raw biometric files** (photographs, fingerprints, or iris bitmaps) are permanently stored in the voting database.
- A one-way mathematical feature vector hash is generated during simulation (`bio_hash_sha256_...`).
- This demonstrates biometric authentication integration without exposing voters to biometric identity theft.
