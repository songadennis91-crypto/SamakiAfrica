-- =====================================================================
-- KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM
-- Seed Data & Demonstration Records
-- =====================================================================

USE kenya_electoral_platform;

-- ---------------------------------------------------------------------
-- Political Parties
-- ---------------------------------------------------------------------
INSERT INTO political_parties (id, code, name, color_hex, logo_symbol, secretary_general, headquarters, status) VALUES
(1, 'UDA', 'United Democratic Alliance (Kenya Kwanza)', '#ffd700', 'fa-wheelbarrow', 'Sen. Hassan Omar', 'Hustler Plaza, Ngong Road, Nairobi', 'FULLY_REGISTERED'),
(2, 'ODM', 'Orange Democratic Movement (Azimio)', '#ff7700', 'fa-lemon', 'Sen. Edwin Sifuna', 'Chungwa House, Lavington, Nairobi', 'FULLY_REGISTERED'),
(3, 'WIPER', 'Wiper Democratic Movement', '#0047ab', 'fa-umbrella', 'Sen. Shakila Abdalla', 'Wiper House, Nairobi', 'FULLY_REGISTERED'),
(4, 'KANU', 'Kenya African National Union', '#c8102e', 'fa-feather-pointed', 'George Wainaina', 'KICC 4th Floor, Nairobi', 'FULLY_REGISTERED'),
(5, 'JUBILEE', 'Jubilee Party', '#dc2626', 'fa-dove', 'Hon. Jeremiah Kioni', 'Pangani, Nairobi', 'FULLY_REGISTERED'),
(6, 'ROOTS', 'Roots Party of Kenya', '#16a34a', 'fa-seedling', 'Adam Kadir', 'Karen, Nairobi', 'FULLY_REGISTERED'),
(7, 'DAP-K', 'Democratic Action Party - Kenya', '#2563eb', 'fa-bullhorn', 'Dr. Eseli Simiyu', 'Kilimani, Nairobi', 'FULLY_REGISTERED'),
(8, 'TSP', 'The Service Party', '#ea580c', 'fa-heart', 'Mwenda Gatobu', 'Kilimani, Nairobi', 'FULLY_REGISTERED'),
(9, 'IND', 'Independent Candidates', '#6c757d', 'fa-user', 'Independent Registrar', 'National', 'FULLY_REGISTERED');

-- ---------------------------------------------------------------------
-- Users & Roles
-- Passwords:
--   admin / Admin@2026!
--   voter1 / voter123
--   observer1 / observer123
--   ruto_rep / party123
-- ---------------------------------------------------------------------
INSERT INTO users (id, username, password_hash, salt, role, email, phone) VALUES
(1, 'admin', '0afb51755bf8e9e467b7028bca8d2c70e771601b2ed6c349d51afb12bea79804', 's4lt_4dm1n_k3ny4_2026', 'SYSTEM_ADMINISTRATOR', 'admin@electoral-integrity.ke', '+254700000000'),
(2, 'voter1', 'ee81b833c14d5d484bd1dfc9f7f20bab025f8eb9f110e21ff57cfc602700372a', 's4lt_v0t3r_d3m0_2026', 'VOTER', 'citizen.voter@electoral-integrity.ke', '+254712000001'),
(3, 'observer1', '3d5ef439b8bc737039a0397feff9bb14238714fc04d603a74070ab9e1d882587', 's4lt_0bs_k3ny4_2026', 'ELECTION_OBSERVER', 'carter.center@electoral-watch.org', '+254700000001'),
(4, 'ruto_rep', '0c3fa4f40f2f4553b94a085b32ec65476a6cfbd788c037812eb13b30a5759ef4', 's4lt_prty_k3ny4_2026', 'POLITICAL_PARTY_ADMINISTRATOR', 'agent@uda.co.ke', '+254722000002');

-- ---------------------------------------------------------------------
-- Citizenship Verification (Mock National Population Database)
-- ---------------------------------------------------------------------
INSERT INTO citizenship_verifications (id, national_id, full_name, date_of_birth, citizenship_status, county_of_origin, is_verified) VALUES
(1, '12345678', 'Juma Mwangi Otieno', '2002-07-06', 'CITIZEN_BY_BIRTH', 'Siaya', TRUE),
(2, '23456789', 'Faith Wanjiku Mwangi', '1998-03-14', 'CITIZEN_BY_BIRTH', 'Kiambu', TRUE),
(3, '34567890', 'Brian Kiprop Cheruiyot', '1995-11-20', 'CITIZEN_BY_BIRTH', 'Uasin Gishu', TRUE),
(4, '45678901', 'Amina Hassan Mohamed', '2001-09-02', 'CITIZEN_BY_BIRTH', 'Mombasa', TRUE),
(5, '56789012', 'Kelvin Otieno Ochieng', '1999-05-18', 'CITIZEN_BY_BIRTH', 'Kisumu', TRUE),
(6, '99999999', 'John Doe (Foreign National)', '1990-01-01', 'NON_CITIZEN', 'Foreign', FALSE);

-- ---------------------------------------------------------------------
-- Voters
-- ---------------------------------------------------------------------
INSERT INTO voters (id, user_id, voter_number, national_id, full_name, date_of_birth, phone, residence_country, address_location, classification, biometric_token_hash, is_eligible, status) VALUES
(1, 2, '254789', '12345678', 'Juma Mwangi Otieno', '2002-07-06', '+254712000001', 'Kenya (Domestic)', 'Siaya, Ugenya', 'DOMESTIC', 'bio_hash_sha256_mock_face_fp_8a7c2b', TRUE, 'VERIFIED');

-- ---------------------------------------------------------------------
-- Elections
-- ---------------------------------------------------------------------
INSERT INTO elections (id, code, title, description, election_type, status, start_date, end_date, diaspora_allowed) VALUES
(1, 'GE-2027', 'Kenya General Election 2027', 'National General Election covering all 6 electoral levels across the 47 Counties and Diaspora', 'GENERAL', 'OPEN', '2026-08-01 06:00:00', '2027-08-15 18:00:00', TRUE),
(2, 'BYE-SIAYA-2026', 'Siaya County Senate By-Election', 'Special by-election for Siaya County Senatorial seat', 'BY_ELECTION', 'OPEN', '2026-10-01 06:00:00', '2026-11-01 17:00:00', FALSE),
(3, 'UNIV-STUDENT-2026', 'University Student Council Election', 'Departmental and Faculty Representative Election', 'STUDENT', 'OPEN', '2026-10-01 08:00:00', '2026-12-01 17:00:00', FALSE);

-- ---------------------------------------------------------------------
-- Election Positions (All 6 Constitutional Levels)
-- ---------------------------------------------------------------------
INSERT INTO election_positions (id, election_id, position_code, title, display_order, max_selections, ballot_color, icon_class) VALUES
(1, 1, 'PRES', 'President of the Republic of Kenya', 1, 1, '#f59e0b', 'fa-landmark-flag'),
(2, 1, 'GOV', 'County Governor (County Executive)', 2, 1, '#0284c7', 'fa-building-columns'),
(3, 1, 'SEN', 'County Senator (Upper House of Parliament)', 3, 1, '#d97706', 'fa-scale-balanced'),
(4, 1, 'WOMAN_REP', 'County Woman Representative (National Assembly)', 4, 1, '#9333ea', 'fa-venus'),
(5, 1, 'MP', 'Member of Parliament / National Assembly', 5, 1, '#16a34a', 'fa-users-line'),
(6, 1, 'MCA', 'Member of County Assembly (Ward Representative)', 6, 1, '#0d9488', 'fa-people-roof'),
(7, 3, 'CHAIR', 'Student Union Chairperson', 1, 1, '#3b82f6', 'fa-graduation-cap');

-- ---------------------------------------------------------------------
-- Candidates Across All 6 Constitutional Levels
-- ---------------------------------------------------------------------
INSERT INTO candidates (id, election_id, position_id, party_id, name, running_mate, electoral_area, photo_url, status, manifesto_summary) VALUES
-- Level 1: President
(1, 1, 1, 1, 'Hon. William Ruto', 'Hon. Rigathi Gachagua', 'National', 'assets/candidates/william_ruto.png', 'APPROVED', 'Bottom-Up Economic Transformation Agenda and digital governance modernization.'),
(2, 1, 1, 2, 'Hon. Raila Odinga', 'Hon. Martha Karua', 'National', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Social protection program, manufacturing revitalization, and universal healthcare.'),
(3, 1, 1, 6, 'Hon. George Wajackoyah', 'Justina Wamae', 'National', 'assets/candidates/george_wajackoyah.png', 'APPROVED', 'Alternative economic crops, governance decentralization, and civic accountability.'),
(4, 1, 1, 3, 'Hon. Kalonzo Musyoka', 'Hon. Andrew Sunkuli', 'National', 'assets/candidates/william_ruto.png', 'APPROVED', 'National reconciliation, economic devolution, and free education access.'),
-- Level 2: Governor
(5, 1, 2, 1, 'Hon. Johnson Sakaja', 'James Muchiri', 'Nairobi County', 'assets/candidates/william_ruto.png', 'APPROVED', 'Orderly city governance, school feeding program, and digital business licensing.'),
(6, 1, 2, 5, 'Hon. Polycarp Igathe', 'Philip Kaloki', 'Nairobi County', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Corporate city management, infrastructure overhaul, and sanitation transformation.'),
(7, 1, 2, 2, 'Hon. James Orengo', 'William Oduol', 'Siaya County', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Agricultural mechanization, youth empowerment, and healthcare equipment.'),
(8, 1, 2, 1, 'Hon. Susan Kihika', 'David Kones', 'Nakuru County', 'assets/candidates/william_ruto.png', 'APPROVED', 'Value addition in agriculture, clean water projects, and vocational training.'),
-- Level 3: Senator
(9, 1, 3, 2, 'Hon. Edwin Sifuna', NULL, 'Nairobi County', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Aggressive oversight of devolved funds and legislative protection for county workers.'),
(10, 1, 3, 1, 'Hon. Bishop Margaret Wanjiru', NULL, 'Nairobi County', 'assets/candidates/william_ruto.png', 'APPROVED', 'Community development advocacy and fair revenue sharing for urban counties.'),
(11, 1, 3, 2, 'Hon. Oburu Oginga', NULL, 'Siaya County', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Legislative empowerment of Lake Victoria regional blue economy and agriculture.'),
(12, 1, 3, 1, 'Hon. Tabitha Karanja Keroche', NULL, 'Nakuru County', 'assets/candidates/william_ruto.png', 'APPROVED', 'Industrial protection, indigenous manufacturing defense, and tax relief oversight.'),
-- Level 4: Woman Representative
(13, 1, 4, 2, 'Hon. Esther Passaris', NULL, 'Nairobi County', 'assets/candidates/raila_odinga.png', 'APPROVED', 'National Government Affirmative Action Fund (NGAAF) empowerment, gender protection.'),
(14, 1, 4, 1, 'Hon. Millicent Omanga', NULL, 'Nairobi County', 'assets/candidates/william_ruto.png', 'APPROVED', 'Mama Mboga small business grants, table banking capital, and women market access.'),
(15, 1, 4, 2, 'Hon. Dr. Christine Ombaka', NULL, 'Siaya County', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Girls education sponsorship, healthcare outreach, and maternal welfare clinics.'),
(16, 1, 4, 1, 'Hon. Liza Chelule', NULL, 'Nakuru County', 'assets/candidates/william_ruto.png', 'APPROVED', 'Women enterprise funding, rural clean energy initiatives, and widows welfare.'),
-- Level 5: Member of Parliament (National Assembly)
(17, 1, 5, 2, 'Hon. Tim Wanyonyi', NULL, 'Westlands Constituency', 'assets/candidates/raila_odinga.png', 'APPROVED', 'NG-CDF education bursaries, modern public school classrooms, and youth sports academies.'),
(18, 1, 5, 1, 'Hon. Nelson Havi', NULL, 'Westlands Constituency', 'assets/candidates/william_ruto.png', 'APPROVED', 'Rule of law defense, accountability in constituency funds, and slum titling deeds.'),
(19, 1, 5, 2, 'Hon. Phelix Odiwuor (Jalang\'o)', NULL, 'Lang\'ata Constituency', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Creative industry capitalization, vocational skill labs, and clean water piping.'),
(20, 1, 5, 2, 'Hon. Samuel Atandi', NULL, 'Alego Usonga Constituency', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Constituency road paving, irrigation support, and modern learning resource centres.'),
-- Level 6: Member of County Assembly
(21, 1, 6, 2, 'Hon. Robert Alai', NULL, 'Kileleshwa Ward', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Strict urban planning enforcement, garbage management, and street security lights.'),
(22, 1, 6, 1, 'Hon. Anthony Kiragu', NULL, 'Waithaka Ward', 'assets/candidates/william_ruto.png', 'APPROVED', 'Ward development priority funds, drainage rehabilitation, and youth artisan tools.'),
(23, 1, 6, 2, 'Hon. Rose Ogendo', NULL, 'Central Alego Ward', 'assets/candidates/raila_odinga.png', 'APPROVED', 'Community health promoter support, rural road grading, and market stalls upgrade.'),
(24, 1, 6, 3, 'Hon. Jeremiah Temba', NULL, 'Parklands Ward', 'assets/candidates/william_ruto.png', 'APPROVED', 'Public open spaces preservation, pedestrian pathways, and rapid ambulance coverage.');

-- ---------------------------------------------------------------------
-- Baseline Demonstration Vote Tallies (Educational Sample)
-- Reference Image:
--   William Ruto: 4,521,326 (54.2%)
--   Raila Odinga: 3,218,450 (38.6%)
--   George Wajackoyah: 527,842 (6.3%)
--   Others / Abstain: 98,221 (1.2%)
-- ---------------------------------------------------------------------
-- Note: In the application logic, real votes cast by users add dynamically to this baseline!

-- ---------------------------------------------------------------------
-- Cryptographic Audit Ledger Genesis & Historic Sample Chain
-- ---------------------------------------------------------------------
INSERT INTO cryptographic_audit_ledger (id, block_index, timestamp, event_type, user_id, role, action_description, ip_address, status, prev_hash, current_hash) VALUES
(1, 1, 1750141200000, 'GENESIS_BLOCK', 'SYSTEM', 'SYSTEM', 'Platform genesis block initialized with SHA-256 tamper-evident chaining', '127.0.0.1', 'SUCCESS', '0000000000000000000000000000000000000000000000000000000000000000', '1a729e8431bf698e3b2e77e023f044bb7cf8813bc6a745c1106e23438a37f591'),
(2, 2, 1750143600000, 'ELECTION_CREATION', 'admin', 'SYSTEM_ADMINISTRATOR', 'General Election 2027 created and positions configured', '192.168.1.10', 'SUCCESS', '1a729e8431bf698e3b2e77e023f044bb7cf8813bc6a745c1106e23438a37f591', '4c8901ba32d4e892cfa712903fe41908234ab1c8902d334511ab7289c091d332'),
(3, 3, 1750146000000, 'CANDIDATE_APPROVAL', 'admin', 'ELECTION_ADMINISTRATOR', 'Approved presidential nominations for UDA, ODM, and KANU', '192.168.1.10', 'SUCCESS', '4c8901ba32d4e892cfa712903fe41908234ab1c8902d334511ab7289c091d332', '8e7102ccba44091a12398402ffab908341902ba334912904838120ccba8912ef'),
(4, 4, 1750148400000, 'VOTER_REGISTRATION', '254789', 'VOTER', 'Voter Juma Mwangi Otieno (ID: 12345678) registered and citizenship verified', '105.160.22.4', 'SUCCESS', '8e7102ccba44091a12398402ffab908341902ba334912904838120ccba8912ef', '2a19840bca87192340812903840291ba480912bc89104829381023ba491024bc');

-- ---------------------------------------------------------------------
-- Pre-populated Fraud Reports (Sample)
-- ---------------------------------------------------------------------
INSERT INTO fraud_reports (id, case_number, category, reporter_contact, electoral_location, description, status, investigator_notes) VALUES
(1, 'KE-REP-2026-1042', 'BRIBERY', '+254722123456', 'Kibera Polling Station 4, Nairobi', 'Individual attempting to distribute food vouchers in exchange for ballot slips within 200m perimeter.', 'UNDER_INVESTIGATION', 'Forwarded to local police integrity unit. CCTV footage being retrieved.'),
(2, 'KE-REP-2026-1088', 'IMPERSONATION', '+254733987654', 'Eldoret North Ward Polling Center', 'Attempted vote with duplicate voter ID card detected by biometric check.', 'RESOLVED', 'Suspect detained by security. Biometric mismatch confirmed.');

-- ---------------------------------------------------------------------
-- System Settings (Including M-Pesa / Gateways from existing project)
-- ---------------------------------------------------------------------
INSERT INTO system_settings (setting_key, setting_value) VALUES
('registrationFee', '0.0'),
('candidateFee', '100.0'),
('payoutMethod', 'M-Pesa'),
('payoutDetails', '0700000000'),
('adminBankName', 'National Bank of Kenya'),
('adminBankAccount', '0100 2000 3000 4000'),
('adminBankAccName', 'Kenya Electoral Trust Fund'),
('mpesaMode', 'DEMO'),
('mpesaShortcode', '174379'),
('paymentGateway', 'INTASEND'),
('electionActive', 'true'),
('kevieSensitivity', 'HIGH');
