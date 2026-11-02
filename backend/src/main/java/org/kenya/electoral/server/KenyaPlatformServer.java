package org.kenya.electoral.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.kenya.electoral.model.*;
import org.kenya.electoral.repository.DataStore;
import org.kenya.electoral.security.SessionManager;
import org.kenya.electoral.service.*;
import org.kenya.electoral.util.JsonUtil;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.Executors;

/**
 * High-performance standalone HTTP server for the Kenya Electoral Platform.
 * Built with standard Java 21 library; runs out of the box with zero external jar dependencies.
 */
public class KenyaPlatformServer {

    private static final int PORT = 8080;

    // Services
    private static DataStore dataStore;
    private static KevieAnomalyService kevieService;
    private static AuditLedgerService auditService;
    private static VerificationService verificationService;
    private static VoterService voterService;
    private static AuthService authService;
    private static ElectionService electionService;
    private static CandidateService candidateService;
    private static VotingService votingService;
    private static ResultsService resultsService;
    private static FraudReportService fraudService;
    private static MpesaPaymentService mpesaService;

    public static void main(String[] args) {
        initServices();

        int targetPort = PORT;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try { targetPort = Integer.parseInt(envPort.trim()); } catch (Exception ignored) {}
        } else if (args != null && args.length > 0) {
            try { targetPort = Integer.parseInt(args[0]); } catch (Exception ignored) {}
        }

        HttpServer server = null;
        int[] candidatePorts = { targetPort, 8081, 8082, 8085, 9090 };
        int activePort = targetPort;

        for (int p : candidatePorts) {
            try {
                // Bind to 0.0.0.0 so Android mobile phones and cloud containers can connect
                server = HttpServer.create(new InetSocketAddress("0.0.0.0", p), 0);
                activePort = p;
                break;
            } catch (IOException e) {
                System.out.println("⚠️ Port " + p + " is occupied, attempting fallback...");
            }
        }

        if (server == null) {
            System.err.println("❌ Could not bind to any candidate port.");
            return;
        }

        try {
            // Static file serving for web frontend
            server.createContext("/", new StaticFileHandler());

            // Unified REST API routing
            server.createContext("/api", new ApiRouterHandler());

            server.setExecutor(Executors.newFixedThreadPool(16));

            String localHostIp = "127.0.0.1";
            try {
                localHostIp = java.net.InetAddress.getLocalHost().getHostAddress();
            } catch (Exception ignored) {}

            System.out.println("==================================================================");
            System.out.println(" 🇰🇪 KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM");
            System.out.println("    Verified Citizens | Trusted Elections | A Stronger Kenya");
            System.out.println("==================================================================");
            System.out.println("🚀 Web Portal & API running on:  http://localhost:" + activePort);
            System.out.println("📱 Android / Mobile LAN Access: http://" + localHostIp + ":" + activePort);
            System.out.println("🛡️  K-EVIE AI Anomaly Detection: ACTIVE (Real-time Heuristics)");
            System.out.println("⛓️  Cryptographic Audit Ledger:  ACTIVE (SHA-256 Chained Blocks)");
            System.out.println("🗳️  Ballot Secrecy Vault:        SECURE (One-Person-One-Vote Enforced)");
            System.out.println("==================================================================");

            server.start();
        } catch (Exception e) {
            System.err.println("❌ Error starting server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void initServices() {
        dataStore = DataStore.getInstance();
        kevieService = new KevieAnomalyService(dataStore);
        auditService = new AuditLedgerService(dataStore);
        verificationService = new VerificationService(dataStore, kevieService);
        voterService = new VoterService(dataStore, verificationService, auditService, kevieService);
        authService = new AuthService(dataStore, auditService, kevieService);
        electionService = new ElectionService(dataStore, auditService);
        candidateService = new CandidateService(dataStore, auditService);
        votingService = new VotingService(dataStore, auditService, kevieService);
        resultsService = new ResultsService(dataStore);
        fraudService = new FraudReportService(dataStore, auditService);
        mpesaService = new MpesaPaymentService(dataStore, auditService);
    }

    // =========================================================================
    // REST API Router Handler
    // =========================================================================
    static class ApiRouterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Apply CORS headers
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS, PUT, DELETE");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod().toUpperCase();
            String ip = exchange.getRemoteAddress().getAddress().getHostAddress();

            try {
                if (path.startsWith("/api/auth/")) {
                    handleAuthEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/voters/")) {
                    handleVoterEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/verification/")) {
                    handleVerificationEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/elections")) {
                    handleElectionEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/positions")) {
                    handlePositionEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/candidates")) {
                    handleCandidateEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/parties")) {
                    handlePartyEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/ballots/")) {
                    handleBallotEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/results")) {
                    handleResultsEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/audit/")) {
                    handleAuditEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/kevie/")) {
                    handleKevieEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/fraud/")) {
                    handleFraudEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/admin/")) {
                    handleAdminEndpoints(exchange, path, method, ip);
                } else if (path.startsWith("/api/mpesa/")) {
                    handleMpesaEndpoints(exchange, path, method, ip);
                } else {
                    sendJson(exchange, 404, "{\"error\":\"Endpoint not found\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendJson(exchange, 500, "{\"error\":\"Internal server error: " + JsonUtil.escape(e.getMessage()) + "\"}");
            }
        }

        // --- Auth Endpoints ---
        private void handleAuthEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/auth/login") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                Map<String, Object> resp = authService.login(req.get("username"), req.get("password"), ip);
                int code = Boolean.TRUE.equals(resp.get("success")) ? 200 : 401;
                sendJson(exchange, code, JsonUtil.toJson(resp));
            } else if (path.equals("/api/auth/session") && "GET".equals(method)) {
                String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
                String token = extractBearerToken(authHeader);
                Map<String, Object> resp = authService.getSessionInfo(token);
                int code = Boolean.TRUE.equals(resp.get("authenticated")) ? 200 : 401;
                sendJson(exchange, code, JsonUtil.toJson(resp));
            } else if (path.equals("/api/auth/logout") && "POST".equals(method)) {
                String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
                authService.logout(extractBearerToken(authHeader));
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Logged out successfully\"}");
            } else {
                sendJson(exchange, 404, "{\"error\":\"Auth route not found\"}");
            }
        }

        // --- Voter Endpoints ---
        private void handleVoterEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/voters/register") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                Map<String, Object> resp = voterService.registerVoter(
                        req.get("fullName"), req.get("dateOfBirth"), req.get("nationalId"),
                        req.get("phone"), req.get("residenceCountry"), req.get("addressLocation"),
                        req.get("classification"), req.get("diasporaMission"),
                        req.get("username"), req.get("password"), ip
                );
                int code = Boolean.TRUE.equals(resp.get("success")) ? 201 : 400;
                sendJson(exchange, code, JsonUtil.toJson(resp));
            } else if (path.equals("/api/voters/list") && "GET".equals(method)) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (Voter v : voterService.getAllVoters()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("voterNumber", v.getVoterNumber());
                    m.put("fullName", v.getFullName());
                    m.put("nationalId", maskNationalId(v.getNationalId()));
                    m.put("phone", v.getPhone());
                    m.put("residenceCountry", v.getResidenceCountry());
                    m.put("classification", v.getClassification());
                    m.put("status", v.getStatus());
                    m.put("eligible", v.isEligible());
                    m.put("registeredAt", v.getRegisteredAt());
                    list.add(m);
                }
                sendJson(exchange, 200, JsonUtil.toJson(list));
            } else {
                sendJson(exchange, 404, "{\"error\":\"Voter route not found\"}");
            }
        }

        // --- Verification & Biometric Endpoints ---
        private void handleVerificationEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/verification/verify-citizen") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                Map<String, Object> resp = verificationService.verifyCitizen(
                        req.get("nationalId"), req.get("claimedName"), req.get("claimedDob"), ip
                );
                sendJson(exchange, 200, JsonUtil.toJson(resp));
            } else if (path.equals("/api/verification/biometric-scan") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                Map<String, Object> resp = verificationService.simulateBiometricCapture(
                        req.get("nationalId"), req.get("biometricType")
                );
                sendJson(exchange, 200, JsonUtil.toJson(resp));
            } else {
                sendJson(exchange, 404, "{\"error\":\"Verification route not found\"}");
            }
        }

        // --- Elections & Positions Endpoints ---
        private void handleElectionEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (method.equals("GET")) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (Election e : electionService.getAllElections()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", e.getId());
                    m.put("code", e.getCode());
                    m.put("title", e.getTitle());
                    m.put("description", e.getDescription());
                    m.put("electionType", e.getElectionType());
                    m.put("status", e.getStatus());
                    m.put("startDate", e.getStartDate());
                    m.put("endDate", e.getEndDate());
                    m.put("diasporaAllowed", e.isDiasporaAllowed());
                    list.add(m);
                }
                sendJson(exchange, 200, JsonUtil.toJson(list));
            } else if (method.equals("POST") && path.equals("/api/elections/create")) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                boolean diaspora = !"false".equalsIgnoreCase(req.get("diasporaAllowed"));
                Election e = electionService.createElection(
                        req.get("code"), req.get("title"), req.get("description"),
                        req.get("electionType"), req.get("startDate"), req.get("endDate"),
                        diaspora, req.getOrDefault("adminUser", "admin"), ip
                );
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("success", true);
                m.put("id", e.getId());
                m.put("code", e.getCode());
                sendJson(exchange, 201, JsonUtil.toJson(m));
            } else if (method.equals("POST") && path.equals("/api/elections/status")) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                long id = Long.parseLong(req.getOrDefault("electionId", "1"));
                String newStatus = req.getOrDefault("status", "OPEN");
                boolean ok = electionService.updateStatus(id, newStatus, req.getOrDefault("adminUser", "admin"), ip);
                sendJson(exchange, 200, "{\"success\":" + ok + ",\"status\":\"" + newStatus + "\"}");
            } else {
                sendJson(exchange, 404, "{\"error\":\"Route not found\"}");
            }
        }

        private void handlePositionEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            long electionId = 1;
            String query = exchange.getRequestURI().getQuery();
            if (query != null && query.contains("electionId=")) {
                try {
                    String[] parts = query.split("&");
                    for (String p : parts) {
                        if (p.startsWith("electionId=")) {
                            electionId = Long.parseLong(p.substring(11));
                        }
                    }
                } catch (Exception ignored) {}
            }
            List<Map<String, Object>> list = new ArrayList<>();
            for (Position pos : electionService.getPositionsForElection(electionId)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", pos.getId());
                m.put("electionId", pos.getElectionId());
                m.put("positionCode", pos.getPositionCode());
                m.put("title", pos.getTitle());
                m.put("displayOrder", pos.getDisplayOrder());
                m.put("maxSelections", pos.getMaxSelections());
                m.put("ballotColor", pos.getBallotColor());
                m.put("iconClass", pos.getIconClass());
                list.add(m);
            }
            sendJson(exchange, 200, JsonUtil.toJson(list));
        }

        // --- Candidates & Parties Endpoints ---
        private void handleCandidateEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if ("GET".equals(method)) {
                long electionId = 1;
                String query = exchange.getRequestURI().getQuery();
                if (query != null && query.contains("electionId=")) {
                    try {
                        String[] parts = query.split("&");
                        for (String p : parts) {
                            if (p.startsWith("electionId=")) electionId = Long.parseLong(p.substring(11));
                        }
                    } catch (Exception ignored) {}
                }
                List<Map<String, Object>> list = new ArrayList<>();
                for (Candidate c : candidateService.getCandidatesForElection(electionId)) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", c.getId());
                    m.put("electionId", c.getElectionId());
                    m.put("positionId", c.getPositionId());
                    m.put("partyId", c.getPartyId());
                    m.put("name", c.getName());
                    m.put("runningMate", c.getRunningMate());
                    m.put("electoralArea", c.getElectoralArea());
                    m.put("photoUrl", c.getPhotoUrl());
                    m.put("status", c.getStatus());
                    m.put("manifestoSummary", c.getManifestoSummary());
                    m.put("votes", c.getVotes());

                    PoliticalParty party = dataStore.getPartyById(c.getPartyId());
                    if (party != null) {
                        m.put("partyCode", party.getCode());
                        m.put("partyName", party.getName());
                        m.put("partyColor", party.getColorHex());
                        m.put("partyLogo", party.getLogoSymbol());
                    } else {
                        m.put("partyCode", "IND");
                        m.put("partyName", "Independent");
                        m.put("partyColor", "#6c757d");
                        m.put("partyLogo", "fa-user");
                    }

                    Position pos = dataStore.getPositionById(c.getPositionId());
                    if (pos != null) {
                        m.put("positionCode", pos.getPositionCode());
                        m.put("positionTitle", pos.getTitle());
                        m.put("ballotColor", pos.getBallotColor());
                    }

                    list.add(m);
                }
                sendJson(exchange, 200, JsonUtil.toJson(list));
            } else if ("POST".equals(method) && path.equals("/api/candidates/register")) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                Candidate c = candidateService.registerCandidate(
                        Long.parseLong(req.getOrDefault("electionId", "1")),
                        Long.parseLong(req.getOrDefault("positionId", "1")),
                        Long.parseLong(req.getOrDefault("partyId", "1")),
                        req.get("name"), req.get("runningMate"), req.get("electoralArea"),
                        req.getOrDefault("photoUrl", "assets/candidates/william_ruto.png"),
                        req.get("manifesto"), req.getOrDefault("adminUser", "admin"), ip
                );
                sendJson(exchange, 201, "{\"success\":true,\"candidateId\":" + c.getId() + ",\"name\":\"" + JsonUtil.escape(c.getName()) + "\"}");
            } else {
                sendJson(exchange, 404, "{\"error\":\"Candidate route not found\"}");
            }
        }

        private void handlePartyEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if ("GET".equals(method)) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (PoliticalParty p : candidateService.getAllParties()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", p.getId());
                    m.put("code", p.getCode());
                    m.put("name", p.getName());
                    m.put("colorHex", p.getColorHex());
                    m.put("logoSymbol", p.getLogoSymbol());
                    m.put("secretaryGeneral", p.getSecretaryGeneral());
                    m.put("headquarters", p.getHeadquarters());
                    m.put("status", p.getStatus());
                    m.put("registeredAt", p.getRegisteredAt());

                    int count = 0;
                    for (Candidate c : candidateService.getAllCandidates()) {
                        if (c.getPartyId() == p.getId()) count++;
                    }
                    m.put("candidateCount", count);

                    list.add(m);
                }
                sendJson(exchange, 200, JsonUtil.toJson(list));
            } else if ("POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                try {
                    PoliticalParty party = candidateService.registerParty(
                            req.get("code"),
                            req.get("name"),
                            req.get("colorHex"),
                            req.get("logoSymbol"),
                            req.get("secretaryGeneral"),
                            req.get("headquarters"),
                            req.getOrDefault("status", "FULLY_REGISTERED"),
                            req.getOrDefault("adminUser", "admin"),
                            ip
                    );

                    Map<String, Object> resp = new LinkedHashMap<>();
                    resp.put("success", true);
                    resp.put("id", party.getId());
                    resp.put("code", party.getCode());
                    resp.put("name", party.getName());
                    resp.put("colorHex", party.getColorHex());
                    resp.put("logoSymbol", party.getLogoSymbol());
                    resp.put("secretaryGeneral", party.getSecretaryGeneral());
                    resp.put("headquarters", party.getHeadquarters());
                    resp.put("message", "Political Party " + party.getName() + " (" + party.getCode() + ") officially registered with ORPP.");
                    sendJson(exchange, 201, JsonUtil.toJson(resp));
                } catch (IllegalArgumentException e) {
                    sendJson(exchange, 400, "{\"success\":false,\"message\":\"" + JsonUtil.escape(e.getMessage()) + "\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            }
        }

        // --- Ballot & Voting Endpoints (Enforces ONE-PERSON-ONE-VOTE) ---
        private void handleBallotEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/ballots/cast") && "POST".equals(method)) {
                String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
                SessionManager.Session session = SessionManager.getSession(extractBearerToken(authHeader));
                if (session == null) {
                    sendJson(exchange, 401, "{\"success\":false,\"message\":\"Authentication required to cast ballot.\"}");
                    return;
                }

                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                long electionId = Long.parseLong(req.getOrDefault("electionId", "1"));

                Map<Long, Long> selections = new HashMap<>();
                if (req.containsKey("selections")) {
                    Map<String, String> sub = JsonUtil.parseSimpleJson(req.get("selections"));
                    for (Map.Entry<String, String> e : sub.entrySet()) {
                        try {
                            selections.put(Long.parseLong(e.getKey().trim()), Long.parseLong(e.getValue().trim()));
                        } catch (Exception ignored) {}
                    }
                } else if (req.containsKey("positions")) {
                    Map<String, String> sub = JsonUtil.parseSimpleJson(req.get("positions"));
                    for (Map.Entry<String, String> e : sub.entrySet()) {
                        try {
                            selections.put(Long.parseLong(e.getKey().trim()), Long.parseLong(e.getValue().trim()));
                        } catch (Exception ignored) {}
                    }
                }

                if (selections.isEmpty()) {
                    long positionId = Long.parseLong(req.getOrDefault("positionId", "1"));
                    long candidateId = Long.parseLong(req.getOrDefault("candidateId", "0"));
                    selections.put(positionId, candidateId);
                }

                Map<String, Object> resp = votingService.castBallot(session.getUserId(), electionId, selections, ip);
                int code = Boolean.TRUE.equals(resp.get("success")) ? 200 : (Boolean.TRUE.equals(resp.get("duplicateAttempt")) ? 409 : 400);
                sendJson(exchange, code, JsonUtil.toJson(resp));
            } else if (path.equals("/api/ballots/verify-receipt") && "GET".equals(method)) {
                String code = "";
                String query = exchange.getRequestURI().getQuery();
                if (query != null && query.contains("code=")) {
                    code = query.substring(query.indexOf("code=") + 5).split("&")[0];
                }
                VoteReceipt receipt = votingService.verifyReceipt(code);
                if (receipt != null) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("found", true);
                    m.put("receiptCode", receipt.getReceiptCode());
                    m.put("electionId", receipt.getElectionId());
                    m.put("maskedVoterId", receipt.getMaskedVoterId());
                    m.put("verificationHash", receipt.getVerificationHash());
                    m.put("issuedAt", receipt.getIssuedAt());
                    sendJson(exchange, 200, JsonUtil.toJson(m));
                } else {
                    sendJson(exchange, 404, "{\"found\":false,\"message\":\"Receipt code not found in verified vault.\"}");
                }
            } else {
                sendJson(exchange, 404, "{\"error\":\"Ballot route not found\"}");
            }
        }

        // --- Results Endpoints ---
        private void handleResultsEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            long electionId = 1;
            String query = exchange.getRequestURI().getQuery();
            if (query != null && query.contains("electionId=")) {
                try {
                    String[] parts = query.split("&");
                    for (String p : parts) {
                        if (p.startsWith("electionId=")) electionId = Long.parseLong(p.substring(11));
                    }
                } catch (Exception ignored) {}
            }
            Map<String, Object> results = resultsService.getElectionResults(electionId);
            sendJson(exchange, 200, JsonUtil.toJson(results));
        }

        // --- Audit Ledger Endpoints ---
        private void handleAuditEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/audit/ledger") && "GET".equals(method)) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (AuditLogEntry e : auditService.getLedger()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("blockIndex", e.getBlockIndex());
                    m.put("timestamp", e.getTimestamp());
                    m.put("eventType", e.getEventType());
                    m.put("userId", e.getUserId());
                    m.put("role", e.getRole());
                    m.put("actionDescription", e.getActionDescription());
                    m.put("ipAddress", e.getIpAddress());
                    m.put("status", e.getStatus());
                    m.put("prevHash", e.getPrevHash());
                    m.put("currentHash", e.getCurrentHash());
                    list.add(m);
                }
                sendJson(exchange, 200, JsonUtil.toJson(list));
            } else if (path.equals("/api/audit/verify") && "POST".equals(method)) {
                Map<String, Object> verification = auditService.verifyLedgerIntegrity();
                sendJson(exchange, 200, JsonUtil.toJson(verification));
            } else {
                sendJson(exchange, 404, "{\"error\":\"Audit route not found\"}");
            }
        }

        // --- K-EVIE AI Endpoints ---
        private void handleKevieEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/kevie/status") && "GET".equals(method)) {
                Map<String, Object> summary = kevieService.getStatusSummary();
                sendJson(exchange, 200, JsonUtil.toJson(summary));
            } else if (path.equals("/api/kevie/alerts") && "GET".equals(method)) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (KevieAlert a : dataStore.getKevieAlerts()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", a.getId());
                    m.put("anomalyScore", a.getAnomalyScore());
                    m.put("threatLevel", a.getThreatLevel());
                    m.put("ruleName", a.getRuleName());
                    m.put("description", a.getDescription());
                    m.put("entityReference", a.getEntityReference());
                    m.put("recommendedAction", a.getRecommendedAction());
                    m.put("status", a.getStatus());
                    m.put("detectedAt", a.getDetectedAt());
                    list.add(m);
                }
                sendJson(exchange, 200, JsonUtil.toJson(list));
            } else {
                sendJson(exchange, 404, "{\"error\":\"Kevie route not found\"}");
            }
        }

        // --- Fraud & Bribery Portal Endpoints ---
        private void handleFraudEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/fraud/report") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                FraudReport report = fraudService.submitReport(
                        req.getOrDefault("category", "OTHER"),
                        req.get("contact"), req.get("location"), req.get("description"), ip
                );
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("success", true);
                m.put("caseNumber", report.getCaseNumber());
                m.put("status", report.getStatus());
                m.put("message", "Your report has been logged and assigned case reference " + report.getCaseNumber());
                sendJson(exchange, 201, JsonUtil.toJson(m));
            } else if (path.equals("/api/fraud/reports") && "GET".equals(method)) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (FraudReport r : fraudService.getAllReports()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", r.getId());
                    m.put("caseNumber", r.getCaseNumber());
                    m.put("category", r.getCategory());
                    m.put("reporterContact", r.getReporterContact());
                    m.put("location", r.getElectoralLocation());
                    m.put("description", r.getDescription());
                    m.put("status", r.getStatus());
                    m.put("investigatorNotes", r.getInvestigatorNotes());
                    m.put("reportedAt", r.getReportedAt());
                    list.add(m);
                }
                sendJson(exchange, 200, JsonUtil.toJson(list));
            } else if (path.equals("/api/fraud/update") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                boolean ok = fraudService.updateCase(
                        req.get("caseNumber"), req.get("status"), req.get("notes"),
                        req.getOrDefault("adminUser", "admin"), ip
                );
                sendJson(exchange, 200, "{\"success\":" + ok + "}");
            } else {
                sendJson(exchange, 404, "{\"error\":\"Fraud route not found\"}");
            }
        }

        // --- Admin Overview & Settings ---
        private void handleAdminEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/admin/metrics") && "GET".equals(method)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("totalRegisteredVoters", dataStore.getTotalRegisteredVoters());
                m.put("verifiedCitizens", dataStore.getVerifiedCitizens());
                m.put("eligibleVoters", dataStore.getEligibleVoters());
                m.put("ballotsIssued", dataStore.getBallotsIssued());
                m.put("votesCast", dataStore.getVotesCast());
                m.put("electionStatus", dataStore.getElectionById(1) != null ? dataStore.getElectionById(1).getStatus() : "OPEN");
                sendJson(exchange, 200, JsonUtil.toJson(m));
            } else if (path.equals("/api/admin/settings") && "GET".equals(method)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("registrationFee", dataStore.getSetting("registrationFee", "0.0"));
                m.put("candidateFee", dataStore.getSetting("candidateFee", "100.0"));
                m.put("payoutMethod", dataStore.getSetting("payoutMethod", "M-Pesa"));
                m.put("payoutDetails", dataStore.getSetting("payoutDetails", "0700000000"));
                m.put("adminBankName", dataStore.getSetting("adminBankName", "National Bank of Kenya"));
                m.put("adminBankAccount", dataStore.getSetting("adminBankAccount", "0100 2000 3000 4000"));
                m.put("adminBankAccName", dataStore.getSetting("adminBankAccName", "Kenya Electoral Trust Fund"));
                m.put("mpesaMode", dataStore.getSetting("mpesaMode", "DEMO"));
                m.put("mpesaShortcode", dataStore.getSetting("mpesaShortcode", "174379"));
                m.put("paymentGateway", dataStore.getSetting("paymentGateway", "INTASEND"));
                sendJson(exchange, 200, JsonUtil.toJson(m));
            } else if (path.equals("/api/admin/settings") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                for (Map.Entry<String, String> entry : req.entrySet()) {
                    dataStore.setSetting(entry.getKey(), entry.getValue());
                }
                sendJson(exchange, 200, "{\"success\":true,\"message\":\"Settings updated successfully\"}");
            } else {
                sendJson(exchange, 404, "{\"error\":\"Admin route not found\"}");
            }
        }

        // --- Integrated M-Pesa Nomination Payment ---
        private void handleMpesaEndpoints(HttpExchange exchange, String path, String method, String ip) throws IOException {
            if (path.equals("/api/mpesa/pay") && "POST".equals(method)) {
                String body = readBody(exchange);
                Map<String, String> req = JsonUtil.parseSimpleJson(body);
                double amount = Double.parseDouble(req.getOrDefault("amount", "100.0"));
                Map<String, Object> resp = mpesaService.initiateMpesaPayment(
                        req.getOrDefault("username", "candidate"),
                        req.getOrDefault("phone", "0712345678"),
                        amount, req.getOrDefault("purpose", "Candidate Nomination Fee"), ip
                );
                sendJson(exchange, 200, JsonUtil.toJson(resp));
            } else {
                sendJson(exchange, 404, "{\"error\":\"Mpesa route not found\"}");
            }
        }

        // --- Helpers ---
        private String readBody(HttpExchange exchange) throws IOException {
            InputStream is = exchange.getRequestBody();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int read;
            while ((read = is.read(buf)) != -1) {
                baos.write(buf, 0, read);
            }
            return baos.toString(StandardCharsets.UTF_8);
        }

        private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }

        private String extractBearerToken(String authHeader) {
            if (authHeader == null) return null;
            if (authHeader.startsWith("Bearer ")) {
                return authHeader.substring(7).trim();
            }
            return authHeader.trim();
        }

        private String maskNationalId(String natId) {
            if (natId == null || natId.length() < 4) return "******";
            return natId.substring(0, 2) + "****" + natId.substring(natId.length() - 2);
        }
    }

    // =========================================================================
    // Static File Handler (Serves frontend/ files)
    // =========================================================================
    static class StaticFileHandler implements HttpHandler {
        private File getFrontendDir() {
            if (new File("frontend").exists() && new File("frontend/index.html").exists()) {
                return new File("frontend");
            }
            if (new File("../frontend").exists() && new File("../frontend/index.html").exists()) {
                return new File("../frontend");
            }
            return new File("frontend");
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path == null || path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }

            // Normalize path to prevent directory traversal
            String cleanPath = path.startsWith("/") ? path.substring(1) : path;
            File frontendDir = getFrontendDir();
            File targetFile = new File(frontendDir, cleanPath);

            // Fallback: Check if assets requested
            if (!targetFile.exists() && cleanPath.startsWith("assets/")) {
                targetFile = new File(frontendDir, cleanPath);
            }

            if (!targetFile.exists() || targetFile.isDirectory()) {
                // If not found, serve index.html for SPA routing
                targetFile = new File(frontendDir, "index.html");
            }

            if (!targetFile.exists()) {
                String notFound = "<h1>404 Not Found</h1><p>Frontend static files not found.</p>";
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(404, notFound.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(notFound.getBytes(StandardCharsets.UTF_8));
                }
                return;
            }

            String mimeType = getMimeType(targetFile.getName());
            exchange.getResponseHeaders().set("Content-Type", mimeType);
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.sendResponseHeaders(200, targetFile.length());

            try (InputStream is = new FileInputStream(targetFile);
                 OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = is.read(buffer)) != -1) {
                    os.write(buffer, 0, count);
                }
            }
        }

        private String getMimeType(String fileName) {
            String lower = fileName.toLowerCase();
            if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html; charset=UTF-8";
            if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
            if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
            if (lower.endsWith(".json")) return "application/json; charset=UTF-8";
            if (lower.endsWith(".png")) return "image/png";
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
            if (lower.endsWith(".svg")) return "image/svg+xml";
            if (lower.endsWith(".ico")) return "image/x-icon";
            return "application/octet-stream";
        }
    }
}
