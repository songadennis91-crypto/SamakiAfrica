# REST API Specification

All API endpoints return JSON payloads and support CORS.

## Authentication & Session
- **POST** `/api/auth/login`
  - Body: `{ "username": "voter1", "password": "..." }`
  - Returns: Session token, role, voter profile if voter.
- **GET** `/api/auth/session`
  - Header: `Authorization: Bearer <token>`
  - Returns: Active session validation & role information.
- **POST** `/api/auth/logout`
  - Header: `Authorization: Bearer <token>`
  - Returns: `{ "success": true }`

## Voters & Registration
- **POST** `/api/voters/register`
  - Body: `{ "fullName": "...", "nationalId": "...", "dateOfBirth": "...", "phone": "...", "classification": "DOMESTIC|DIASPORA", "addressLocation": "...", "username": "...", "password": "..." }`
  - Returns: `{ "success": true, "voterNumber": "..." }`
- **GET** `/api/voters/list`
  - Returns: List of registered voters (masked National IDs).

## Verification & Biometrics
- **POST** `/api/verification/verify-citizen`
  - Body: `{ "nationalId": "...", "claimedName": "...", "claimedDob": "..." }`
  - Returns: Identity and legal age verification status.
- **POST** `/api/verification/biometric-scan`
  - Body: `{ "nationalId": "...", "biometricType": "..." }`
  - Returns: Simulated feature hash (`bio_hash_...`).

## Elections & Candidates
- **GET** `/api/elections`
  - Returns: List of configurable elections and their statuses (`OPEN`, `CLOSED`).
- **POST** `/api/elections/create`
  - Body: `{ "code": "...", "title": "...", "electionType": "...", ... }`
- **GET** `/api/candidates?electionId=1`
  - Returns: List of candidates contesting the election with party codes and photos.
- **POST** `/api/candidates/register`
  - Body: `{ "electionId": 1, "positionId": 1, "name": "...", "partyId": 1, ... }`

## Secure Voting & Receipts
- **POST** `/api/ballots/cast`
  - Header: `Authorization: Bearer <token>`
  - Body: `{ "electionId": 1, "positionId": 1, "candidateId": 1 }`
  - Returns: Official Vote Receipt code (`KE-VOTE-2026-XXXXX`), masked voter ID, and verification hash.
  - Status Codes: `200 OK` (success), `409 Conflict` (duplicate vote attempt blocked).
- **GET** `/api/ballots/verify-receipt?code=KE-VOTE-2026-XXXXX`
  - Returns: Verification status and issued timestamp.

## Live Results
- **GET** `/api/results?electionId=1`
  - Returns: Candidate vote counts, percentages, total valid votes, and national turnout.

## K-EVIE AI Detection & Fraud Portal
- **GET** `/api/kevie/status`
  - Returns: Current anomaly score (0–100), threat level, and active monitor count.
- **GET** `/api/kevie/alerts`
  - Returns: Chronological list of AI-generated anomaly alerts.
- **POST** `/api/fraud/report`
  - Body: `{ "category": "...", "location": "...", "contact": "...", "description": "..." }`
  - Returns: Unique case reference number (`KE-REP-2026-XXXX`).
- **GET** `/api/fraud/reports`
  - Returns: All submitted electoral integrity incident reports.

## Cryptographic Audit Ledger
- **GET** `/api/audit/ledger`
  - Returns: List of all SHA-256 chained transaction blocks.
- **POST** `/api/audit/verify`
  - Returns: Recalculated mathematical verification of the entire hash chain from Genesis.
