package org.kenya.electoral.repository;

import org.kenya.electoral.model.*;
import org.kenya.electoral.security.PasswordSecurity;
import org.kenya.electoral.util.CryptoUtil;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe Central Repository for the Kenya Electoral Platform.
 * Pre-populated with baseline demonstration data matching the reference architecture.
 */
public class DataStore {

    private static final DataStore INSTANCE = new DataStore();

    public static DataStore getInstance() {
        return INSTANCE;
    }

    // Entity Maps
    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<Long, Voter> voters = new ConcurrentHashMap<>();
    private final Map<String, Voter> votersByNationalId = new ConcurrentHashMap<>();
    private final Map<String, Voter> votersByVoterNumber = new ConcurrentHashMap<>();
    private final Map<Long, Voter> votersByUserId = new ConcurrentHashMap<>();
    private final Map<String, CitizenshipRecord> citizenshipDb = new ConcurrentHashMap<>();

    private final Map<Long, Election> elections = new ConcurrentHashMap<>();
    private final Map<Long, List<Position>> positionsByElection = new ConcurrentHashMap<>();
    private final Map<Long, Position> positionsById = new ConcurrentHashMap<>();
    private final Map<Long, PoliticalParty> parties = new ConcurrentHashMap<>();
    private final Map<String, PoliticalParty> partiesByCode = new ConcurrentHashMap<>();
    private final Map<Long, Candidate> candidates = new ConcurrentHashMap<>();

    // Ballot Vault & Receipts (Ballot secrecy: Ballots do NOT link to voter IDs!)
    private final List<Ballot> anonymousBallotVault = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, VoteReceipt> voteReceipts = new ConcurrentHashMap<>();

    // Audit Ledger (Cryptographic SHA-256 Chained Blocks)
    private final List<AuditLogEntry> auditLedger = Collections.synchronizedList(new ArrayList<>());

    // Fraud Reports & K-EVIE Alerts
    private final Map<String, FraudReport> fraudReports = new ConcurrentHashMap<>();
    private final List<KevieAlert> kevieAlerts = Collections.synchronizedList(new ArrayList<>());

    // Persistent Settings
    private final Map<String, String> settings = new ConcurrentHashMap<>();

    // ID Generators
    private final AtomicLong userIdGen = new AtomicLong(100);
    private final AtomicLong voterIdGen = new AtomicLong(100);
    private final AtomicLong electionIdGen = new AtomicLong(10);
    private final AtomicLong positionIdGen = new AtomicLong(20);
    private final AtomicLong partyIdGen = new AtomicLong(20);
    private final AtomicLong candidateIdGen = new AtomicLong(50);
    private final AtomicLong ballotIdGen = new AtomicLong(1);
    private final AtomicLong auditIdGen = new AtomicLong(1);
    private final AtomicLong fraudIdGen = new AtomicLong(10);
    private final AtomicLong alertIdGen = new AtomicLong(1);

    // Demonstration metric counters (dynamically updated)
    private final AtomicLong totalRegisteredVoters = new AtomicLong(8432120);
    private final AtomicLong verifiedCitizens = new AtomicLong(8278904);
    private final AtomicLong eligibleVoters = new AtomicLong(8201563);
    private final AtomicLong ballotsIssued = new AtomicLong(8201102);
    private final AtomicLong votesCast = new AtomicLong(8178654);

    private DataStore() {
        seedInitialData();
    }

    private void seedInitialData() {
        // 1. Political Parties (Officially Registered with ORPP)
        saveParty(new PoliticalParty(1, "UDA", "United Democratic Alliance (Kenya Kwanza)", "#ffd700", "fa-wheelbarrow", "Sen. Hassan Omar", "Hustler Plaza, Ngong Road, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(2, "ODM", "Orange Democratic Movement (Azimio)", "#ff7700", "fa-lemon", "Sen. Edwin Sifuna", "Chungwa House, Lavington, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(3, "WIPER", "Wiper Democratic Movement", "#0047ab", "fa-umbrella", "Sen. Shakila Abdalla", "Wiper House, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(4, "KANU", "Kenya African National Union", "#c8102e", "fa-feather-pointed", "George Wainaina", "KICC 4th Floor, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(5, "JUBILEE", "Jubilee Party", "#dc2626", "fa-dove", "Hon. Jeremiah Kioni", "Pangani, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(6, "ROOTS", "Roots Party of Kenya", "#16a34a", "fa-seedling", "Adam Kadir", "Karen, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(7, "DAP-K", "Democratic Action Party - Kenya", "#2563eb", "fa-bullhorn", "Dr. Eseli Simiyu", "Kilimani, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(8, "TSP", "The Service Party", "#ea580c", "fa-heart", "Mwenda Gatobu", "Kilimani, Nairobi", "FULLY_REGISTERED"));
        saveParty(new PoliticalParty(9, "IND", "Independent Candidates", "#6c757d", "fa-user", "Independent Registrar", "National", "FULLY_REGISTERED"));

        // 2. Default Users & Passwords
        String adminSalt = "s4lt_4dm1n_k3ny4_2026";
        User adminUser = new User(1, "admin", PasswordSecurity.hashPassword("Admin@2026!", adminSalt),
                adminSalt, Role.SYSTEM_ADMINISTRATOR, "admin@electoral-integrity.ke", "+254700000000");
        saveUser(adminUser);

        String voterSalt = "s4lt_v0t3r_d3m0_2026";
        User demoVoterUser = new User(2, "voter1", PasswordSecurity.hashPassword("voter123", voterSalt),
                voterSalt, Role.VOTER, "citizen.voter@electoral-integrity.ke", "+254712000001");
        saveUser(demoVoterUser);

        String obsSalt = "s4lt_0bs_k3ny4_2026";
        User observerUser = new User(3, "observer1", PasswordSecurity.hashPassword("observer123", obsSalt),
                obsSalt, Role.ELECTION_OBSERVER, "observer@electoral-watch.org", "+254700000002");
        saveUser(observerUser);

        String partySalt = "s4lt_prty_k3ny4_2026";
        User partyUser = new User(4, "party_agent", PasswordSecurity.hashPassword("party123", partySalt),
                partySalt, Role.POLITICAL_PARTY_ADMINISTRATOR, "agent@party.co.ke", "+254700000003");
        saveUser(partyUser);

        // 3. Mock National Population Records
        citizenshipDb.put("12345678", new CitizenshipRecord("12345678", "Juma Mwangi Otieno", "2002-07-06", "CITIZEN_BY_BIRTH", "Nairobi", true));
        citizenshipDb.put("23456789", new CitizenshipRecord("23456789", "Faith Wanjiku Mwangi", "1998-03-14", "CITIZEN_BY_BIRTH", "Kiambu", true));
        citizenshipDb.put("34567890", new CitizenshipRecord("34567890", "Brian Kiprop Cheruiyot", "1995-11-20", "CITIZEN_BY_BIRTH", "Uasin Gishu", true));
        citizenshipDb.put("45678901", new CitizenshipRecord("45678901", "Amina Hassan Mohamed", "2001-09-02", "CITIZEN_BY_BIRTH", "Mombasa", true));
        citizenshipDb.put("56789012", new CitizenshipRecord("56789012", "Kelvin Otieno Ochieng", "1999-05-18", "CITIZEN_BY_BIRTH", "Kisumu", true));
        citizenshipDb.put("99999999", new CitizenshipRecord("99999999", "Foreign National (Sample)", "1990-01-01", "NON_CITIZEN", "Foreign", false));

        // 4. Pre-registered Demo Voter (Sample Citizen Profile)
        Voter demoVoter = new Voter(1, 2, "254789", "12345678", "Juma Mwangi Otieno",
                "2002-07-06", "+254712000001", "Kenya (Domestic)", "Nairobi, Westlands", "DOMESTIC");
        demoVoter.setBiometricTokenHash("bio_hash_sha256_mock_face_fp_8a7c2b");
        demoVoter.setStatus("VERIFIED");
        saveVoter(demoVoter);

        // 5. Configurable Elections
        Election genElection = new Election(1, "GE-2027", "Kenya General Election 2027",
                "National General Election covering all 6 electoral levels across the 47 Counties and Diaspora",
                "GENERAL", "OPEN", "2026-08-01 06:00:00", "2027-08-15 18:00:00", true);
        saveElection(genElection);

        Election siayaElection = new Election(2, "BYE-SIAYA-2026", "Siaya County Senate By-Election",
                "Special by-election for Siaya County Senatorial seat",
                "BY_ELECTION", "OPEN", "2026-10-01 06:00:00", "2026-11-01 17:00:00", false);
        saveElection(siayaElection);

        Election studentElection = new Election(3, "UNIV-STUDENT-2026", "University Student Council Election",
                "Departmental and Faculty Representative Election (VoteSphere Integrated)",
                "STUDENT", "OPEN", "2026-10-01 08:00:00", "2026-12-01 17:00:00", false);
        saveElection(studentElection);

        // 6. All 6 Constitutional Election Levels (General Election 2027)
        savePosition(new Position(1, 1, "PRES", "President of the Republic of Kenya", 1, 1, "#f59e0b", "fa-landmark-flag"));
        savePosition(new Position(2, 1, "GOV", "County Governor (County Executive)", 2, 1, "#0284c7", "fa-building-columns"));
        savePosition(new Position(3, 1, "SEN", "County Senator (Upper House of Parliament)", 3, 1, "#d97706", "fa-scale-balanced"));
        savePosition(new Position(4, 1, "WOMAN_REP", "County Woman Representative (National Assembly)", 4, 1, "#9333ea", "fa-venus"));
        savePosition(new Position(5, 1, "MP", "Member of Parliament / National Assembly", 5, 1, "#16a34a", "fa-users-line"));
        savePosition(new Position(6, 1, "MCA", "Member of County Assembly (Ward Representative)", 6, 1, "#0d9488", "fa-people-roof"));
        savePosition(new Position(7, 3, "CHAIR", "Student Union Chairperson", 1, 1, "#3b82f6", "fa-graduation-cap"));

        // 7. Candidates Across All 6 Electoral Levels
        // Level 1: President
        saveCandidate(new Candidate(1, 1, 1, 1, "Hon. William Ruto", "Hon. Rigathi Gachagua",
                "National", "assets/candidates/william_ruto.png", "APPROVED",
                "Bottom-Up Economic Transformation Agenda and digital governance modernization.", 4521326L));
        saveCandidate(new Candidate(2, 1, 1, 2, "Hon. Raila Odinga", "Hon. Martha Karua",
                "National", "assets/candidates/raila_odinga.png", "APPROVED",
                "Social protection program, manufacturing revitalization, and universal healthcare.", 3218450L));
        saveCandidate(new Candidate(3, 1, 1, 6, "Hon. George Wajackoyah", "Justina Wamae",
                "National", "assets/candidates/george_wajackoyah.png", "APPROVED",
                "Alternative economic crops, governance decentralization, and civic accountability.", 527842L));
        saveCandidate(new Candidate(4, 1, 1, 3, "Hon. Kalonzo Musyoka", "Hon. Andrew Sunkuli",
                "National", "assets/candidates/william_ruto.png", "APPROVED",
                "National reconciliation, economic devolution, and free education access.", 1189400L));

        // Level 2: County Governor
        saveCandidate(new Candidate(5, 1, 2, 1, "Hon. Johnson Sakaja", "James Muchiri",
                "Nairobi County", "assets/candidates/william_ruto.png", "APPROVED",
                "Orderly city governance, school feeding program, and digital business licensing.", 3420110L));
        saveCandidate(new Candidate(6, 1, 2, 5, "Hon. Polycarp Igathe", "Philip Kaloki",
                "Nairobi County", "assets/candidates/raila_odinga.png", "APPROVED",
                "Corporate city management, infrastructure overhaul, and sanitation transformation.", 2890450L));
        saveCandidate(new Candidate(7, 1, 2, 2, "Hon. James Orengo", "William Oduol",
                "Siaya County", "assets/candidates/raila_odinga.png", "APPROVED",
                "Agricultural mechanization, youth empowerment, and healthcare equipment.", 890200L));
        saveCandidate(new Candidate(8, 1, 2, 1, "Hon. Susan Kihika", "David Kones",
                "Nakuru County", "assets/candidates/william_ruto.png", "APPROVED",
                "Value addition in agriculture, clean water projects, and vocational training.", 1120400L));

        // Level 3: County Senator
        saveCandidate(new Candidate(9, 1, 3, 2, "Hon. Edwin Sifuna", null,
                "Nairobi County", "assets/candidates/raila_odinga.png", "APPROVED",
                "Aggressive oversight of devolved funds and legislative protection for county workers.", 3612400L));
        saveCandidate(new Candidate(10, 1, 3, 1, "Hon. Bishop Margaret Wanjiru", null,
                "Nairobi County", "assets/candidates/william_ruto.png", "APPROVED",
                "Community development advocacy and fair revenue sharing for urban counties.", 2610300L));
        saveCandidate(new Candidate(11, 1, 3, 2, "Hon. Oburu Oginga", null,
                "Siaya County", "assets/candidates/raila_odinga.png", "APPROVED",
                "Legislative empowerment of Lake Victoria regional blue economy and agriculture.", 945800L));
        saveCandidate(new Candidate(12, 1, 3, 1, "Hon. Tabitha Karanja Keroche", null,
                "Nakuru County", "assets/candidates/william_ruto.png", "APPROVED",
                "Industrial protection, indigenous manufacturing defense, and tax relief oversight.", 1020300L));

        // Level 4: County Woman Representative
        saveCandidate(new Candidate(13, 1, 4, 2, "Hon. Esther Passaris", null,
                "Nairobi County", "assets/candidates/raila_odinga.png", "APPROVED",
                "National Government Affirmative Action Fund (NGAAF) empowerment, gender protection.", 3510800L));
        saveCandidate(new Candidate(14, 1, 4, 1, "Hon. Millicent Omanga", null,
                "Nairobi County", "assets/candidates/william_ruto.png", "APPROVED",
                "Mama Mboga small business grants, table banking capital, and women market access.", 2750400L));
        saveCandidate(new Candidate(15, 1, 4, 2, "Hon. Dr. Christine Ombaka", null,
                "Siaya County", "assets/candidates/raila_odinga.png", "APPROVED",
                "Girls education sponsorship, healthcare outreach, and maternal welfare clinics.", 912300L));
        saveCandidate(new Candidate(16, 1, 4, 1, "Hon. Liza Chelule", null,
                "Nakuru County", "assets/candidates/william_ruto.png", "APPROVED",
                "Women enterprise funding, rural clean energy initiatives, and widows welfare.", 1050100L));

        // Level 5: Member of Parliament / National Assembly
        saveCandidate(new Candidate(17, 1, 5, 2, "Hon. Tim Wanyonyi", null,
                "Westlands Constituency", "assets/candidates/raila_odinga.png", "APPROVED",
                "NG-CDF education bursaries, modern public school classrooms, and youth sports academies.", 58400L));
        saveCandidate(new Candidate(18, 1, 5, 1, "Hon. Nelson Havi", null,
                "Westlands Constituency", "assets/candidates/william_ruto.png", "APPROVED",
                "Rule of law defense, accountability in constituency funds, and slum titling deeds.", 34200L));
        saveCandidate(new Candidate(19, 1, 5, 2, "Hon. Phelix Odiwuor (Jalang'o)", null,
                "Lang'ata Constituency", "assets/candidates/raila_odinga.png", "APPROVED",
                "Creative industry capitalization, vocational skill labs, and clean water piping.", 65100L));
        saveCandidate(new Candidate(20, 1, 5, 2, "Hon. Samuel Atandi", null,
                "Alego Usonga Constituency", "assets/candidates/raila_odinga.png", "APPROVED",
                "Constituency road paving, irrigation support, and modern learning resource centres.", 72400L));

        // Level 6: Member of County Assembly (Ward Rep)
        saveCandidate(new Candidate(21, 1, 6, 2, "Hon. Robert Alai", null,
                "Kileleshwa Ward", "assets/candidates/raila_odinga.png", "APPROVED",
                "Strict urban planning enforcement, garbage management, and street security lights.", 14800L));
        saveCandidate(new Candidate(22, 1, 6, 1, "Hon. Anthony Kiragu", null,
                "Waithaka Ward", "assets/candidates/william_ruto.png", "APPROVED",
                "Ward development priority funds, drainage rehabilitation, and youth artisan tools.", 16200L));
        saveCandidate(new Candidate(23, 1, 6, 2, "Hon. Rose Ogendo", null,
                "Central Alego Ward", "assets/candidates/raila_odinga.png", "APPROVED",
                "Community health promoter support, rural road grading, and market stalls upgrade.", 18300L));
        saveCandidate(new Candidate(24, 1, 6, 3, "Hon. Jeremiah Temba", null,
                "Parklands Ward", "assets/candidates/william_ruto.png", "APPROVED",
                "Public open spaces preservation, pedestrian pathways, and rapid ambulance coverage.", 11500L));

        // 8. Cryptographic Audit Genesis & Chain
        String genesisHash = CryptoUtil.sha256Hex("GENESIS_BLOCK_KENYA_ELECTORAL_INTEGRITY_2026");
        auditLedger.add(new AuditLogEntry(1, 1, System.currentTimeMillis() - 7200000,
                "GENESIS_BLOCK", "SYSTEM", "SYSTEM",
                "Platform genesis block initialized with SHA-256 tamper-evident chaining",
                "127.0.0.1", "SUCCESS",
                "0000000000000000000000000000000000000000000000000000000000000000", genesisHash));

        recordAuditLog("ELECTION_CREATION", "admin", "SYSTEM_ADMINISTRATOR",
                "General Election 2027 configured and published", "192.168.1.10", "SUCCESS");
        recordAuditLog("CANDIDATE_APPROVAL", "admin", "ELECTION_ADMINISTRATOR",
                "Approved presidential candidate nominations for UDA, ODM, and KANU", "192.168.1.10", "SUCCESS");
        recordAuditLog("VOTER_REGISTRATION", "254789", "VOTER",
                "Voter Juma Mwangi Otieno (ID: 12345678) registered and citizenship verified", "105.160.22.4", "SUCCESS");

        // 9. Sample Fraud Reports
        saveFraudReport(new FraudReport(1, "KE-REP-2026-1042", "BRIBERY", "+254722000010",
                "Kibera Polling Station 4, Nairobi",
                "Individual attempting to distribute food vouchers in exchange for ballot slips within 200m perimeter.",
                "UNDER_INVESTIGATION", "Forwarded to local police integrity unit. CCTV footage being retrieved."));

        saveFraudReport(new FraudReport(2, "KE-REP-2026-1088", "IMPERSONATION", "+254733000020",
                "Eldoret North Ward Polling Center",
                "Attempted vote with duplicate voter ID card detected by biometric check.",
                "RESOLVED", "Suspect detained by security. Biometric mismatch confirmed."));

        // 10. Sample K-EVIE AI Anomaly Alert
        kevieAlerts.add(new KevieAlert(alertIdGen.getAndIncrement(), 15, "LOW",
                "BASELINE_SECURITY_HEALTH",
                "All voting velocity parameters within normal expected bounds. No credential attacks detected.",
                "SYSTEM_WIDE", "Continue standard biometric and ledger monitoring."));

        // 11. Initial Settings (Combined with user's existing settings)
        settings.put("registrationFee", "0.0");
        settings.put("candidateFee", "100.0");
        settings.put("payoutMethod", "M-Pesa");
        settings.put("payoutDetails", "0700000000");
        settings.put("adminBankName", "National Bank of Kenya");
        settings.put("adminBankAccount", "0100 2000 3000 4000");
        settings.put("adminBankAccName", "Kenya Electoral Trust Fund");
        settings.put("mpesaMode", "DEMO");
        settings.put("mpesaShortcode", "174379");
        settings.put("paymentGateway", "INTASEND");
        settings.put("electionActive", "true");
        settings.put("kevieSensitivity", "HIGH");
    }

    // --- User & Voter Methods ---
    public void saveUser(User user) {
        users.put(user.getId(), user);
        usersByUsername.put(user.getUsername().toLowerCase(), user);
    }

    public User getUserById(long id) { return users.get(id); }
    public User getUserByUsername(String username) {
        if (username == null) return null;
        return usersByUsername.get(username.trim().toLowerCase());
    }

    public void saveVoter(Voter voter) {
        voters.put(voter.getId(), voter);
        votersByNationalId.put(voter.getNationalId().trim(), voter);
        votersByVoterNumber.put(voter.getVoterNumber().trim(), voter);
        votersByUserId.put(voter.getUserId(), voter);
    }

    public Voter getVoterById(long id) { return voters.get(id); }
    public Voter getVoterByNationalId(String nationalId) {
        if (nationalId == null) return null;
        return votersByNationalId.get(nationalId.trim());
    }
    public Voter getVoterByVoterNumber(String voterNumber) {
        if (voterNumber == null) return null;
        return votersByVoterNumber.get(voterNumber.trim());
    }
    public Voter getVoterByUserId(long userId) { return votersByUserId.get(userId); }
    public Collection<Voter> getAllVoters() { return voters.values(); }

    public CitizenshipRecord getCitizenshipRecord(String nationalId) {
        if (nationalId == null) return null;
        return citizenshipDb.get(nationalId.trim());
    }

    // --- Election & Candidate Methods ---
    public void saveElection(Election election) {
        elections.put(election.getId(), election);
    }
    public Election getElectionById(long id) { return elections.get(id); }
    public Collection<Election> getAllElections() { return elections.values(); }

    public void savePosition(Position position) {
        positionsById.put(position.getId(), position);
        positionsByElection.computeIfAbsent(position.getElectionId(), k -> new ArrayList<>()).add(position);
    }
    public List<Position> getPositionsForElection(long electionId) {
        return positionsByElection.getOrDefault(electionId, Collections.emptyList());
    }
    public Position getPositionById(long id) { return positionsById.get(id); }

    public void saveParty(PoliticalParty party) {
        parties.put(party.getId(), party);
        if (party.getCode() != null) {
            partiesByCode.put(party.getCode().trim().toUpperCase(), party);
        }
    }
    public PoliticalParty getPartyById(long id) { return parties.get(id); }
    public PoliticalParty getPartyByCode(String code) {
        if (code == null) return null;
        return partiesByCode.get(code.trim().toUpperCase());
    }
    public Collection<PoliticalParty> getAllParties() { return parties.values(); }

    public void saveCandidate(Candidate candidate) { candidates.put(candidate.getId(), candidate); }
    public Candidate getCandidateById(long id) { return candidates.get(id); }
    public Collection<Candidate> getAllCandidates() { return candidates.values(); }
    public List<Candidate> getCandidatesForElection(long electionId) {
        List<Candidate> result = new ArrayList<>();
        for (Candidate c : candidates.values()) {
            if (c.getElectionId() == electionId) result.add(c);
        }
        return result;
    }

    // --- Ballot Vault & Receipts (Ballot Secrecy) ---
    public void recordAnonymousBallot(Ballot ballot) {
        anonymousBallotVault.add(ballot);
        votesCast.incrementAndGet();
    }
    public List<Ballot> getBallotsForElection(long electionId) {
        List<Ballot> result = new ArrayList<>();
        synchronized (anonymousBallotVault) {
            for (Ballot b : anonymousBallotVault) {
                if (b.getElectionId() == electionId) result.add(b);
            }
        }
        return result;
    }

    public void saveVoteReceipt(VoteReceipt receipt) {
        voteReceipts.put(receipt.getReceiptCode(), receipt);
        ballotsIssued.incrementAndGet();
    }
    public VoteReceipt getVoteReceipt(String code) {
        if (code == null) return null;
        return voteReceipts.get(code.trim().toUpperCase());
    }

    // --- Cryptographic Audit Ledger ---
    public synchronized AuditLogEntry recordAuditLog(String eventType, String userId, String role,
                                                    String description, String ipAddress, String status) {
        long blockIndex = auditLedger.size() + 1;
        String prevHash = auditLedger.isEmpty() ? "0000000000000000000000000000000000000000000000000000000000000000"
                : auditLedger.get(auditLedger.size() - 1).getCurrentHash();

        long timestamp = System.currentTimeMillis();
        String payload = blockIndex + ":" + timestamp + ":" + eventType + ":" + userId + ":" + role + ":" + description + ":" + prevHash;
        String currentHash = CryptoUtil.sha256Hex(payload);

        AuditLogEntry entry = new AuditLogEntry(auditIdGen.getAndIncrement(), blockIndex, timestamp,
                eventType, userId, role, description, ipAddress, status, prevHash, currentHash);
        auditLedger.add(entry);
        return entry;
    }

    public List<AuditLogEntry> getAuditLedger() {
        synchronized (auditLedger) {
            return new ArrayList<>(auditLedger);
        }
    }

    // --- Fraud Reports & K-EVIE ---
    public void saveFraudReport(FraudReport report) {
        fraudReports.put(report.getCaseNumber(), report);
    }
    public FraudReport getFraudReport(String caseNumber) {
        if (caseNumber == null) return null;
        return fraudReports.get(caseNumber.trim().toUpperCase());
    }
    public Collection<FraudReport> getAllFraudReports() { return fraudReports.values(); }

    public void addKevieAlert(KevieAlert alert) {
        kevieAlerts.add(0, alert);
    }
    public List<KevieAlert> getKevieAlerts() {
        synchronized (kevieAlerts) {
            return new ArrayList<>(kevieAlerts);
        }
    }

    // --- Settings & Counters ---
    public String getSetting(String key, String defaultValue) {
        return settings.getOrDefault(key, defaultValue);
    }
    public void setSetting(String key, String value) {
        settings.put(key, value);
    }

    public long getTotalRegisteredVoters() { return totalRegisteredVoters.get(); }
    public void incrementRegisteredVoters() { totalRegisteredVoters.incrementAndGet(); }
    public long getVerifiedCitizens() { return verifiedCitizens.get(); }
    public void incrementVerifiedCitizens() { verifiedCitizens.incrementAndGet(); }
    public long getEligibleVoters() { return eligibleVoters.get(); }
    public void incrementEligibleVoters() { eligibleVoters.incrementAndGet(); }
    public long getBallotsIssued() { return ballotsIssued.get(); }
    public long getVotesCast() { return votesCast.get(); }

    public long nextUserId() { return userIdGen.getAndIncrement(); }
    public long nextVoterId() { return voterIdGen.getAndIncrement(); }
    public long nextElectionId() { return electionIdGen.getAndIncrement(); }
    public long nextPositionId() { return positionIdGen.getAndIncrement(); }
    public long nextPartyId() { return partyIdGen.getAndIncrement(); }
    public long nextCandidateId() { return candidateIdGen.getAndIncrement(); }
    public long nextBallotId() { return ballotIdGen.getAndIncrement(); }
    public long nextFraudId() { return fraudIdGen.getAndIncrement(); }
}
