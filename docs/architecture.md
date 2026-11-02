# System Architecture & Technical Design

## 1. Overview & Core Philosophy

The **Kenya Electoral Integrity & Secure Voting Platform** is designed to demonstrate how an electoral system can uphold the two seemingly conflicting democratic mandates:
1. **Public Verifiability & Integrity**: Proving to citizens, political parties, and election observers that only eligible voters participated, that every eligible voter voted at most once, and that every vote was counted accurately.
2. **Absolute Ballot Secrecy**: Ensuring that no one—not election officials, system administrators, observers, or coercive third parties—can link an individual voter's identity to their candidate choice.

---

## 2. Decoupled Multi-Layer Architecture

```
[ Voter Interface ]   [ Admin Dashboard ]   [ Observer Console ]
         │                     │                     │
         └──────────────┬──────┴─────────────────────┘
                        ▼
               [ REST API Layer ]
          (/api/auth, /api/ballots, etc.)
                        │
                        ▼
      ┌─────────────────┴─────────────────┐
      ▼                                   ▼
[ Identity & Voter Registry ]     [ Anonymous Ballot Vault ]
- National ID / Passport           - Election ID & Position
- Full Legal Name & DOB            - Chosen Candidate ID
- Domestic / Diaspora Status       - SHA-256 Ballot Hash
- Biometric Token Hash             - Timestamp & General Area
- Voted Status (True / False)      - ZERO Voter ID or PII!
      │                                   │
      └─────────────────┬─────────────────┘
                        ▼
         [ Cryptographic Audit Ledger ]
         - SHA-256 Chained Blocks from Genesis
         - Mathematical Tamper Detection
```

---

## 3. Decoupling Voter Identity from the Ballot Vault

In naive e-voting systems, developers often store a table like:
```sql
-- DANGEROUS / DEFECTIVE DESIGN: Breaks Ballot Secrecy!
CREATE TABLE votes (
    voter_id BIGINT,
    candidate_id BIGINT
);
```
Anyone querying this table can see how any citizen voted.

In our platform:
1. When a verified citizen voter authenticates, the system confirms identity and legal voting eligibility.
2. When the voter casts a ballot for candidate Hon. William Ruto:
   - The system checks `voter.hasVotedInElection(electionId)`.
   - If false, the system creates an entry in `anonymous_ballots` with:
     - `election_id: 1`
     - `position_id: 1`
     - `candidate_id: 1`
     - `ballot_hash: sha256(...)`
   - Next, in the isolated `voters` table, the system records:
     - `voter.markVotedInElection(1)` (records *that* the citizen voted, but not *who* they voted for).
   - Finally, a cryptographic receipt `KE-VOTE-2026-XXXX` is generated using a masked ID (`25****89`) and a verification hash.
3. Even if a rogue database administrator dumps the `anonymous_ballots` table, there is no foreign key or join path linking any ballot row back to the voter!

---

## 4. K-EVIE AI Anomaly Detection Engine

The **K-EVIE** module implements heuristic statistical monitoring across multiple dimensions:
- **Brute Force & Credential Stuffing**: Monitors sliding 5-minute windows for failed login bursts. If 3 or more failed attempts originate from an entity or IP, an anomaly alert is raised and the platform anomaly score increases.
- **Duplicate Registration Attacks**: Detects repeated submissions of existing National ID or passport numbers.
- **Voting Velocity Spikes**: Flags abnormal volumes of votes cast per second from single subnets or outside polling window schedules.

---

## 5. Cryptographic Audit Ledger

Every critical action generates a block chained to the previous block via SHA-256:
$$\text{Block Hash} = \text{SHA256}(\text{Block Index} \parallel \text{Timestamp} \parallel \text{Event Type} \parallel \text{User ID} \parallel \text{Role} \parallel \text{Action} \parallel \text{Previous Hash})$$

Any modification to historical block contents alters its hash, breaking the link to all subsequent blocks. The built-in verifier recalculates this chain from Genesis to confirm 100% integrity.
