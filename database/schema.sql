-- =====================================================================
-- KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM
-- Database Schema (MySQL 8.0+ Compatible)
-- Educational Prototype: Strictly demonstration & educational use
-- =====================================================================

DROP DATABASE IF EXISTS kenya_electoral_platform;
CREATE DATABASE kenya_electoral_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE kenya_electoral_platform;

-- ---------------------------------------------------------------------
-- Table: roles
-- ---------------------------------------------------------------------
CREATE TABLE roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

INSERT INTO roles (name, description) VALUES
('VOTER', 'Registered citizen entitled to cast ballot in eligible elections'),
('ELECTION_ADMINISTRATOR', 'Official with authority to configure elections, positions, and candidates'),
('ELECTION_OBSERVER', 'Accredited internal/international monitor with read-only audit & results access'),
('CANDIDATE', 'Nominated aspirant running for an electoral seat'),
('POLITICAL_PARTY_ADMINISTRATOR', 'Authorized party agent overseeing party candidates and endorsements'),
('SYSTEM_ADMINISTRATOR', 'Platform administrator managing technical infrastructure, security, and K-EVIE');

-- ---------------------------------------------------------------------
-- Table: users (Authentication & RBAC credentials)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    salt VARCHAR(64) NOT NULL,
    role VARCHAR(50) NOT NULL,
    email VARCHAR(150),
    phone VARCHAR(30),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP NULL,
    INDEX idx_user_role (role)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: citizenship_verifications (Mock National Population Register)
-- ---------------------------------------------------------------------
CREATE TABLE citizenship_verifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    national_id VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    date_of_birth DATE NOT NULL,
    citizenship_status ENUM('CITIZEN_BY_BIRTH', 'CITIZEN_BY_REGISTRATION', 'NON_CITIZEN') NOT NULL DEFAULT 'CITIZEN_BY_BIRTH',
    county_of_origin VARCHAR(100) NOT NULL,
    is_verified BOOLEAN DEFAULT TRUE,
    verified_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_nat_id (national_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: voters (Voter Registry - Personally Identifiable Information)
-- ---------------------------------------------------------------------
CREATE TABLE voters (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    voter_number VARCHAR(50) NOT NULL UNIQUE, -- e.g. 254789
    national_id VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    date_of_birth DATE NOT NULL,
    phone VARCHAR(30) NOT NULL,
    residence_country VARCHAR(100) NOT NULL DEFAULT 'Kenya',
    address_location VARCHAR(255) NOT NULL,
    classification ENUM('DOMESTIC', 'DIASPORA') NOT NULL DEFAULT 'DOMESTIC',
    diaspora_mission VARCHAR(100) NULL, -- e.g. Kenya Embassy Washington DC
    biometric_token_hash VARCHAR(255) NULL, -- Cryptographic hash of feature points, never raw biometrics
    is_eligible BOOLEAN DEFAULT TRUE,
    status ENUM('PENDING_VERIFICATION', 'VERIFIED', 'SUSPENDED') DEFAULT 'VERIFIED',
    registered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_voter_num (voter_number),
    INDEX idx_voter_national_id (national_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: elections
-- ---------------------------------------------------------------------
CREATE TABLE elections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE, -- e.g. GE-2027
    title VARCHAR(150) NOT NULL,
    description TEXT,
    election_type ENUM('GENERAL', 'BY_ELECTION', 'REFERENDUM', 'STUDENT', 'ORGANIZATION') NOT NULL DEFAULT 'GENERAL',
    status ENUM('DRAFT', 'OPEN', 'CLOSED', 'ARCHIVED') NOT NULL DEFAULT 'OPEN',
    start_date DATETIME NOT NULL,
    end_date DATETIME NOT NULL,
    diaspora_allowed BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: election_positions
-- ---------------------------------------------------------------------
CREATE TABLE election_positions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    election_id BIGINT NOT NULL,
    position_code VARCHAR(50) NOT NULL, -- e.g. PRES, GOV, SEN, WOMAN_REP, MP, MCA
    title VARCHAR(100) NOT NULL, -- e.g. President of the Republic of Kenya
    display_order INT DEFAULT 1,
    max_selections INT DEFAULT 1,
    ballot_color VARCHAR(20) DEFAULT '#0284c7',
    icon_class VARCHAR(50) DEFAULT 'fa-check-to-slot',
    FOREIGN KEY (election_id) REFERENCES elections(id) ON DELETE CASCADE,
    INDEX idx_pos_election (election_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: political_parties (ORPP Registered Parties)
-- ---------------------------------------------------------------------
CREATE TABLE political_parties (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE, -- e.g. UDA, ODM, KANU, WIPER, IND
    name VARCHAR(150) NOT NULL,
    color_hex VARCHAR(10) DEFAULT '#0d2b45',
    logo_symbol VARCHAR(100) DEFAULT 'fa-landmark',
    secretary_general VARCHAR(150) DEFAULT 'Party Secretariat',
    headquarters VARCHAR(150) DEFAULT 'Nairobi, Kenya',
    status VARCHAR(50) DEFAULT 'FULLY_REGISTERED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: candidates
-- ---------------------------------------------------------------------
CREATE TABLE candidates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    election_id BIGINT NOT NULL,
    position_id BIGINT NOT NULL,
    party_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    running_mate VARCHAR(150) NULL,
    electoral_area VARCHAR(100) NOT NULL DEFAULT 'National', -- e.g. National, Nairobi County, Siaya County
    photo_url VARCHAR(255) NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') DEFAULT 'APPROVED',
    manifesto_summary TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (election_id) REFERENCES elections(id) ON DELETE CASCADE,
    FOREIGN KEY (position_id) REFERENCES election_positions(id) ON DELETE CASCADE,
    FOREIGN KEY (party_id) REFERENCES political_parties(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: voter_election_records (Enforces ONE-PERSON-ONE-VOTE)
-- Note: Stores that voter has voted, but NEVER links to candidate choice!
-- ---------------------------------------------------------------------
CREATE TABLE voter_election_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    voter_id BIGINT NOT NULL,
    election_id BIGINT NOT NULL,
    position_id BIGINT NOT NULL,
    voted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_voter_election_pos (voter_id, election_id, position_id),
    FOREIGN KEY (voter_id) REFERENCES voters(id) ON DELETE CASCADE,
    FOREIGN KEY (election_id) REFERENCES elections(id) ON DELETE CASCADE,
    FOREIGN KEY (position_id) REFERENCES election_positions(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: anonymous_ballots (BALLOT SECRECY VAULT)
-- Strictly stores vote tally information without ANY voter identifier!
-- ---------------------------------------------------------------------
CREATE TABLE anonymous_ballots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    election_id BIGINT NOT NULL,
    position_id BIGINT NOT NULL,
    candidate_id BIGINT NOT NULL, -- or 0 for Abstain
    ballot_hash VARCHAR(64) NOT NULL UNIQUE, -- Cryptographic hash proving authenticity
    cast_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    electoral_area VARCHAR(100) NOT NULL,
    voter_classification ENUM('DOMESTIC', 'DIASPORA') NOT NULL DEFAULT 'DOMESTIC',
    FOREIGN KEY (election_id) REFERENCES elections(id) ON DELETE CASCADE,
    FOREIGN KEY (position_id) REFERENCES election_positions(id) ON DELETE CASCADE,
    INDEX idx_ballot_tally (election_id, position_id, candidate_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: vote_receipts (Issued to voter for audit without revealing choice)
-- ---------------------------------------------------------------------
CREATE TABLE vote_receipts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    receipt_code VARCHAR(64) NOT NULL UNIQUE, -- e.g. KE-VOTE-2026-AB72X
    election_id BIGINT NOT NULL,
    masked_voter_id VARCHAR(50) NOT NULL, -- Hashed or masked identifier e.g. 25****89
    verification_hash VARCHAR(64) NOT NULL,
    issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (election_id) REFERENCES elections(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: cryptographic_audit_ledger (Immutable SHA-256 Chained Blocks)
-- ---------------------------------------------------------------------
CREATE TABLE cryptographic_audit_ledger (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    block_index BIGINT NOT NULL UNIQUE,
    timestamp BIGINT NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    role VARCHAR(50) NOT NULL,
    action_description TEXT NOT NULL,
    ip_address VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    prev_hash VARCHAR(64) NOT NULL,
    entry_hash VARCHAR(64) NOT NULL,
    INDEX idx_ledger_event (event_type),
    INDEX idx_ledger_block (block_index)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: fraud_reports (Bribery / Impersonation / Irregularity Portal)
-- ---------------------------------------------------------------------
CREATE TABLE fraud_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_number VARCHAR(50) NOT NULL UNIQUE, -- e.g. KE-REP-2026-9814
    category ENUM('BRIBERY', 'IMPERSONATION', 'DUPLICATE_VOTING', 'INTIMIDATION', 'ILLEGAL_INFLUENCE', 'SUSPICIOUS_REGISTRATION', 'OTHER') NOT NULL,
    reporter_contact VARCHAR(100),
    electoral_location VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    status ENUM('SUBMITTED', 'UNDER_INVESTIGATION', 'VERIFIED_FRAUD', 'DISMISSED', 'RESOLVED') DEFAULT 'SUBMITTED',
    investigator_notes TEXT,
    reported_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: kevie_anomaly_alerts (AI / Heuristic Anomaly Detection Log)
-- ---------------------------------------------------------------------
CREATE TABLE kevie_anomaly_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    anomaly_score INT NOT NULL, -- 0 to 100
    threat_level ENUM('LOW', 'MODERATE', 'HIGH', 'SEVERE', 'CRITICAL') NOT NULL,
    rule_name VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    entity_reference VARCHAR(100) NOT NULL,
    recommended_action VARCHAR(255) NOT NULL,
    status ENUM('NEW', 'INVESTIGATING', 'DISMISSED', 'MITIGATED') DEFAULT 'NEW',
    detected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table: system_settings (Persistent configuration including M-Pesa/Payment)
-- ---------------------------------------------------------------------
CREATE TABLE system_settings (
    setting_key VARCHAR(100) PRIMARY KEY,
    setting_value TEXT NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;
