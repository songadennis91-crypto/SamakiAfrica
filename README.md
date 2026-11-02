# 🇰🇪 Kenya Electoral Integrity & Secure Voting Platform

**Verified Citizens | Trusted Elections | A Stronger Kenya**  
*“Your Vote. Your Future. Our Shared Responsibility.”*

---

> [!IMPORTANT]
> **Educational & Demonstration Prototype**:  
> This application is an educational, technical prototype engineered to demonstrate **cryptographic ballot secrecy**, **One-Person-One-Vote enforcement**, **role-based access control (RBAC)**, **tamper-evident audit ledgers**, and **AI-assisted anomaly detection (K-EVIE)**.  
> It uses clearly labeled **demonstration and mock data** and is **not an officially certified Kenyan government system nor affiliated with the Independent Electoral and Boundaries Commission (IEBC)**.

---

## 💡 How It Works in 60 Seconds (Plain English)

> 📖 **Looking for a completely jargon-free walkthrough? Read the [Simple Explainer Guide](docs/HOW_IT_WORKS_SIMPLY.md).**

1. **Check-In (Verification)**: When a citizen signs in with their National ID, the system checks: *Are you a Kenyan citizen? Are you 18+? Have you already voted?*
2. **Secret Ballot (Privacy)**: When the citizen votes, the system acts like a real paper ballot box: it records that the citizen voted, but drops the candidate choice into an **anonymous vault with ZERO personal name or ID attached**. Nobody can trace who you voted for.
3. **One-Person-One-Vote**: Once a ballot is dropped in, the citizen's status locks to `VOTED`. If they try to vote again, the system blocks them immediately.
4. **Receipt & Tamper-Proof Count**: The voter gets a secret **Vote Receipt** (`KE-VOTE-2026-XXXXX`), and the tally updates on the live public board. Every action is sealed in a digital tamper-evident ledger.
5. **K-EVIE AI Watchdog**: Automatically detects password guessing, duplicate registration attacks, or sudden vote bursts.

---

## 🏛️ Platform Highlights & Visual Architecture

This application brings to life the complete architecture shown in the official reference design:
1. **The Platform Solves**:
   - **Prevents non-Kenyan citizens from voting**: Automatic nationality and age verification against mock National Registry API.
   - **Ensures only eligible Kenyan citizens vote**: Verification of legal voter age (18+), residency, and domestic vs. diaspora eligibility.
   - **Eliminates duplicate voting**: Cryptographic session tracking, National ID uniqueness, and strict **One-Person-One-Vote** enforcement.
   - **Increases transparency**: Live election integrity dashboard, observer access, and real-time tally verification.
2. **Voter Journey (8-Step Cryptographic Flow)**:
   - `Identity Submission` &rarr; `Citizenship Verification` &rarr; `Voter Check` &rarr; `Biometrics` &rarr; `One-Person-One-Vote` &rarr; `Secure Ballot` &rarr; `Ballot Secrecy` &rarr; `Results & Audit`.
3. **Ballot Secrecy Vault**:
   - Strict architectural decoupling: Voter identity records *that* a citizen has voted, but the ballot choices are anonymized and stored separately with zero linkage to the voter's personal data.
   - Generates official cryptographic **Vote Receipts** (`KE-VOTE-2026-XXXXX`).
4. **K-EVIE AI Anomaly Detection**:
   - Real-time rule-based detection analyzing credential brute forcing, duplicate ID attempts, and voting velocity bursts.
   - Generates an anomaly score (0–100) and severity ratings (`LOW`, `MODERATE`, `HIGH`, `CRITICAL`).
5. **Cryptographic Audit Ledger**:
   - SHA-256 hash-chained immutable block records from Genesis block.
   - Built-in mathematical ledger integrity verifier.
6. **Integrated Features from Existing System**:
   - Candidate nomination fee management.
   - M-Pesa STK push simulation and Daraja/IntaSend gateway configuration.
   - Departmental/organizational multi-election configuration.

---

## 🚀 How to Run the Application (Immediate / 1-Click)

The platform is designed with **dual-launch capability**: you can run it immediately with a single double-click using pure Java, or open it as a standard Maven / Spring Boot project in Eclipse or VS Code.

### Option A: 1-Click Launch (Recommended for Fast Testing)
Simply double-click:
```cmd
run_kenya_platform.bat
```
This batch file:
1. Compiles all backend classes using your installed JDK 21 compiler into `bin/`.
2. Starts the multi-threaded HTTP server on `http://localhost:8080` (with automatic port fallback if 8080 is busy).
3. Automatically opens your default web browser to the web portal.

### Option B: Running in Eclipse IDE
1. Open **Eclipse IDE**.
2. Click **File** &rarr; **Import...** &rarr; **Existing Maven Projects**.
3. Select the folder: `backend/` (or the root project directory).
4. Right-click the project &rarr; **Run As** &rarr; **Spring Boot App** (or run `KenyaPlatformServer.java`).

### Option C: Running with Maven in VS Code or Terminal
```bash
cd backend
mvn clean compile exec:java
```

---

## 👤 Pre-configured Demonstration Accounts

| Role | Username | Password | Notes |
| :--- | :--- | :--- | :--- |
| **Voter** | `voter1` | `voter123` | Juma Mwangi Otieno (Voter ID: `254789`, ID: `12345678`, Siaya) |
| **System Administrator** | `admin` | `Admin@2026!` | Full platform access, K-EVIE management, settings |
| **Election Observer** | `observer1` | `observer123` | Read-only audit ledger and real-time tally access |
| **Party Administrator** | `ruto_rep` | `party123` | UDA candidate agent monitoring tally |

---

## 🗄️ Database Setup (Optional MySQL Connection)

The platform runs out-of-the-box using the embedded thread-safe store and H2 persistence. If you wish to connect directly to an external MySQL server:

1. Open MySQL Workbench or MySQL CLI:
   ```sql
   source database/schema.sql;
   source database/seed.sql;
   ```
2. In `backend/src/main/resources/application.properties`, uncomment the MySQL block:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/kenya_electoral_platform?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
   spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
   spring.datasource.username=root
   spring.datasource.password=your_mysql_password
   ```

---

## 📁 Project Directory Structure

```
voting system/
├── run_kenya_platform.bat             # 1-Click execution script
├── backend/
│   ├── pom.xml                        # Maven dependencies (Spring Boot, Security, JPA, MySQL)
│   └── src/main/
│       ├── resources/
│       │   └── application.properties # Server port & database config
│       └── java/org/kenya/electoral/
│           ├── model/                 # Entity models (Voter, Election, Candidate, Ballot, etc.)
│           ├── security/              # Password hashing (SHA-256 + salt) & SessionManager
│           ├── repository/            # DataStore (central store with seed data)
│           ├── service/               # Core services (Voting, Auth, K-EVIE, Audit, etc.)
│           ├── util/                  # CryptoUtil (SHA-256) & JsonUtil
│           ├── server/                # KenyaPlatformServer HTTP engine
│           └── KenyaElectoralApplication.java # Spring Boot entry point
├── frontend/
│   ├── index.html                     # Responsive UI matching reference infographic
│   ├── css/
│   │   └── style.css                  # Enlarged typography, Kenyan palette, mobile breakpoints
│   ├── js/
│   │   └── app.js                     # Tab routing, voting workflow, K-EVIE live monitor
│   └── assets/                        # SVG avatars, Coat of Arms, Kenyan Flag
├── database/
│   ├── schema.sql                     # Full MySQL relational schema with foreign keys
│   └── seed.sql                       # Demonstration seed records matching poster
└── docs/
    ├── architecture.md                # System architecture & ballot secrecy design
    ├── api-documentation.md           # REST API endpoints reference
    └── security.md                    # Cryptographic principles and threat models
```

---

## 🛡️ Educational Integrity & Ballot Secrecy Flow

```mermaid
sequenceDiagram
    autonumber
    actor Voter as Citizen Voter (Sample Voter)
    participant Portal as Web Client Portal
    participant API as Backend Services
    participant KEVIE as K-EVIE AI Engine
    participant Vault as Anonymous Ballot Vault
    participant Ledger as Cryptographic Audit Ledger

    Voter->>Portal: Sign in with credentials
    Portal->>API: POST /api/auth/login
    API-->>Portal: Issue secure session token & voter profile
    Voter->>Portal: Select Candidate (Hon. William Ruto) & Click "Cast Encrypted Vote"
    Portal->>API: POST /api/ballots/cast (Session Token, Election ID, Candidate ID)
    API->>API: Check: Has citizen already voted?
    alt Already Voted
        API->>KEVIE: Record duplicate vote anomaly
        API->>Ledger: Log BLOCKED duplicate attempt
        API-->>Portal: HTTP 409 Conflict: One-Person-One-Vote Enforced!
    else First Valid Ballot
        API->>Vault: Store ANONYMOUS ballot (Zero voter PII recorded!)
        API->>API: Mark voter status = VOTED in Voter Registry
        API->>API: Generate Cryptographic Vote Receipt (KE-VOTE-2026-XXXXX)
        API->>Ledger: Append SHA-256 hash block to immutable ledger
        API-->>Portal: HTTP 200: Ballot secured & Receipt issued
        Portal-->>Voter: Display Official Receipt with Verification Seal
    end
```

---

## 📞 Support & Learning Resources

This prototype was developed to make Java backend development and civic software engineering intuitive and engaging. Feel free to explore and modify the candidate profiles, add new electoral positions in `DataStore.java`, or experiment with custom K-EVIE anomaly rules in `KevieAnomalyService.java`!
