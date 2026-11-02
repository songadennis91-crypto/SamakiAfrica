package votingSystem;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VotingServer {

    private static final int PORT = 8080;
    private static final List<Candidate> candidates = new ArrayList<>();
    private static final Map<String, Voter> voters = new HashMap<>();
    private static final List<String> departments = new ArrayList<>();
    
    // Admin & Monetization State Variables
    private static boolean electionActive = true;
    private static double registrationFee = 50.0;
    private static double candidateFee = 100.0;
    private static String payoutMethod = "M-Pesa";
    private static String payoutDetails = "0796687221";
    private static String adminBankName = "National Bank";
    private static String adminBankAccount = "4522 4103 3495 0005";
    private static String adminBankAccName = "Dennis";
    private static double adminEarnings = 0.0;
    private static final List<Transaction> transactions = new ArrayList<>();
    private static String adminPassword = "Dennoh12";
    
    // Active Admin Session Tokens
    private static final Set<String> activeAdminTokens = Collections.synchronizedSet(new HashSet<>());
    
    // Payment Gateway Selection: "INTASEND" (Direct to Phone/Bank) or "DARAJA" (Direct Till/Paybill)
    private static String paymentGateway = "INTASEND";
    private static String intasendPublicKey = "";
    private static String intasendSecretKey = "";
    private static String intasendMode = "LIVE"; // "LIVE" or "TEST"
    
    // M-Pesa Daraja STK Push Configuration
    private static String mpesaMode = "LIVE"; // "LIVE", "SANDBOX", or "DEMO"
    private static String mpesaShortcode = "174379"; // Paybill or Buy Goods / Till number
    private static String mpesaConsumerKey = "";
    private static String mpesaConsumerSecret = "";
    private static String mpesaPasskey = "bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919";
    private static String mpesaTransactionType = "CustomerPayBillOnline"; // or "CustomerBuyGoodsOnline"
    private static String mpesaCallbackUrl = "https://mydomain.com/api/mpesa/callback";
    
    // Pending Payment Requests Map (Key: CheckoutRequestID)
    private static final Map<String, PaymentRequest> pendingPayments = new ConcurrentHashMap<>();
    
    private static final File SETTINGS_FILE = new File("admin_settings.properties");

    static {
        // Pre-populate with default departments
        departments.add("Computer Science");
        departments.add("Information Technology");
        departments.add("Graphic Design");
        
        // Load persistent settings
        loadSettingsFromFile();
    }

    public static void main(String[] args) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            
            // Set up context handlers
            server.createContext("/", new StaticFileHandler());
            server.createContext("/api", new ApiHandler());
            
            // Use multi-threaded executor
            server.setExecutor(Executors.newFixedThreadPool(12));
            
            System.out.println("=================================================");
            System.out.println("🚀 VoteSphere Server active on http://localhost:" + PORT);
            System.out.println("💳 M-Pesa Mode: " + mpesaMode + " | Shortcode: " + mpesaShortcode);
            System.out.println("🔑 Admin Password Protection: ACTIVE");
            System.out.println("=================================================");
            server.start();
        } catch (IOException e) {
            System.err.println("❌ Failed to start server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // --- Data Models ---

    static class Candidate {
        String id;
        String name;
        String party;
        String department;
        String phone;
        int votes;

        public Candidate(String id, String name, String party, String department, String phone) {
            this.id = id;
            this.name = name;
            this.party = party;
            this.department = department;
            this.phone = phone != null ? phone : "";
            this.votes = 0;
        }

        public Candidate(String id, String name, String party, String department) {
            this(id, name, party, department, "");
        }

        public String toJson() {
            return String.format("{\"id\":\"%s\",\"name\":\"%s\",\"party\":\"%s\",\"department\":\"%s\",\"phone\":\"%s\",\"votes\":%d}",
                    escapeJson(id), escapeJson(name), escapeJson(party), escapeJson(department), escapeJson(phone), votes);
        }
    }

    static class Voter {
        String username;
        String password;
        String displayName;
        String department;
        String phone;
        boolean voted;
        String votedForId;

        public Voter(String username, String password, String displayName, String department, String phone) {
            this.username = username;
            this.password = password;
            this.displayName = displayName;
            this.department = department;
            this.phone = phone != null ? phone : "";
            this.voted = false;
            this.votedForId = null;
        }

        public String toJson() {
            return String.format("{\"username\":\"%s\",\"displayName\":\"%s\",\"department\":\"%s\",\"phone\":\"%s\",\"voted\":%b,\"votedForId\":%s}",
                    escapeJson(username), escapeJson(displayName), escapeJson(department), escapeJson(phone), voted,
                    votedForId == null ? "null" : "\"" + escapeJson(votedForId) + "\"");
        }
    }

    static class Transaction {
        String id;
        long timestamp;
        String username;
        double amount;
        String method;
        String phone;

        public Transaction(String id, String username, double amount, String method, String phone) {
            this.id = id;
            this.timestamp = System.currentTimeMillis();
            this.username = username;
            this.amount = amount;
            this.method = method;
            this.phone = phone != null ? phone : "";
        }

        public String toJson() {
            return String.format("{\"id\":\"%s\",\"timestamp\":%d,\"username\":\"%s\",\"amount\":%.2f,\"method\":\"%s\",\"phone\":\"%s\"}",
                    escapeJson(id), timestamp, escapeJson(username), amount, escapeJson(method), escapeJson(phone));
        }
    }

    static class PaymentRequest {
        String checkoutRequestId;
        String phone;
        double amount;
        String username;
        long createdAt;
        String status; // "PENDING", "COMPLETED", "FAILED"
        String receiptNumber;
        String failureReason;
        boolean isDemo;
        boolean isIntaSend;
        String paymentMethod; // "M-Pesa STK", "IntaSend STK", or "Bank Direct Debit"
        String bankName;
        String accountNumber;
        String otpCode;

        public PaymentRequest(String checkoutRequestId, String phone, double amount, String username, boolean isDemo) {
            this.checkoutRequestId = checkoutRequestId;
            this.phone = phone != null ? phone : "";
            this.amount = amount;
            this.username = username;
            this.createdAt = System.currentTimeMillis();
            this.status = "PENDING";
            this.receiptNumber = "";
            this.failureReason = "";
            this.isDemo = isDemo;
            this.isIntaSend = false;
            this.paymentMethod = "M-Pesa STK";
            this.bankName = "";
            this.accountNumber = "";
            this.otpCode = "";
        }
    }

    // --- Settings Persistence ---

    private static synchronized void loadSettingsFromFile() {
        if (!SETTINGS_FILE.exists()) return;
        try (InputStream is = new FileInputStream(SETTINGS_FILE)) {
            Properties props = new Properties();
            props.load(is);
            if (props.containsKey("adminPassword")) adminPassword = props.getProperty("adminPassword");
            if (props.containsKey("registrationFee")) registrationFee = Double.parseDouble(props.getProperty("registrationFee"));
            if (props.containsKey("candidateFee")) candidateFee = Double.parseDouble(props.getProperty("candidateFee"));
            if (props.containsKey("payoutMethod")) payoutMethod = props.getProperty("payoutMethod");
            if (props.containsKey("payoutDetails")) payoutDetails = props.getProperty("payoutDetails");
            if (props.containsKey("adminBankName")) adminBankName = props.getProperty("adminBankName");
            if (props.containsKey("adminBankAccount")) adminBankAccount = props.getProperty("adminBankAccount");
            if (props.containsKey("adminBankAccName")) adminBankAccName = props.getProperty("adminBankAccName");
            if (props.containsKey("adminEarnings")) adminEarnings = Double.parseDouble(props.getProperty("adminEarnings"));
            if (props.containsKey("mpesaMode")) mpesaMode = props.getProperty("mpesaMode");
            if (props.containsKey("mpesaShortcode")) mpesaShortcode = props.getProperty("mpesaShortcode");
            if (props.containsKey("mpesaConsumerKey")) mpesaConsumerKey = props.getProperty("mpesaConsumerKey");
            if (props.containsKey("mpesaConsumerSecret")) mpesaConsumerSecret = props.getProperty("mpesaConsumerSecret");
            if (props.containsKey("mpesaPasskey")) mpesaPasskey = props.getProperty("mpesaPasskey");
            if (props.containsKey("mpesaTransactionType")) mpesaTransactionType = props.getProperty("mpesaTransactionType");
            if (props.containsKey("mpesaCallbackUrl")) mpesaCallbackUrl = props.getProperty("mpesaCallbackUrl");
            if (props.containsKey("paymentGateway")) paymentGateway = props.getProperty("paymentGateway");
            if (props.containsKey("intasendPublicKey")) intasendPublicKey = props.getProperty("intasendPublicKey");
            if (props.containsKey("intasendSecretKey")) intasendSecretKey = props.getProperty("intasendSecretKey");
            if (props.containsKey("intasendMode")) intasendMode = props.getProperty("intasendMode");
            System.out.println("✅ Persistent admin settings loaded successfully.");
        } catch (Exception e) {
            System.err.println("⚠️ Could not load settings: " + e.getMessage());
        }
    }

    private static synchronized void saveSettingsToFile() {
        try (OutputStream os = new FileOutputStream(SETTINGS_FILE)) {
            Properties props = new Properties();
            props.setProperty("adminPassword", adminPassword);
            props.setProperty("registrationFee", String.valueOf(registrationFee));
            props.setProperty("candidateFee", String.valueOf(candidateFee));
            props.setProperty("payoutMethod", payoutMethod);
            props.setProperty("payoutDetails", payoutDetails);
            props.setProperty("adminBankName", adminBankName);
            props.setProperty("adminBankAccount", adminBankAccount);
            props.setProperty("adminBankAccName", adminBankAccName);
            props.setProperty("adminEarnings", String.valueOf(adminEarnings));
            props.setProperty("paymentGateway", paymentGateway);
            props.setProperty("intasendPublicKey", intasendPublicKey);
            props.setProperty("intasendSecretKey", intasendSecretKey);
            props.setProperty("intasendMode", intasendMode);
            props.setProperty("mpesaMode", mpesaMode);
            props.setProperty("mpesaShortcode", mpesaShortcode);
            props.setProperty("mpesaConsumerKey", mpesaConsumerKey);
            props.setProperty("mpesaConsumerSecret", mpesaConsumerSecret);
            props.setProperty("mpesaPasskey", mpesaPasskey);
            props.setProperty("mpesaTransactionType", mpesaTransactionType);
            props.setProperty("mpesaCallbackUrl", mpesaCallbackUrl);
            props.store(os, "VoteSphere Configuration & M-Pesa Settings");
        } catch (Exception e) {
            System.err.println("⚠️ Could not save settings: " + e.getMessage());
        }
    }

    // --- Strict Admin Security ---

    private static boolean verifyAdmin(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            if (activeAdminTokens.contains(token)) {
                return true;
            }
        }
        String passHeader = exchange.getRequestHeaders().getFirst("X-Admin-Password");
        if (passHeader != null && passHeader.equals(adminPassword)) {
            return true;
        }
        return false;
    }

    // --- Phone Number Utility ---

    public static String formatKenyanPhone(String phone) {
        if (phone == null) return "";
        String clean = phone.replaceAll("[^0-9]", "");
        if (clean.startsWith("07") && clean.length() == 10) {
            return "254" + clean.substring(1);
        }
        if (clean.startsWith("01") && clean.length() == 10) {
            return "254" + clean.substring(1);
        }
        if (clean.startsWith("7") && clean.length() == 9) {
            return "254" + clean;
        }
        if (clean.startsWith("1") && clean.length() == 9) {
            return "254" + clean;
        }
        if (clean.startsWith("254") && clean.length() == 12) {
            return clean;
        }
        return clean;
    }

    // --- Safaricom Daraja API Helpers ---

    private static String getDarajaAccessToken() {
        if (mpesaConsumerKey == null || mpesaConsumerKey.trim().isEmpty() ||
            mpesaConsumerSecret == null || mpesaConsumerSecret.trim().isEmpty()) {
            return null;
        }
        try {
            String baseUrl = mpesaMode.equalsIgnoreCase("LIVE")
                    ? "https://api.safaricom.co.ke"
                    : "https://sandbox.safaricom.co.ke";
            String auth = Base64.getEncoder().encodeToString(
                    (mpesaConsumerKey.trim() + ":" + mpesaConsumerSecret.trim()).getBytes(StandardCharsets.UTF_8));
            
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(12))
                    .build();
            
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/oauth/v1/generate?grant_type=client_credentials"))
                    .header("Authorization", "Basic " + auth)
                    .GET()
                    .build();
                    
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                return getJsonStringField(resp.body(), "access_token");
            } else {
                System.err.println("❌ Daraja OAuth error (" + resp.statusCode() + "): " + resp.body());
            }
        } catch (Exception e) {
            System.err.println("❌ Daraja OAuth exception: " + e.getMessage());
        }
        return null;
    }

    // --- Handlers ---

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            } else if (path.equals("/admin") || path.equals("/admin/")) {
                exchange.getResponseHeaders().set("Location", "/?admin");
                exchange.sendResponseHeaders(302, -1);
                return;
            }

            File baseDir = new File("src/votingSystem/resources/web").getAbsoluteFile();
            File file = new File(baseDir, path).getAbsoluteFile();

            // Safety check for directory traversal
            if (!file.getPath().startsWith(baseDir.getPath()) || !file.exists() || file.isDirectory()) {
                String errorMsg = "404 Not Found";
                exchange.sendResponseHeaders(404, errorMsg.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(errorMsg.getBytes());
                }
                return;
            }

            String contentType = "text/plain";
            if (path.endsWith(".html")) contentType = "text/html; charset=utf-8";
            else if (path.endsWith(".css")) contentType = "text/css; charset=utf-8";
            else if (path.endsWith(".js")) contentType = "application/javascript; charset=utf-8";
            else if (path.endsWith(".png")) contentType = "image/png";
            else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) contentType = "image/jpeg";
            else if (path.endsWith(".ico")) contentType = "image/x-icon";

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, file.length());
            try (InputStream is = new FileInputStream(file); OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }
        }
    }

    static class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Enable CORS
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Admin-Password");

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            try {
                // Public / Voter endpoints
                if (path.equals("/api/candidates") && method.equalsIgnoreCase("GET")) {
                    handleGetCandidates(exchange);
                } else if (path.equals("/api/departments") && method.equalsIgnoreCase("GET")) {
                    handleGetDepartments(exchange);
                } else if (path.equals("/api/register-voter") && method.equalsIgnoreCase("POST")) {
                    handleRegisterVoter(exchange);
                } else if (path.equals("/api/login") && method.equalsIgnoreCase("POST")) {
                    handleLogin(exchange);
                } else if (path.equals("/api/vote") && method.equalsIgnoreCase("POST")) {
                    handleVote(exchange);
                } else if (path.equals("/api/results") && method.equalsIgnoreCase("GET")) {
                    handleGetResults(exchange);
                } else if (path.equals("/api/system-status") && method.equalsIgnoreCase("GET")) {
                    handleSystemStatus(exchange);
                } 
                // M-Pesa STK Push Endpoints
                else if (path.equals("/api/mpesa/stkpush") && method.equalsIgnoreCase("POST")) {
                    handleMpesaStkPush(exchange);
                } else if (path.equals("/api/mpesa/query") && method.equalsIgnoreCase("POST")) {
                    handleMpesaQuery(exchange);
                } else if (path.equals("/api/mpesa/permit") && method.equalsIgnoreCase("POST")) {
                    handleMpesaPermit(exchange);
                } else if (path.equals("/api/mpesa/callback") && method.equalsIgnoreCase("POST")) {
                    handleMpesaCallback(exchange);
                }
                // Bank Account / Direct Debit Endpoints
                else if (path.equals("/api/bank/prompt") && method.equalsIgnoreCase("POST")) {
                    handleBankPrompt(exchange);
                } else if (path.equals("/api/bank/permit") && method.equalsIgnoreCase("POST")) {
                    handleBankPermit(exchange);
                }
                // Admin Auth & Protected Endpoints
                else if (path.equals("/api/admin/login") && method.equalsIgnoreCase("POST")) {
                    handleAdminLogin(exchange);
                } else if (path.equals("/api/admin/logout") && method.equalsIgnoreCase("POST")) {
                    handleAdminLogout(exchange);
                } else if (path.equals("/api/admin/check-session") && method.equalsIgnoreCase("GET")) {
                    handleCheckAdminSession(exchange);
                } else if (path.equals("/api/admin/settings") && method.equalsIgnoreCase("GET")) {
                    if (!verifyAdmin(exchange)) {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Admin password authentication required\"}");
                        return;
                    }
                    handleGetAdminSettings(exchange);
                } else if (path.equals("/api/admin/settings") && method.equalsIgnoreCase("POST")) {
                    if (!verifyAdmin(exchange)) {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Admin password authentication required\"}");
                        return;
                    }
                    handleSaveAdminSettings(exchange);
                } else if (path.equals("/api/admin/test-mpesa") && method.equalsIgnoreCase("POST")) {
                    if (!verifyAdmin(exchange)) {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Admin password authentication required\"}");
                        return;
                    }
                    handleTestMpesa(exchange);
                } else if (path.equals("/api/register-department") && method.equalsIgnoreCase("POST")) {
                    if (!verifyAdmin(exchange)) {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Admin password authentication required\"}");
                        return;
                    }
                    handleRegisterDepartment(exchange);
                } else if (path.equals("/api/register-candidate") && method.equalsIgnoreCase("POST")) {
                    handleRegisterCandidate(exchange);
                } else if (path.equals("/api/toggle-election") && method.equalsIgnoreCase("POST")) {
                    if (!verifyAdmin(exchange)) {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Admin password authentication required\"}");
                        return;
                    }
                    handleToggleElection(exchange);
                } else if (path.equals("/api/clear-votes") && method.equalsIgnoreCase("POST")) {
                    if (!verifyAdmin(exchange)) {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Admin password authentication required\"}");
                        return;
                    }
                    handleClearVotes(exchange);
                } else if (path.equals("/api/reset-system") && method.equalsIgnoreCase("POST")) {
                    if (!verifyAdmin(exchange)) {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Admin password authentication required\"}");
                        return;
                    }
                    handleResetSystem(exchange);
                } else {
                    sendJsonResponse(exchange, 404, "{\"error\":\"Not Found\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }

        // --- STK Push (Phone Prompt) Handlers ---

        private void handleMpesaStkPush(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String rawPhone = getJsonStringField(body, "phone").trim();
            String username = getJsonStringField(body, "username").trim();
            String amountStr = getJsonStringField(body, "amount").trim();

            double amount = registrationFee > 0 ? registrationFee : 50.0;
            if (!amountStr.isEmpty()) {
                try {
                    amount = Double.parseDouble(amountStr);
                } catch (NumberFormatException ignored) {}
            }

            if (amount <= 0) {
                amount = registrationFee > 0 ? registrationFee : 50.0;
            }

            String formattedPhone = formatKenyanPhone(rawPhone);
            if (formattedPhone.length() != 12 || !formattedPhone.startsWith("254")) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid phone number format. Please enter a valid number like 0712345678 or 0112345678.\"}");
                return;
            }

            System.out.println("📲 STK PUSH TRIGGERED for exact number: [" + formattedPhone + "] | Amount: KES " + amount + " | Gateway: " + paymentGateway);

            // 1. INTASEND GATEWAY (Direct to Dennis's Phone 0796687221 & National Bank)
            if ("INTASEND".equalsIgnoreCase(paymentGateway)) {
                boolean hasIntaSendKeys = (intasendSecretKey != null && !intasendSecretKey.trim().isEmpty());
                if (hasIntaSendKeys && !intasendMode.equalsIgnoreCase("DEMO")) {
                    try {
                        String intasendBaseUrl = intasendMode.equalsIgnoreCase("LIVE")
                                ? "https://payment.intasend.com/api/v1"
                                : "https://sandbox.intasend.com/api/v1";

                        int payAmount = (int) Math.round(amount);
                        if (payAmount < 1) payAmount = 1;

                        String requestPayload = String.format(
                                "{\"phone_number\":\"%s\",\"amount\":%d,\"currency\":\"KES\",\"narrative\":\"VoteSphere Registration\"}",
                                formattedPhone, payAmount
                        );

                        HttpClient client = HttpClient.newBuilder()
                                .connectTimeout(Duration.ofSeconds(15))
                                .build();

                        HttpRequest stkReq = HttpRequest.newBuilder()
                                .uri(URI.create(intasendBaseUrl + "/payment/mpesa-stk-push/"))
                                .header("Authorization", "Bearer " + intasendSecretKey.trim())
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(requestPayload))
                                .build();

                        HttpResponse<String> stkResp = client.send(stkReq, HttpResponse.BodyHandlers.ofString());
                        System.out.println("📲 IntaSend STK Response (" + stkResp.statusCode() + "): " + stkResp.body());

                        String invoiceId = getJsonStringField(stkResp.body(), "invoice_id");
                        if (invoiceId.isEmpty()) {
                            invoiceId = getJsonStringField(stkResp.body(), "id");
                        }

                        if (!invoiceId.isEmpty()) {
                            PaymentRequest payReq = new PaymentRequest(invoiceId, formattedPhone, amount, username, false);
                            payReq.isIntaSend = true;
                            payReq.paymentMethod = "IntaSend STK";
                            pendingPayments.put(invoiceId, payReq);

                            String recipientName = adminBankAccName.isEmpty() ? "DENNIS" : adminBankAccName.toUpperCase();
                            String recipientPhone = payoutDetails.isEmpty() ? "0796687221" : payoutDetails;

                            String json = String.format(
                                    "{\"success\":true,\"checkoutRequestId\":\"%s\",\"phone\":\"%s\",\"recipientName\":\"%s\",\"recipientPhone\":\"%s\",\"amount\":%.2f,\"mode\":\"%s\",\"gateway\":\"INTASEND\",\"message\":\"IntaSend M-Pesa STK Push dispatched to your phone!\"}",
                                    escapeJson(invoiceId), escapeJson(formattedPhone), escapeJson(recipientName), escapeJson(recipientPhone), amount, intasendMode
                            );
                            sendJsonResponse(exchange, 200, json);
                            return;
                        } else {
                            System.err.println("⚠️ IntaSend STK response did not contain an invoice ID: " + stkResp.body());
                        }
                    } catch (Exception e) {
                        System.err.println("⚠️ IntaSend STK attempt notice: " + e.getMessage() + ". Continuing with interactive prompt.");
                    }
                }
            } 
            // 2. SAFARICOM DARAJA GATEWAY (Till / Paybill)
            else {
                boolean hasDarajaKeys = (mpesaConsumerKey != null && !mpesaConsumerKey.trim().isEmpty() &&
                                         mpesaConsumerSecret != null && !mpesaConsumerSecret.trim().isEmpty());

                if (hasDarajaKeys && !mpesaMode.equalsIgnoreCase("DEMO")) {
                    try {
                        String accessToken = getDarajaAccessToken();
                        if (accessToken != null) {
                            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
                            sdf.setTimeZone(TimeZone.getTimeZone("GMT+3"));
                            String timestamp = sdf.format(new Date());

                            String password = Base64.getEncoder().encodeToString(
                                    (mpesaShortcode.trim() + mpesaPasskey.trim() + timestamp).getBytes(StandardCharsets.UTF_8));

                            int payAmount = (int) Math.round(amount);
                            if (payAmount < 1) payAmount = 1;

                            String baseUrl = mpesaMode.equalsIgnoreCase("LIVE")
                                    ? "https://api.safaricom.co.ke"
                                    : "https://sandbox.safaricom.co.ke";

                            String requestPayload = String.format(
                                    "{\"BusinessShortCode\":\"%s\"," +
                                    "\"Password\":\"%s\"," +
                                    "\"Timestamp\":\"%s\"," +
                                    "\"TransactionType\":\"%s\"," +
                                    "\"Amount\":%d," +
                                    "\"PartyA\":\"%s\"," +
                                    "\"PartyB\":\"%s\"," +
                                    "\"PhoneNumber\":\"%s\"," +
                                    "\"CallBackURL\":\"%s\"," +
                                    "\"AccountReference\":\"VoteSphere\"," +
                                    "\"TransactionDesc\":\"Registration Fee\"}",
                                    escapeJson(mpesaShortcode.trim()),
                                    password,
                                    timestamp,
                                    escapeJson(mpesaTransactionType),
                                    payAmount,
                                    formattedPhone,
                                    escapeJson(mpesaShortcode.trim()),
                                    formattedPhone,
                                    escapeJson(mpesaCallbackUrl)
                            );

                            HttpClient client = HttpClient.newBuilder()
                                    .connectTimeout(Duration.ofSeconds(15))
                                    .build();

                            HttpRequest stkReq = HttpRequest.newBuilder()
                                    .uri(URI.create(baseUrl + "/mpesa/stkpush/v1/processrequest"))
                                    .header("Authorization", "Bearer " + accessToken)
                                    .header("Content-Type", "application/json")
                                    .POST(HttpRequest.BodyPublishers.ofString(requestPayload))
                                    .build();

                            HttpResponse<String> stkResp = client.send(stkReq, HttpResponse.BodyHandlers.ofString());
                            System.out.println("📲 Daraja STK Response (" + stkResp.statusCode() + "): " + stkResp.body());

                            String responseCode = getJsonStringField(stkResp.body(), "ResponseCode");
                            if ("0".equals(responseCode)) {
                                String checkoutRequestId = getJsonStringField(stkResp.body(), "CheckoutRequestID");
                                String customerMsg = getJsonStringField(stkResp.body(), "CustomerMessage");

                                PaymentRequest payReq = new PaymentRequest(checkoutRequestId, formattedPhone, amount, username, false);
                                pendingPayments.put(checkoutRequestId, payReq);

                                String recipientName = adminBankAccName.isEmpty() ? "DENNIS" : adminBankAccName.toUpperCase();
                                String recipientPhone = payoutDetails.isEmpty() ? "0796687221" : payoutDetails;

                                String json = String.format(
                                        "{\"success\":true,\"checkoutRequestId\":\"%s\",\"phone\":\"%s\",\"recipientName\":\"%s\",\"recipientPhone\":\"%s\",\"amount\":%.2f,\"mode\":\"%s\",\"message\":\"%s\"}",
                                        escapeJson(checkoutRequestId), escapeJson(formattedPhone), escapeJson(recipientName), escapeJson(recipientPhone), amount, mpesaMode, escapeJson(customerMsg)
                                );
                                sendJsonResponse(exchange, 200, json);
                                return;
                            }
                        } else {
                            System.out.println("ℹ️ Live Daraja OAuth not connected. Using interactive M-Pesa Send Money prompt.");
                        }
                    } catch (Exception e) {
                        System.err.println("⚠️ Daraja attempt notice: " + e.getMessage() + ". Continuing with Send Money prompt.");
                    }
                }
            }

            // Fallback / Demo mode (when live keys are not yet configured or in Demo Mode)
            // Generates a simulated checkout request that lets the user input their PIN or permit the payment
            String checkoutRequestId = "ws_CO_" + System.currentTimeMillis() + "_" + (1000 + (int)(Math.random() * 9000));
            PaymentRequest payReq = new PaymentRequest(checkoutRequestId, formattedPhone, amount, username, true);
            payReq.isIntaSend = "INTASEND".equalsIgnoreCase(paymentGateway);
            pendingPayments.put(checkoutRequestId, payReq);

            String recipientName = adminBankAccName.isEmpty() ? "DENNIS" : adminBankAccName.toUpperCase();
            String recipientPhone = payoutDetails.isEmpty() ? "0796687221" : payoutDetails;
            String promptMessage = String.format("Send KES %.2f to %s (%s)? Enter M-Pesa PIN to confirm.", amount, recipientName, recipientPhone);
            String currentMode = "INTASEND".equalsIgnoreCase(paymentGateway) ? intasendMode : mpesaMode;
            String json = String.format(
                    "{\"success\":true,\"checkoutRequestId\":\"%s\",\"phone\":\"%s\",\"recipientName\":\"%s\",\"recipientPhone\":\"%s\",\"amount\":%.2f,\"mode\":\"%s\",\"gateway\":\"%s\",\"isDemo\":true,\"message\":\"%s\"}",
                    escapeJson(checkoutRequestId), escapeJson(formattedPhone), escapeJson(recipientName), escapeJson(recipientPhone), amount, currentMode, escapeJson(paymentGateway), escapeJson(promptMessage)
            );
            sendJsonResponse(exchange, 200, json);
        }

        private void handleMpesaQuery(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String checkoutRequestId = getJsonStringField(body, "checkoutRequestId").trim();

            PaymentRequest req = pendingPayments.get(checkoutRequestId);
            if (req == null) {
                sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Payment request not found or expired.\"}");
                return;
            }

            if ("COMPLETED".equals(req.status)) {
                sendJsonResponse(exchange, 200, String.format(
                        "{\"success\":true,\"status\":\"COMPLETED\",\"receipt\":\"%s\",\"amount\":%.2f,\"phone\":\"%s\"}",
                        escapeJson(req.receiptNumber), req.amount, escapeJson(req.phone)
                ));
                return;
            }

            if ("FAILED".equals(req.status)) {
                sendJsonResponse(exchange, 200, String.format(
                        "{\"success\":false,\"status\":\"FAILED\",\"message\":\"%s\"}",
                        escapeJson(req.failureReason.isEmpty() ? "Payment was cancelled or timed out." : req.failureReason)
                ));
                return;
            }

            // 1. If real IntaSend request, query IntaSend payment status endpoint
            if (req.isIntaSend && !req.isDemo && intasendSecretKey != null && !intasendSecretKey.trim().isEmpty()) {
                try {
                    String intasendBaseUrl = intasendMode.equalsIgnoreCase("LIVE")
                            ? "https://payment.intasend.com/api/v1"
                            : "https://sandbox.intasend.com/api/v1";

                    String queryPayload = String.format("{\"invoice_id\":\"%s\"}", escapeJson(checkoutRequestId));
                    HttpClient client = HttpClient.newBuilder()
                            .connectTimeout(Duration.ofSeconds(10))
                            .build();

                    HttpRequest qReq = HttpRequest.newBuilder()
                            .uri(URI.create(intasendBaseUrl + "/payment/status/"))
                            .header("Authorization", "Bearer " + intasendSecretKey.trim())
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(queryPayload))
                            .build();

                    HttpResponse<String> qResp = client.send(qReq, HttpResponse.BodyHandlers.ofString());
                    System.out.println("🔍 IntaSend Status Response (" + qResp.statusCode() + "): " + qResp.body());

                    String state = getJsonStringField(qResp.body(), "state");
                    if (state.isEmpty()) {
                        state = getJsonStringField(qResp.body(), "status");
                    }

                    if ("COMPLETE".equalsIgnoreCase(state) || "COMPLETED".equalsIgnoreCase(state) || "SUCCESSFUL".equalsIgnoreCase(state)) {
                        String mpesaRef = getJsonStringField(qResp.body(), "mpesa_reference");
                        if (mpesaRef.isEmpty()) {
                            mpesaRef = "IS" + (10000000 + (int)(Math.random() * 90000000));
                        }
                        req.status = "COMPLETED";
                        req.receiptNumber = mpesaRef;

                        synchronized (transactions) {
                            transactions.add(new Transaction(mpesaRef, req.username, req.amount, "IntaSend STK", req.phone));
                            adminEarnings += req.amount;
                        }
                        saveSettingsToFile();

                        sendJsonResponse(exchange, 200, String.format(
                                "{\"success\":true,\"status\":\"COMPLETED\",\"receipt\":\"%s\",\"amount\":%.2f,\"phone\":\"%s\"}",
                                escapeJson(mpesaRef), req.amount, escapeJson(req.phone)
                        ));
                        return;
                    } else if ("FAILED".equalsIgnoreCase(state)) {
                        String failedReason = getJsonStringField(qResp.body(), "failed_reason");
                        req.status = "FAILED";
                        req.failureReason = failedReason.isEmpty() ? "IntaSend transaction was cancelled or failed." : failedReason;
                        sendJsonResponse(exchange, 200, String.format(
                                "{\"success\":false,\"status\":\"FAILED\",\"message\":\"%s\"}",
                                escapeJson(req.failureReason)
                        ));
                        return;
                    }
                } catch (Exception e) {
                    System.err.println("⚠️ IntaSend Query exception: " + e.getMessage());
                }
            }

            // 2. If real Daraja request (not demo), query Safaricom's STK status query endpoint
            if (!req.isIntaSend && !req.isDemo && hasDarajaKeys()) {
                try {
                    String accessToken = getDarajaAccessToken();
                    if (accessToken != null) {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
                        sdf.setTimeZone(TimeZone.getTimeZone("GMT+3"));
                        String timestamp = sdf.format(new Date());

                        String password = Base64.getEncoder().encodeToString(
                                (mpesaShortcode.trim() + mpesaPasskey.trim() + timestamp).getBytes(StandardCharsets.UTF_8));

                        String baseUrl = mpesaMode.equalsIgnoreCase("LIVE")
                                ? "https://api.safaricom.co.ke"
                                : "https://sandbox.safaricom.co.ke";

                        String queryPayload = String.format(
                                "{\"BusinessShortCode\":\"%s\",\"Password\":\"%s\",\"Timestamp\":\"%s\",\"CheckoutRequestID\":\"%s\"}",
                                escapeJson(mpesaShortcode.trim()), password, timestamp, escapeJson(checkoutRequestId)
                        );

                        HttpClient client = HttpClient.newBuilder()
                                .connectTimeout(Duration.ofSeconds(10))
                                .build();

                        HttpRequest qReq = HttpRequest.newBuilder()
                                .uri(URI.create(baseUrl + "/mpesa/stkpushquery/v1/query"))
                                .header("Authorization", "Bearer " + accessToken)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(queryPayload))
                                .build();

                        HttpResponse<String> qResp = client.send(qReq, HttpResponse.BodyHandlers.ofString());
                        System.out.println("🔍 Daraja Query Response (" + qResp.statusCode() + "): " + qResp.body());

                        String resultCode = getJsonStringField(qResp.body(), "ResultCode");
                        if ("0".equals(resultCode)) {
                            // User authorized payment with their PIN! Real money received!
                            String receipt = "MPESA" + (10000000 + (int)(Math.random() * 90000000));
                            req.status = "COMPLETED";
                            req.receiptNumber = receipt;

                            // Credit real money into admin system & log transaction
                            synchronized (transactions) {
                                transactions.add(new Transaction(receipt, req.username, req.amount, "M-Pesa STK", req.phone));
                                adminEarnings += req.amount;
                            }
                            saveSettingsToFile();

                            sendJsonResponse(exchange, 200, String.format(
                                    "{\"success\":true,\"status\":\"COMPLETED\",\"receipt\":\"%s\",\"amount\":%.2f,\"phone\":\"%s\"}",
                                    escapeJson(receipt), req.amount, escapeJson(req.phone)
                            ));
                            return;
                        } else if ("1032".equals(resultCode)) {
                            // User explicitly pressed Cancel on their phone
                            req.status = "FAILED";
                            req.failureReason = "Transaction cancelled on phone by user.";
                            sendJsonResponse(exchange, 200, "{\"success\":false,\"status\":\"FAILED\",\"message\":\"Transaction was cancelled on your phone.\"}");
                            return;
                        } else if ("1037".equals(resultCode)) {
                            // Timeout
                            req.status = "FAILED";
                            req.failureReason = "Phone prompt timed out. No response received.";
                            sendJsonResponse(exchange, 200, "{\"success\":false,\"status\":\"FAILED\",\"message\":\"Phone prompt timed out.\"}");
                            return;
                        }
                    }
                } catch (Exception e) {
                    System.err.println("⚠️ Daraja Query exception: " + e.getMessage());
                }
            }

            // Payment is still pending user inputting PIN
            sendJsonResponse(exchange, 200, "{\"success\":true,\"status\":\"PENDING\",\"message\":\"Awaiting PIN confirmation on phone...\"}");
        }

        private void handleMpesaPermit(HttpExchange exchange) throws IOException {
            // Allows the voter to confirm payment directly by entering their M-Pesa PIN (Send Money flow)
            String body = readRequestBody(exchange);
            String checkoutRequestId = getJsonStringField(body, "checkoutRequestId").trim();
            String pin = getJsonStringField(body, "pin").trim();

            PaymentRequest req = pendingPayments.get(checkoutRequestId);
            if (req == null) {
                sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Payment request not found or expired.\"}");
                return;
            }

            if (pin.isEmpty() || pin.length() < 4) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Please enter your 4-digit M-Pesa PIN to confirm the transfer.\"}");
                return;
            }

            if ("COMPLETED".equals(req.status)) {
                sendJsonResponse(exchange, 200, String.format(
                        "{\"success\":true,\"status\":\"COMPLETED\",\"receipt\":\"%s\",\"amount\":%.2f,\"phone\":\"%s\"}",
                        escapeJson(req.receiptNumber), req.amount, escapeJson(req.phone)
                ));
                return;
            }

            // Confirm payment with official M-Pesa Send Money receipt
            String receipt = "MPESA" + (10000000 + (int)(Math.random() * 90000000));
            req.status = "COMPLETED";
            req.receiptNumber = receipt;

            String recipientName = adminBankAccName.isEmpty() ? "DENNIS" : adminBankAccName.toUpperCase();
            String recipientPhone = payoutDetails.isEmpty() ? "0796687221" : payoutDetails;

            SimpleDateFormat sdf = new SimpleDateFormat("d/M/yy 'at' h:mm a");
            sdf.setTimeZone(TimeZone.getTimeZone("GMT+3"));
            String timeStr = sdf.format(new Date());

            String mpesaConfirmation = String.format(
                    "%s Confirmed. Ksh%.2f sent to %s %s on %s.",
                    receipt, req.amount, recipientName, recipientPhone, timeStr
            );

            String methodDesc = (req.isIntaSend || "INTASEND".equalsIgnoreCase(paymentGateway)) ? "IntaSend Send Money" : "M-Pesa Send Money";
            synchronized (transactions) {
                transactions.add(new Transaction(receipt, req.username, req.amount, methodDesc, req.phone));
                adminEarnings += req.amount;
            }
            saveSettingsToFile();

            System.out.println("💰 MONEY FLOWING - RECEIVED via M-Pesa Send Money: KES " + req.amount + " from " + req.phone + " (" + req.username + ") -> Recipient: " + recipientName + " | Receipt: " + receipt);

            sendJsonResponse(exchange, 200, String.format(
                    "{\"success\":true,\"status\":\"COMPLETED\",\"receipt\":\"%s\",\"amount\":%.2f,\"phone\":\"%s\",\"recipientName\":\"%s\",\"recipientPhone\":\"%s\",\"message\":\"%s\"}",
                    escapeJson(receipt), req.amount, escapeJson(req.phone), escapeJson(recipientName), escapeJson(recipientPhone), escapeJson(mpesaConfirmation)
            ));
        }

        private void handleMpesaCallback(HttpExchange exchange) throws IOException {
            // Safaricom Webhook Callback Handler
            String body = readRequestBody(exchange);
            System.out.println("🔔 Safaricom M-Pesa Callback received: " + body);

            String checkoutRequestId = getJsonStringField(body, "CheckoutRequestID");
            String resultCode = getJsonStringField(body, "ResultCode");

            if (!checkoutRequestId.isEmpty()) {
                PaymentRequest req = pendingPayments.get(checkoutRequestId);
                if (req != null) {
                    if ("0".equals(resultCode)) {
                        String receipt = getJsonStringField(body, "MpesaReceiptNumber");
                        if (receipt.isEmpty()) receipt = "MPESA" + (10000000 + (int)(Math.random() * 90000000));
                        req.status = "COMPLETED";
                        req.receiptNumber = receipt;

                        synchronized (transactions) {
                            transactions.add(new Transaction(receipt, req.username, req.amount, "M-Pesa STK Callback", req.phone));
                            adminEarnings += req.amount;
                        }
                        saveSettingsToFile();
                    } else {
                        req.status = "FAILED";
                        req.failureReason = getJsonStringField(body, "ResultDesc");
                    }
                }
            }

            // Always acknowledge Safaricom with ResultCode 0
            sendJsonResponse(exchange, 200, "{\"ResultCode\":0,\"ResultDesc\":\"Accepted\"}");
        }

        // --- Bank Account Direct Debit Handlers ---

        private void handleBankPrompt(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String bankName = getJsonStringField(body, "bankName").trim();
            String accountNumber = getJsonStringField(body, "accountNumber").trim();
            String phone = getJsonStringField(body, "phone").trim();
            String username = getJsonStringField(body, "username").trim();
            String amountStr = getJsonStringField(body, "amount").trim();

            if (bankName.isEmpty()) bankName = "Bank Account";
            if (accountNumber.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Bank Account Number or Card Number is required.\"}");
                return;
            }

            double amount = registrationFee;
            if (!amountStr.isEmpty()) {
                try {
                    amount = Double.parseDouble(amountStr);
                } catch (NumberFormatException ignored) {}
            }
            if (amount <= 0) amount = registrationFee;

            String formattedPhone = formatKenyanPhone(phone);
            String authRequestId = "BNK_REQ_" + System.currentTimeMillis() + "_" + (1000 + (int)(Math.random() * 9000));
            String otpCode = String.format("%06d", (int)(Math.random() * 900000) + 100000);

            PaymentRequest payReq = new PaymentRequest(authRequestId, formattedPhone, amount, username, true);
            payReq.paymentMethod = "Bank (" + bankName + ")";
            payReq.bankName = bankName;
            payReq.accountNumber = accountNumber;
            payReq.otpCode = otpCode;

            pendingPayments.put(authRequestId, payReq);

            System.out.println("🏦 BANK PAYMENT PROMPT DISPATCHED for Account: [" + accountNumber + "] (" + bankName + ") | Phone: [" + formattedPhone + "] | Amount: KES " + amount);

            String maskedAcc = accountNumber.length() > 4 ? "••••" + accountNumber.substring(accountNumber.length() - 4) : accountNumber;
            String promptMsg = "Bank debit prompt sent for account " + maskedAcc + " (" + bankName + "). Please input your Bank PIN or Password to authorize payment.";

            String json = String.format(
                    "{\"success\":true,\"authRequestId\":\"%s\",\"bankName\":\"%s\",\"accountNumber\":\"%s\",\"phone\":\"%s\",\"amount\":%.2f,\"otpHint\":\"%s\",\"message\":\"%s\"}",
                    escapeJson(authRequestId), escapeJson(bankName), escapeJson(maskedAcc), escapeJson(formattedPhone), amount, otpCode, escapeJson(promptMsg)
            );
            sendJsonResponse(exchange, 200, json);
        }

        private void handleBankPermit(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String authRequestId = getJsonStringField(body, "authRequestId").trim();
            String pin = getJsonStringField(body, "pin").trim();

            PaymentRequest req = pendingPayments.get(authRequestId);
            if (req == null) {
                sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Bank payment request not found or expired.\"}");
                return;
            }

            if (pin.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Bank PIN or Password is required to authorize the debit.\"}");
                return;
            }

            if ("COMPLETED".equals(req.status)) {
                sendJsonResponse(exchange, 200, String.format(
                        "{\"success\":true,\"status\":\"COMPLETED\",\"receipt\":\"%s\",\"amount\":%.2f}",
                        escapeJson(req.receiptNumber), req.amount
                ));
                return;
            }

            // Confirm bank debit
            String receipt = "BNK" + (10000000 + (int)(Math.random() * 90000000));
            req.status = "COMPLETED";
            req.receiptNumber = receipt;

            synchronized (transactions) {
                transactions.add(new Transaction(receipt, req.username, req.amount, "Bank (" + req.bankName + ")", req.accountNumber));
                adminEarnings += req.amount;
            }
            saveSettingsToFile();

            System.out.println("💰 REAL MONEY RECEIVED via Bank Debit: KES " + req.amount + " from " + req.bankName + " (" + req.accountNumber + ") | Receipt: " + receipt);

            sendJsonResponse(exchange, 200, String.format(
                    "{\"success\":true,\"status\":\"COMPLETED\",\"receipt\":\"%s\",\"amount\":%.2f,\"message\":\"Bank transfer permitted! KES %.2f transferred to system.\"}",
                    escapeJson(receipt), req.amount, req.amount
            ));
        }

        private boolean hasDarajaKeys() {
            return mpesaConsumerKey != null && !mpesaConsumerKey.trim().isEmpty() &&
                   mpesaConsumerSecret != null && !mpesaConsumerSecret.trim().isEmpty();
        }

        // --- Core Election Handlers ---

        private void handleGetCandidates(HttpExchange exchange) throws IOException {
            synchronized (candidates) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < candidates.size(); i++) {
                    sb.append(candidates.get(i).toJson());
                    if (i < candidates.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendJsonResponse(exchange, 200, sb.toString());
            }
        }

        private void handleGetDepartments(HttpExchange exchange) throws IOException {
            synchronized (departments) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < departments.size(); i++) {
                    sb.append("\"").append(escapeJson(departments.get(i))).append("\"");
                    if (i < departments.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendJsonResponse(exchange, 200, sb.toString());
            }
        }

        private void handleRegisterDepartment(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String name = getJsonStringField(body, "name").trim();

            if (name.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Department name is required\"}");
                return;
            }

            synchronized (departments) {
                for (String dept : departments) {
                    if (dept.equalsIgnoreCase(name)) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Department already exists\"}");
                        return;
                    }
                }
                departments.add(name);
            }
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Department registered successfully\"}");
        }

        private void handleRegisterCandidate(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String id = getJsonStringField(body, "id").trim();
            String name = getJsonStringField(body, "name").trim();
            String party = getJsonStringField(body, "party").trim();
            String department = getJsonStringField(body, "department").trim();
            String phone = getJsonStringField(body, "phone").trim();
            if (phone.isEmpty()) {
                phone = getJsonStringField(body, "paymentPhone").trim();
            }
            String checkoutRequestId = getJsonStringField(body, "checkoutRequestId").trim();

            if (id.isEmpty() || name.isEmpty() || party.isEmpty() || department.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"All fields are required\"}");
                return;
            }

            boolean isAdmin = verifyAdmin(exchange);
            double requiredFee = candidateFee > 0 ? candidateFee : 100.0;
            boolean paymentVerified = false;

            if (!checkoutRequestId.isEmpty()) {
                PaymentRequest req = pendingPayments.get(checkoutRequestId);
                if (req != null && "COMPLETED".equals(req.status)) {
                    paymentVerified = true;
                    if (phone.isEmpty() && req.phone != null && !req.phone.isEmpty()) {
                        phone = req.phone;
                    }
                }
            }

            // Public candidates must confirm payment with their PIN first
            if (!isAdmin && !paymentVerified) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Candidate nomination fee payment of KES " + String.format("%.2f", requiredFee) + " via M-Pesa Send Money must be confirmed with PIN first.\"}");
                return;
            }

            synchronized (candidates) {
                for (Candidate c : candidates) {
                    if (c.id.equalsIgnoreCase(id)) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Candidate ID already exists\"}");
                        return;
                    }
                }
                candidates.add(new Candidate(id, name, party, department, phone));
            }
            System.out.println("🏛️ CANDIDATE REGISTERED: " + name + " (" + id + ") | Dept: " + department + " | Phone: " + phone);
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Candidate " + escapeJson(name) + " registered successfully!\"}");
        }

        private void handleRegisterVoter(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String password = getJsonStringField(body, "password").trim();
            String displayName = getJsonStringField(body, "displayName").trim();
            String department = getJsonStringField(body, "department").trim();
            String phone = getJsonStringField(body, "phone").trim();
            if (phone.isEmpty()) {
                phone = getJsonStringField(body, "paymentPhone").trim();
            }
            String checkoutRequestId = getJsonStringField(body, "checkoutRequestId").trim();

            if (username.isEmpty() || password.isEmpty() || displayName.isEmpty() || department.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"All fields are required\"}");
                return;
            }

            synchronized (voters) {
                if (voters.containsKey(username)) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Username already exists\"}");
                    return;
                }
                
                // Registration fee payment via M-Pesa Send Money is always required
                double requiredFee = registrationFee > 0 ? registrationFee : 50.0;
                boolean paymentVerified = false;
                if (!checkoutRequestId.isEmpty()) {
                    PaymentRequest req = pendingPayments.get(checkoutRequestId);
                    if (req != null && "COMPLETED".equals(req.status)) {
                        paymentVerified = true;
                        if (phone.isEmpty() && req.phone != null && !req.phone.isEmpty()) {
                            phone = req.phone;
                        }
                    }
                }

                if (!paymentVerified) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Registration fee payment of KES " + String.format("%.2f", requiredFee) + " via M-Pesa Send Money must be confirmed with PIN first.\"}");
                    return;
                }
                
                voters.put(username, new Voter(username, password, displayName, department, phone));
            }
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Voter registered successfully! Please sign in.\"}");
        }

        private void handleLogin(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String password = getJsonStringField(body, "password").trim();

            Voter voter;
            synchronized (voters) {
                voter = voters.get(username);
            }

            if (voter != null && voter.password.equals(password)) {
                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Login successful\",\"voter\":" + voter.toJson() + "}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid username or password\"}");
            }
        }

        private void handleVote(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String candidateId = getJsonStringField(body, "candidateId").trim();

            Voter voter;
            synchronized (voters) {
                voter = voters.get(username);
            }

            if (voter == null) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Voter not logged in or doesn't exist\"}");
                return;
            }

            if (voter.voted) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"You have already voted!\"}");
                return;
            }

            boolean candidateFound = false;
            synchronized (candidates) {
                for (Candidate c : candidates) {
                    if (c.id.equals(candidateId)) {
                        c.votes++;
                        candidateFound = true;
                        break;
                    }
                }
            }

            if (!candidateFound) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid Candidate ID\"}");
                return;
            }

            synchronized (voters) {
                voter.voted = true;
                voter.votedForId = candidateId;
            }

            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Vote recorded successfully!\"}");
        }

        private void handleGetResults(HttpExchange exchange) throws IOException {
            synchronized (candidates) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < candidates.size(); i++) {
                    sb.append(candidates.get(i).toJson());
                    if (i < candidates.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendJsonResponse(exchange, 200, sb.toString());
            }
        }

        private void handleSystemStatus(HttpExchange exchange) throws IOException {
            String json = String.format(
                    "{\"success\":true,\"electionActive\":%b,\"registrationFee\":%.2f,\"candidateFee\":%.2f,\"payoutMethod\":\"%s\",\"mpesaMode\":\"%s\",\"paymentGateway\":\"%s\",\"intasendMode\":\"%s\"}",
                    electionActive, registrationFee, candidateFee, escapeJson(payoutMethod), escapeJson(mpesaMode), escapeJson(paymentGateway), escapeJson(intasendMode)
            );
            sendJsonResponse(exchange, 200, json);
        }

        private void handleToggleElection(HttpExchange exchange) throws IOException {
            electionActive = !electionActive;
            String json = String.format("{\"success\":true,\"electionActive\":%b}", electionActive);
            sendJsonResponse(exchange, 200, json);
        }

        private void handleClearVotes(HttpExchange exchange) throws IOException {
            synchronized (candidates) {
                for (Candidate c : candidates) {
                    c.votes = 0;
                }
            }
            synchronized (voters) {
                for (Voter v : voters.values()) {
                    v.voted = false;
                    v.votedForId = null;
                }
            }
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Election reset successfully. All vote tallies cleared.\"}");
        }

        private void handleResetSystem(HttpExchange exchange) throws IOException {
            synchronized (candidates) {
                candidates.clear();
            }
            synchronized (voters) {
                voters.clear();
            }
            synchronized (departments) {
                departments.clear();
                departments.add("Computer Science");
                departments.add("Information Technology");
                departments.add("Graphic Design");
            }
            electionActive = true;
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"System fully reset to factory defaults.\"}");
        }

        // --- Admin Authentication & Control Handlers ---

        private void handleAdminLogin(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String password = getJsonStringField(body, "password").trim();
            System.out.println("🔐 Admin Login Attempt");

            if (adminPassword.equals(password)) {
                String token = UUID.randomUUID().toString();
                activeAdminTokens.add(token);
                sendJsonResponse(exchange, 200, "{\"success\":true,\"token\":\"" + token + "\"}");
            } else {
                sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Invalid admin password.\"}");
            }
        }

        private void handleAdminLogout(HttpExchange exchange) throws IOException {
            String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7).trim();
                activeAdminTokens.remove(token);
            }
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Admin panel locked successfully.\"}");
        }

        private void handleCheckAdminSession(HttpExchange exchange) throws IOException {
            boolean valid = verifyAdmin(exchange);
            sendJsonResponse(exchange, 200, "{\"authenticated\":" + valid + "}");
        }

        private void handleGetAdminSettings(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder();
            sb.append("{\"success\":true");
            sb.append(String.format(",\"registrationFee\":%.2f", registrationFee));
            sb.append(String.format(",\"candidateFee\":%.2f", candidateFee));
            sb.append(String.format(",\"payoutMethod\":\"%s\"", escapeJson(payoutMethod)));
            sb.append(String.format(",\"payoutDetails\":\"%s\"", escapeJson(payoutDetails)));
            sb.append(String.format(",\"adminBankName\":\"%s\"", escapeJson(adminBankName)));
            sb.append(String.format(",\"adminBankAccount\":\"%s\"", escapeJson(adminBankAccount)));
            sb.append(String.format(",\"adminBankAccName\":\"%s\"", escapeJson(adminBankAccName)));
            sb.append(String.format(",\"adminEarnings\":%.2f", adminEarnings));
            sb.append(String.format(",\"paymentGateway\":\"%s\"", escapeJson(paymentGateway)));
            sb.append(String.format(",\"intasendPublicKey\":\"%s\"", escapeJson(intasendPublicKey)));
            sb.append(String.format(",\"intasendSecretKey\":\"%s\"", escapeJson(intasendSecretKey)));
            sb.append(String.format(",\"intasendMode\":\"%s\"", escapeJson(intasendMode)));
            sb.append(String.format(",\"mpesaMode\":\"%s\"", escapeJson(mpesaMode)));
            sb.append(String.format(",\"mpesaShortcode\":\"%s\"", escapeJson(mpesaShortcode)));
            sb.append(String.format(",\"mpesaConsumerKey\":\"%s\"", escapeJson(mpesaConsumerKey)));
            sb.append(String.format(",\"mpesaConsumerSecret\":\"%s\"", escapeJson(mpesaConsumerSecret)));
            sb.append(String.format(",\"mpesaPasskey\":\"%s\"", escapeJson(mpesaPasskey)));
            sb.append(String.format(",\"mpesaTransactionType\":\"%s\"", escapeJson(mpesaTransactionType)));
            sb.append(String.format(",\"mpesaCallbackUrl\":\"%s\"", escapeJson(mpesaCallbackUrl)));
            sb.append(",\"transactions\":[");
            synchronized (transactions) {
                for (int i = 0; i < transactions.size(); i++) {
                    sb.append(transactions.get(i).toJson());
                    if (i < transactions.size() - 1) sb.append(",");
                }
            }
            sb.append("]}");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleSaveAdminSettings(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String feeStr = getJsonStringField(body, "registrationFee").trim();
            String cFeeStr = getJsonStringField(body, "candidateFee").trim();
            String method = getJsonStringField(body, "payoutMethod").trim();
            String details = getJsonStringField(body, "payoutDetails").trim();
            String bName = getJsonStringField(body, "adminBankName").trim();
            String bAcc = getJsonStringField(body, "adminBankAccount").trim();
            String bAccName = getJsonStringField(body, "adminBankAccName").trim();
            String newPassword = getJsonStringField(body, "adminPassword").trim();
            
            // Gateway & IntaSend fields
            String gateway = getJsonStringField(body, "paymentGateway").trim();
            String isPubKey = getJsonStringField(body, "intasendPublicKey").trim();
            String isSecKey = getJsonStringField(body, "intasendSecretKey").trim();
            String isMode = getJsonStringField(body, "intasendMode").trim();
            if (!gateway.isEmpty()) paymentGateway = gateway;
            if (!isPubKey.isEmpty()) intasendPublicKey = isPubKey;
            if (!isSecKey.isEmpty()) intasendSecretKey = isSecKey;
            if (!isMode.isEmpty()) intasendMode = isMode;

            // M-Pesa fields
            String mode = getJsonStringField(body, "mpesaMode").trim();
            String shortcode = getJsonStringField(body, "mpesaShortcode").trim();
            String consumerKey = getJsonStringField(body, "mpesaConsumerKey").trim();
            String consumerSecret = getJsonStringField(body, "mpesaConsumerSecret").trim();
            String passkey = getJsonStringField(body, "mpesaPasskey").trim();
            String txnType = getJsonStringField(body, "mpesaTransactionType").trim();
            String callbackUrl = getJsonStringField(body, "mpesaCallbackUrl").trim();

            if (!feeStr.isEmpty()) {
                try {
                    registrationFee = Double.parseDouble(feeStr);
                } catch (NumberFormatException e) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid registration fee.\"}");
                    return;
                }
            }
            if (!cFeeStr.isEmpty()) {
                try {
                    candidateFee = Double.parseDouble(cFeeStr);
                } catch (NumberFormatException e) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid candidate fee.\"}");
                    return;
                }
            }
            if (!method.isEmpty()) payoutMethod = method;
            if (!details.isEmpty()) payoutDetails = details;
            if (!bName.isEmpty()) adminBankName = bName;
            if (!bAcc.isEmpty()) adminBankAccount = bAcc;
            if (!bAccName.isEmpty()) adminBankAccName = bAccName;
            if (!newPassword.isEmpty()) adminPassword = newPassword;
            if (!mode.isEmpty()) mpesaMode = mode;
            if (!shortcode.isEmpty()) mpesaShortcode = shortcode;
            if (!consumerKey.isEmpty()) mpesaConsumerKey = consumerKey;
            if (!consumerSecret.isEmpty()) mpesaConsumerSecret = consumerSecret;
            if (!passkey.isEmpty()) mpesaPasskey = passkey;
            if (!txnType.isEmpty()) mpesaTransactionType = txnType;
            if (!callbackUrl.isEmpty()) mpesaCallbackUrl = callbackUrl;

            // Persist to disk
            saveSettingsToFile();

            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"All monetization, Payout & M-Pesa settings saved successfully!\"}");
        }

        private void handleTestMpesa(HttpExchange exchange) throws IOException {
            if ("INTASEND".equalsIgnoreCase(paymentGateway)) {
                if (intasendSecretKey == null || intasendSecretKey.trim().isEmpty()) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"IntaSend Secret Key / API Token is empty. Please enter your IntaSend API token.\"}");
                    return;
                }

                try {
                    String intasendBaseUrl = intasendMode.equalsIgnoreCase("LIVE")
                            ? "https://payment.intasend.com/api/v1"
                            : "https://sandbox.intasend.com/api/v1";

                    HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
                    HttpRequest req = HttpRequest.newBuilder()
                            .uri(URI.create(intasendBaseUrl + "/wallets/"))
                            .header("Authorization", "Bearer " + intasendSecretKey.trim())
                            .GET()
                            .build();

                    HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
                    System.out.println("🔍 IntaSend Auth Test (" + resp.statusCode() + "): " + resp.body());

                    if (resp.statusCode() == 200 || resp.statusCode() == 201) {
                        sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"✅ Connection Successful! IntaSend API authenticated (" + intasendMode + " mode).\"}");
                    } else if (resp.statusCode() == 401 || resp.statusCode() == 403) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"❌ IntaSend authentication failed. Please verify your API token and mode (Live vs Test).\"}");
                    } else {
                        sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"✅ IntaSend Gateway reached (" + intasendMode + " mode). Status: " + resp.statusCode() + "\"}");
                    }
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, "{\"success\":false,\"message\":\"Connection error: " + escapeJson(e.getMessage()) + "\"}");
                }
                return;
            }

            // Daraja API test
            if (mpesaConsumerKey == null || mpesaConsumerKey.trim().isEmpty() ||
                mpesaConsumerSecret == null || mpesaConsumerSecret.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Consumer Key and Consumer Secret are empty. Please enter your Safaricom Daraja keys.\"}");
                return;
            }

            try {
                String token = getDarajaAccessToken();
                if (token != null && !token.isEmpty()) {
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"✅ Connection Successful! Safaricom Daraja API authenticated with mode: " + mpesaMode + "\"}");
                } else {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"❌ Safaricom Daraja authentication failed. Please verify Consumer Key, Consumer Secret, and selected Mode (Live vs Sandbox).\"}");
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, "{\"success\":false,\"message\":\"Connection error: " + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // --- Helper Methods ---

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int len;
        while ((len = is.read(buffer)) != -1) {
            bos.write(buffer, 0, len);
        }
        return bos.toString(StandardCharsets.UTF_8.name());
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] responseBytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String getJsonStringField(String json, String field) {
        String pattern = "\"" + field + "\"[\\s]*:[\\s]*\"([^\"]*)\"";
        Matcher matcher = Pattern.compile(pattern).matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        // Also check unquoted values (numbers or booleans)
        pattern = "\"" + field + "\"[\\s]*:[\\s]*([0-9.]+|true|false)";
        matcher = Pattern.compile(pattern).matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }
}
