package samakiLink;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SamakiServer {

    private static final int PORT = 8081;
    
    // In-memory Database
    private static final Map<String, User> users = new ConcurrentHashMap<>();
    private static final List<CatchListing> listings = new CopyOnWriteArrayList<>();
    private static final Map<String, Auction> auctions = new ConcurrentHashMap<>();
    private static final List<CoopPool> pools = new CopyOnWriteArrayList<>();
    private static final List<Booking> bookings = new CopyOnWriteArrayList<>();
    private static final Map<String, FisherTradeProfile> tradeProfiles = new ConcurrentHashMap<>();
    private static final List<EscrowTx> escrowTxs = new CopyOnWriteArrayList<>();
    private static final List<String> landingSites = new ArrayList<>();
    
    // Fee Models and Configurations
    static class FeeSettings {
        double regFee;
        double monthlyFee;
        public FeeSettings(double regFee, double monthlyFee) {
            this.regFee = regFee;
            this.monthlyFee = monthlyFee;
        }
    }
    
    static class FeePayment {
        String txId;
        String username;
        String role;
        String feeType; // "Registration" or "Monthly Installment"
        double amount;
        long timestamp;
        
        public FeePayment(String txId, String username, String role, String feeType, double amount, long timestamp) {
            this.txId = txId;
            this.username = username;
            this.role = role;
            this.feeType = feeType;
            this.amount = amount;
            this.timestamp = timestamp;
        }
        
        public String toJson() {
            return String.format("{\"txId\":\"%s\",\"username\":\"%s\",\"role\":\"%s\",\"feeType\":\"%s\",\"amount\":%.2f,\"timestamp\":%d}",
                    escapeJson(txId), escapeJson(username), escapeJson(role), escapeJson(feeType), amount, timestamp);
        }
    }
    
    private static final Map<String, FeeSettings> roleFees = new ConcurrentHashMap<>();
    private static final List<FeePayment> feePayments = new CopyOnWriteArrayList<>();
    private static double adminEarnings = 0.0;
    
    private static String getFeeCategory(String role) {
        if (role == null) return "Other";
        if (role.equalsIgnoreCase("Fisher") || role.equalsIgnoreCase("Cooperative")) {
            return "Seller";
        } else if (role.equalsIgnoreCase("Transporter") || role.equalsIgnoreCase("Cold Storage Operator")) {
            return "ServiceProvider";
        } else if (role.toLowerCase().contains("buyer") || role.toLowerCase().contains("restaurant") || role.toLowerCase().contains("hotel") || role.toLowerCase().contains("processor") || role.toLowerCase().contains("supermarket")) {
            return "Buyer";
        }
        return "Other";
    }
    
    static {
        // Initialize default platform fees
        roleFees.put("Seller", new FeeSettings(1000.0, 200.0));
        roleFees.put("Buyer", new FeeSettings(5000.0, 1000.0));
        roleFees.put("ServiceProvider", new FeeSettings(3000.0, 500.0));

        // Pre-populate landing sites
        landingSites.addAll(Arrays.asList("Dunga Beach", "Homa Bay", "Mbita", "Mfangano Island", "Sori Beach"));

        // Pre-populate users representing all 12 distinct roles
        users.put("fisher1", new User("fisher1", "pass", "Juma Omari", "Fisher", "Dunga Beach", 2500.0));
        users.put("fisher2", new User("fisher2", "pass", "Alice Achieng", "Fisher", "Homa Bay", 1200.0));
        users.put("bmu1", new User("bmu1", "pass", "Dunga BMU Inspector", "BMU", "Dunga Beach", 0.0));
        users.put("bmu2", new User("bmu2", "pass", "Homa Bay BMU Inspector", "BMU", "Homa Bay", 0.0));
        users.put("coop1", new User("coop1", "pass", "Lake Victoria Fishers Coop", "Cooperative", "Dunga Beach", 15000.0));
        users.put("buyer1", new User("buyer1", "pass", "Amani Local Traders", "Fish Buyer / Local Trader", "Kisumu", 50000.0));
        users.put("buyer2", new User("buyer2", "pass", "Lakeside Sunset Resort", "Restaurant / Hotel", "Kisumu", 85000.0));
        users.put("buyer3", new User("buyer3", "pass", "Nile Perch Processors Ltd", "Fish Processor", "Kisumu", 250000.0));
        users.put("buyer4", new User("buyer4", "pass", "Naivas Supermarket Chain", "Supermarket / Wholesale Buyer", "Nairobi", 500000.0));
        users.put("transporter1", new User("transporter1", "pass", "SamakiMove Logistics", "Transporter", "Kisumu", 5000.0));
        users.put("coldstorage1", new User("coldstorage1", "pass", "SamakiCold Hubs Kisumu", "Cold Storage Operator", "Kisumu", 7500.0));
        users.put("admin1", new User("admin1", "pass", "Beyond Administrator", "Foundation Administrator", "Nairobi", 0.0));
        users.put("gov1", new User("gov1", "pass", "KFMA Observer (Gov)", "Government / Fisheries Observer", "Nairobi", 0.0));
        users.put("donor1", new User("donor1", "pass", "Beyond Foundation Donor", "Development Partner / Data Viewer", "London", 0.0));

        // Pre-populate Fisher Trade Profiles for rating/credit scoring demo
        tradeProfiles.put("fisher1", new FisherTradeProfile("fisher1", 1240.0, 94, 4.8, 48));
        tradeProfiles.put("fisher2", new FisherTradeProfile("fisher2", 450.0, 88, 4.2, 18));

        // Pre-populate some historical listings to generate initial SFPI rates (weighted averages)
        listings.add(new CatchListing("HIST-1", "fisher1", "Tilapia", 120.0, "Fresh", "Dunga Beach", "High", 350.0, "Sold", System.currentTimeMillis() - 86400000L * 2));
        listings.get(0).verifiedWeight = 120.0;
        listings.get(0).qualityScore = 9;
        listings.get(0).salePrice = 360.0;
        listings.get(0).buyerId = "buyer1";

        listings.add(new CatchListing("HIST-2", "fisher1", "Nile Perch", 200.0, "Chilled", "Dunga Beach", "High", 450.0, "Sold", System.currentTimeMillis() - 86400000L * 3));
        listings.get(1).verifiedWeight = 195.0;
        listings.get(1).qualityScore = 10;
        listings.get(1).salePrice = 460.0;
        listings.get(1).buyerId = "buyer3";

        listings.add(new CatchListing("HIST-3", "fisher2", "Tilapia", 80.0, "Fresh", "Homa Bay", "Normal", 320.0, "Sold", System.currentTimeMillis() - 86400000L * 1));
        listings.get(2).verifiedWeight = 80.0;
        listings.get(2).qualityScore = 8;
        listings.get(2).salePrice = 330.0;
        listings.get(2).buyerId = "buyer2";

        listings.add(new CatchListing("HIST-4", "fisher2", "Omena (Dagaa)", 300.0, "Dried", "Homa Bay", "Low", 150.0, "Sold", System.currentTimeMillis() - 86400000L * 4));
        listings.get(3).verifiedWeight = 300.0;
        listings.get(3).qualityScore = 8;
        listings.get(3).salePrice = 145.0;
        listings.get(3).buyerId = "buyer1";

        // Pre-populate some active listings for interactive flows
        listings.add(new CatchListing("LIST-001", "fisher1", "Tilapia", 50.0, "Fresh", "Dunga Beach", "High", 360.0, "Pending Verification", System.currentTimeMillis()));
        listings.add(new CatchListing("LIST-002", "fisher2", "Nile Perch", 150.0, "Fresh", "Homa Bay", "High", 480.0, "Auction Active", System.currentTimeMillis() - 10000L));
        listings.add(new CatchListing("LIST-003", "fisher1", "Omena (Dagaa)", 500.0, "Dried", "Dunga Beach", "Normal", 160.0, "Direct Market", System.currentTimeMillis() - 60000L));

        // Start active auction for LIST-002
        auctions.put("LIST-002", new Auction("LIST-002", 480.0, "buyer1", System.currentTimeMillis() + 180000L, true)); // 3 minutes remaining
    }

    public static void main(String[] args) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            
            // Set up context handlers
            server.createContext("/", new StaticFileHandler());
            server.createContext("/api", new ApiHandler());
            
            // Use multi-threaded executor
            server.setExecutor(Executors.newFixedThreadPool(10));
            
            // Start the simulated live bidder scheduler
            ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
            scheduler.scheduleAtFixedRate(SamakiServer::tickAuctions, 1, 1, TimeUnit.SECONDS);

            System.out.println("🚀 SamakiLink Africa Server started on http://localhost:" + PORT);
            server.start();
        } catch (IOException e) {
            System.err.println("❌ Failed to start server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // --- Simulated Bidder and Auction Timer Tick ---
    private static void tickAuctions() {
        long now = System.currentTimeMillis();
        for (Auction auction : auctions.values()) {
            if (!auction.active) continue;

            // Check if auction is expired
            if (now >= auction.endTimeMillis) {
                auction.active = false;
                // Finalize sale
                CatchListing listing = findListing(auction.listingId);
                if (listing != null) {
                    listing.status = "Pending Escrow";
                    listing.salePrice = auction.currentBid;
                    listing.buyerId = auction.currentBidder;
                    listing.passportId = "SL-PV-" + String.format("%06d", (int)(Math.random() * 1000000)) + "-" + String.format("%04d", (int)(Math.random() * 1000));
                    
                    // Create Escrow Transaction
                    String txId = "ESC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                    escrowTxs.add(new EscrowTx(txId, listing.id, listing.buyerId, listing.fisherId, listing.salePrice * (listing.verifiedWeight > 0 ? listing.verifiedWeight : listing.weight), "Locked"));

                    // Deduct from buyer balance
                    User buyer = users.get(listing.buyerId);
                    if (buyer != null) {
                        buyer.balance = Math.max(0, buyer.balance - (listing.salePrice * (listing.verifiedWeight > 0 ? listing.verifiedWeight : listing.weight)));
                    }
                }
                continue;
            }

            // Simulate random bids from other buyers
            if (Math.random() < 0.15) { // 15% chance of bid per second
                List<String> buyerIds = Arrays.asList("buyer2", "buyer3", "buyer4");
                String randomBuyer = buyerIds.get((int)(Math.random() * buyerIds.size()));
                if (!randomBuyer.equals(auction.currentBidder)) {
                    double raise = Math.round((5 + Math.random() * 20) * 100.0) / 100.0;
                    double newBid = Math.round((auction.currentBid + raise) * 100.0) / 100.0;
                    
                    // Ensure buyer has sufficient balance
                    User buyerUser = users.get(randomBuyer);
                    CatchListing listing = findListing(auction.listingId);
                    double weight = listing != null ? (listing.verifiedWeight > 0 ? listing.verifiedWeight : listing.weight) : 1.0;
                    if (buyerUser != null && buyerUser.balance >= (newBid * weight)) {
                        auction.currentBid = newBid;
                        auction.currentBidder = randomBuyer;
                        auction.bids.add(new BidRecord(randomBuyer, newBid, System.currentTimeMillis()));
                    }
                }
            }
        }
    }

    private static CatchListing findListing(String id) {
        for (CatchListing cl : listings) {
            if (cl.id.equals(id)) return cl;
        }
        return null;
    }

    // --- Data Models ---

    static class User {
        String username;
        String password;
        String displayName;
        String role;
        String location;
        double balance;

        public User(String username, String password, String displayName, String role, String location, double balance) {
            this.username = username;
            this.password = password;
            this.displayName = displayName;
            this.role = role;
            this.location = location;
            this.balance = balance;
        }

        public String toJson() {
            return String.format("{\"username\":\"%s\",\"displayName\":\"%s\",\"role\":\"%s\",\"location\":\"%s\",\"balance\":%.2f}",
                    escapeJson(username), escapeJson(displayName), escapeJson(role), escapeJson(location), balance);
        }
    }

    static class CatchListing {
        String id;
        String fisherId;
        String species;
        double weight;
        String condition;
        String landingLocation;
        String urgency;
        double priceExpectation;
        String status; // "Pending Verification", "Verified", "Auction Active", "Direct Market", "Pending Escrow", "Completed", "Aggregated"
        long timestamp;
        double verifiedWeight = 0.0;
        int qualityScore = 0;
        String bmuValidator = "";
        String coopPoolId = "";
        String buyerId = "";
        double salePrice = 0.0;
        String passportId = "";

        public CatchListing(String id, String fisherId, String species, double weight, String condition, String landingLocation, String urgency, double priceExpectation, String status, long timestamp) {
            this.id = id;
            this.fisherId = fisherId;
            this.species = species;
            this.weight = weight;
            this.condition = condition;
            this.landingLocation = landingLocation;
            this.urgency = urgency;
            this.priceExpectation = priceExpectation;
            this.status = status;
            this.timestamp = timestamp;
        }

        public String toJson() {
            return String.format("{\"id\":\"%s\",\"fisherId\":\"%s\",\"species\":\"%s\",\"weight\":%.2f,\"condition\":\"%s\",\"landingLocation\":\"%s\",\"urgency\":\"%s\",\"priceExpectation\":%.2f,\"status\":\"%s\",\"timestamp\":%d,\"verifiedWeight\":%.2f,\"qualityScore\":%d,\"bmuValidator\":\"%s\",\"coopPoolId\":\"%s\",\"buyerId\":\"%s\",\"salePrice\":%.2f,\"passportId\":\"%s\"}",
                    escapeJson(id), escapeJson(fisherId), escapeJson(species), weight, escapeJson(condition), escapeJson(landingLocation), escapeJson(urgency), priceExpectation, escapeJson(status), timestamp, verifiedWeight, qualityScore, escapeJson(bmuValidator), escapeJson(coopPoolId), escapeJson(buyerId), salePrice, escapeJson(passportId));
        }
    }

    static class BidRecord {
        String bidderId;
        double amount;
        long timestamp;

        public BidRecord(String bidderId, double amount, long timestamp) {
            this.bidderId = bidderId;
            this.amount = amount;
            this.timestamp = timestamp;
        }

        public String toJson() {
            return String.format("{\"bidderId\":\"%s\",\"amount\":%.2f,\"timestamp\":%d}",
                    escapeJson(bidderId), amount, timestamp);
        }
    }

    static class Auction {
        String listingId;
        double currentBid;
        String currentBidder;
        long endTimeMillis;
        boolean active;
        List<BidRecord> bids;

        public Auction(String listingId, double currentBid, String currentBidder, long endTimeMillis, boolean active) {
            this.listingId = listingId;
            this.currentBid = currentBid;
            this.currentBidder = currentBidder;
            this.endTimeMillis = endTimeMillis;
            this.active = active;
            this.bids = new CopyOnWriteArrayList<>();
            this.bids.add(new BidRecord(currentBidder, currentBid, System.currentTimeMillis()));
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < bids.size(); i++) {
                sb.append(bids.get(i).toJson());
                if (i < bids.size() - 1) sb.append(",");
            }
            sb.append("]");

            return String.format("{\"listingId\":\"%s\",\"currentBid\":%.2f,\"currentBidder\":\"%s\",\"endTimeMillis\":%d,\"active\":%b,\"bids\":%s}",
                    escapeJson(listingId), currentBid, escapeJson(currentBidder), endTimeMillis, active, sb.toString());
        }
    }

    static class CoopPool {
        String id;
        String creatorCoopId;
        String name;
        List<String> listings;
        String status; // "Aggregated", "Sold"

        public CoopPool(String id, String creatorCoopId, String name, List<String> listings, String status) {
            this.id = id;
            this.creatorCoopId = creatorCoopId;
            this.name = name;
            this.listings = listings;
            this.status = status;
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < listings.size(); i++) {
                sb.append("\"").append(escapeJson(listings.get(i))).append("\"");
                if (i < listings.size() - 1) sb.append(",");
            }
            sb.append("]");

            return String.format("{\"id\":\"%s\",\"creatorCoopId\":\"%s\",\"name\":\"%s\",\"listings\":%s,\"status\":\"%s\"}",
                    escapeJson(id), escapeJson(creatorCoopId), escapeJson(name), sb.toString(), escapeJson(status));
        }
    }

    static class Booking {
        String id;
        String type; // "transporter" or "coldStorage"
        String itemId; // vehicle license or storage hub id
        String providerName;
        double rate;
        String date;
        String buyerId;
        String status; // "Confirmed"

        public Booking(String id, String type, String itemId, String providerName, double rate, String date, String buyerId, String status) {
            this.id = id;
            this.type = type;
            this.itemId = itemId;
            this.providerName = providerName;
            this.rate = rate;
            this.date = date;
            this.buyerId = buyerId;
            this.status = status;
        }

        public String toJson() {
            return String.format("{\"id\":\"%s\",\"type\":\"%s\",\"itemId\":\"%s\",\"providerName\":\"%s\",\"rate\":%.2f,\"date\":\"%s\",\"buyerId\":\"%s\",\"status\":\"%s\"}",
                    escapeJson(id), escapeJson(type), escapeJson(itemId), escapeJson(providerName), rate, escapeJson(date), escapeJson(buyerId), escapeJson(status));
        }
    }

    static class FisherTradeProfile {
        String fisherId;
        double salesVolume;
        int reliabilityScore;
        double rating;
        int completedSalesCount;

        public FisherTradeProfile(String fisherId, double salesVolume, int reliabilityScore, double rating, int completedSalesCount) {
            this.fisherId = fisherId;
            this.salesVolume = salesVolume;
            this.reliabilityScore = reliabilityScore;
            this.rating = rating;
            this.completedSalesCount = completedSalesCount;
        }

        public String toJson() {
            return String.format("{\"fisherId\":\"%s\",\"salesVolume\":%.2f,\"reliabilityScore\":%d,\"rating\":%.1f,\"completedSalesCount\":%d}",
                    escapeJson(fisherId), salesVolume, reliabilityScore, rating, completedSalesCount);
        }
    }

    static class EscrowTx {
        String id;
        String listingId;
        String buyerId;
        String fisherId;
        double amount;
        String status; // "Locked", "Released", "Refunded"

        public EscrowTx(String id, String listingId, String buyerId, String fisherId, double amount, String status) {
            this.id = id;
            this.listingId = listingId;
            this.buyerId = buyerId;
            this.fisherId = fisherId;
            this.amount = amount;
            this.status = status;
        }

        public String toJson() {
            return String.format("{\"id\":\"%s\",\"listingId\":\"%s\",\"buyerId\":\"%s\",\"fisherId\":\"%s\",\"amount\":%.2f,\"status\":\"%s\"}",
                    escapeJson(id), escapeJson(listingId), escapeJson(buyerId), escapeJson(fisherId), amount, escapeJson(status));
        }
    }

    // --- HTTP Handlers ---

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }

            File baseDir = new File("src/samakiLink/resources/web").getAbsoluteFile();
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
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            try {
                if (path.equals("/api/users") && method.equalsIgnoreCase("GET")) {
                    handleGetUsers(exchange);
                } else if (path.equals("/api/login") && method.equalsIgnoreCase("POST")) {
                    handleLogin(exchange);
                } else if (path.equals("/api/register") && method.equalsIgnoreCase("POST")) {
                    handleRegister(exchange);
                } else if (path.equals("/api/admin/fee-stats") && method.equalsIgnoreCase("GET")) {
                    handleGetFeeStats(exchange);
                } else if (path.equals("/api/admin/update-fees") && method.equalsIgnoreCase("POST")) {
                    handleUpdateFees(exchange);
                } else if (path.equals("/api/pay-installment") && method.equalsIgnoreCase("POST")) {
                    handlePayInstallment(exchange);
                } else if (path.equals("/api/catch-listings") && method.equalsIgnoreCase("GET")) {
                    handleGetListings(exchange);
                } else if (path.equals("/api/create-listing") && method.equalsIgnoreCase("POST")) {
                    handleCreateListing(exchange);
                } else if (path.equals("/api/verify-listing") && method.equalsIgnoreCase("POST")) {
                    handleVerifyListing(exchange);
                } else if (path.equals("/api/start-auction") && method.equalsIgnoreCase("POST")) {
                    handleStartAuction(exchange);
                } else if (path.equals("/api/place-bid") && method.equalsIgnoreCase("POST")) {
                    handlePlaceBid(exchange);
                } else if (path.equals("/api/auctions") && method.equalsIgnoreCase("GET")) {
                    handleGetAuctions(exchange);
                } else if (path.equals("/api/aggregate-listings") && method.equalsIgnoreCase("POST")) {
                    handleAggregateListings(exchange);
                } else if (path.equals("/api/coop-pools") && method.equalsIgnoreCase("GET")) {
                    handleGetPools(exchange);
                } else if (path.equals("/api/escrow-deposit") && method.equalsIgnoreCase("POST")) {
                    handleEscrowDeposit(exchange);
                } else if (path.equals("/api/escrow-release") && method.equalsIgnoreCase("POST")) {
                    handleEscrowRelease(exchange);
                } else if (path.equals("/api/escrow-txs") && method.equalsIgnoreCase("GET")) {
                    handleGetEscrowTxs(exchange);
                } else if (path.equals("/api/book-service") && method.equalsIgnoreCase("POST")) {
                    handleBookService(exchange);
                } else if (path.equals("/api/bookings") && method.equalsIgnoreCase("GET")) {
                    handleGetBookings(exchange);
                } else if (path.equals("/api/sfpi") && method.equalsIgnoreCase("GET")) {
                    handleGetSfpi(exchange);
                } else if (path.equals("/api/trade-profiles") && method.equalsIgnoreCase("GET")) {
                    handleGetTradeProfiles(exchange);
                } else if (path.equals("/api/market-fairness") && method.equalsIgnoreCase("GET")) {
                    handleGetMarketFairness(exchange);
                } else if (path.equals("/api/offline-sync") && method.equalsIgnoreCase("POST")) {
                    handleOfflineSync(exchange);
                } else {
                    sendJsonResponse(exchange, 404, "{\"error\":\"Not Found\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }

        private void handleGetUsers(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("[");
            int count = 0;
            for (User u : users.values()) {
                sb.append(u.toJson());
                if (++count < users.size()) sb.append(",");
            }
            sb.append("]");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleLogin(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String password = getJsonStringField(body, "password").trim();

            User user = users.get(username);
            if (user != null && user.password.equals(password)) {
                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Login successful\",\"user\":" + user.toJson() + "}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid username or password\"}");
            }
        }

        private void handleRegister(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            String password = getJsonStringField(body, "password").trim();
            String displayName = getJsonStringField(body, "displayName").trim();
            String role = getJsonStringField(body, "role").trim();
            String location = getJsonStringField(body, "location").trim();
            double initialCapital = getJsonNumericField(body, "initialCapital");

            if (username.isEmpty() || password.isEmpty() || displayName.isEmpty() || role.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"All fields are required\"}");
                return;
            }

            if (users.containsKey(username)) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Username already exists\"}");
                return;
            }

            if (initialCapital <= 0) {
                // Set default starting capital if not provided
                initialCapital = role.contains("Buyer") || role.contains("Restaurant") || role.contains("Processor") || role.contains("Supermarket") ? 100000.0 : (role.contains("Transporter") || role.contains("Cold Storage") ? 10000.0 : 5000.0);
            }

            String category = getFeeCategory(role);
            FeeSettings settings = roleFees.get(category);
            double regFee = (settings != null) ? settings.regFee : 0.0;

            if (initialCapital < regFee) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Starting capital must be at least the Registration Fee of KSh " + regFee + "\"}");
                return;
            }

            double netBalance = initialCapital - regFee;
            User u = new User(username, password, displayName, role, location, netBalance);
            users.put(username, u);

            if (regFee > 0) {
                adminEarnings += regFee;
                String paymentId = "REG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                feePayments.add(new FeePayment(paymentId, username, role, "Registration", regFee, System.currentTimeMillis()));
            }

            if (role.equals("Fisher")) {
                tradeProfiles.put(username, new FisherTradeProfile(username, 0.0, 100, 5.0, 0));
            }

            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"User registered successfully! Paid registration fee of KSh " + regFee + "\",\"user\":" + u.toJson() + "}");
        }

        private void handleGetListings(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < listings.size(); i++) {
                sb.append(listings.get(i).toJson());
                if (i < listings.size() - 1) sb.append(",");
            }
            sb.append("]");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleCreateListing(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String fisherId = getJsonStringField(body, "fisherId").trim();
            String species = getJsonStringField(body, "species").trim();
            double weight = getJsonNumericField(body, "weight");
            String condition = getJsonStringField(body, "condition").trim();
            String landingLocation = getJsonStringField(body, "landingLocation").trim();
            String urgency = getJsonStringField(body, "urgency").trim();
            double priceExpectation = getJsonNumericField(body, "priceExpectation");
            String status = getJsonStringField(body, "status").trim();

            if (status.isEmpty()) status = "Pending Verification";

            String id = "LIST-" + String.format("%03d", listings.size() + 1);
            CatchListing cl = new CatchListing(id, fisherId, species, weight, condition, landingLocation, urgency, priceExpectation, status, System.currentTimeMillis());
            listings.add(cl);

            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Listing created successfully\",\"listing\":" + cl.toJson() + "}");
        }

        private void handleVerifyListing(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String listingId = getJsonStringField(body, "listingId").trim();
            double verifiedWeight = getJsonNumericField(body, "verifiedWeight");
            int qualityScore = (int) getJsonNumericField(body, "qualityScore");
            String validator = getJsonStringField(body, "bmuValidator").trim();

            CatchListing cl = findListing(listingId);
            if (cl != null) {
                cl.verifiedWeight = verifiedWeight;
                cl.qualityScore = qualityScore;
                cl.bmuValidator = validator;
                cl.status = "Direct Market"; // Releases to standard market by default after BMU checks

                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Listing verified and released to market\",\"listing\":" + cl.toJson() + "}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Listing not found\"}");
            }
        }

        private void handleStartAuction(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String listingId = getJsonStringField(body, "listingId").trim();
            double startPrice = getJsonNumericField(body, "startPrice");
            long durationSec = (long) getJsonNumericField(body, "durationSec");

            CatchListing cl = findListing(listingId);
            if (cl != null) {
                cl.status = "Auction Active";
                long endTime = System.currentTimeMillis() + (durationSec * 1000L);
                Auction au = new Auction(listingId, startPrice, cl.fisherId, endTime, true);
                auctions.put(listingId, au);

                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Auction started successfully\",\"auction\":" + au.toJson() + "}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Listing not found\"}");
            }
        }

        private void handlePlaceBid(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String listingId = getJsonStringField(body, "listingId").trim();
            String buyerId = getJsonStringField(body, "buyerId").trim();
            double amount = getJsonNumericField(body, "amount");

            Auction au = auctions.get(listingId);
            if (au != null && au.active) {
                if (amount <= au.currentBid) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Bid must be higher than current bid of " + au.currentBid + "\"}");
                    return;
                }

                // Check buyer balance
                User buyer = users.get(buyerId);
                CatchListing listing = findListing(listingId);
                double weight = listing != null ? (listing.verifiedWeight > 0 ? listing.verifiedWeight : listing.weight) : 1.0;
                if (buyer == null || buyer.balance < (amount * weight)) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Insufficient balance for this bid total of " + (amount * weight) + "\"}");
                    return;
                }

                au.currentBid = amount;
                au.currentBidder = buyerId;
                au.bids.add(new BidRecord(buyerId, amount, System.currentTimeMillis()));

                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Bid placed successfully\",\"auction\":" + au.toJson() + "}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Active auction not found\"}");
            }
        }

        private void handleGetAuctions(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("{");
            int count = 0;
            for (Map.Entry<String, Auction> entry : auctions.entrySet()) {
                sb.append("\"").append(entry.getKey()).append("\":").append(entry.getValue().toJson());
                if (++count < auctions.size()) sb.append(",");
            }
            sb.append("}");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleAggregateListings(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String creatorCoopId = getJsonStringField(body, "coopId").trim();
            String name = getJsonStringField(body, "name").trim();
            
            // Extract listingIds array manually from string "listingIds":["LIST-001","LIST-003"]
            List<String> listIds = new ArrayList<>();
            Pattern p = Pattern.compile("\"([A-Z0-9\\-]+)\"");
            Matcher m = p.matcher(body.substring(body.indexOf("listingIds")));
            while (m.find()) {
                listIds.add(m.group(1));
            }

            String poolId = "POOL-" + String.format("%03d", pools.size() + 1);
            CoopPool pool = new CoopPool(poolId, creatorCoopId, name, listIds, "Aggregated");
            pools.add(pool);

            // Update listings status
            for (String lid : listIds) {
                CatchListing cl = findListing(lid);
                if (cl != null) {
                    cl.status = "Aggregated";
                    cl.coopPoolId = poolId;
                }
            }

            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Catches aggregated into community pool successfully\",\"pool\":" + pool.toJson() + "}");
        }

        private void handleGetPools(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < pools.size(); i++) {
                sb.append(pools.get(i).toJson());
                if (i < pools.size() - 1) sb.append(",");
            }
            sb.append("]");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleEscrowDeposit(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String listingId = getJsonStringField(body, "listingId").trim();
            String buyerId = getJsonStringField(body, "buyerId").trim();

            CatchListing cl = findListing(listingId);
            if (cl != null) {
                double weight = cl.verifiedWeight > 0 ? cl.verifiedWeight : cl.weight;
                double totalAmount = cl.salePrice > 0 ? cl.salePrice * weight : cl.priceExpectation * weight;

                User buyer = users.get(buyerId);
                if (buyer != null && buyer.balance >= totalAmount) {
                    buyer.balance -= totalAmount;
                    
                    cl.status = "Pending Escrow";
                    cl.buyerId = buyerId;
                    cl.salePrice = cl.salePrice > 0 ? cl.salePrice : cl.priceExpectation;
                    cl.passportId = "SL-PV-" + String.format("%06d", (int)(Math.random() * 1000000)) + "-" + String.format("%04d", (int)(Math.random() * 1000));
                    
                    String txId = "ESC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                    EscrowTx tx = new EscrowTx(txId, listingId, buyerId, cl.fisherId, totalAmount, "Locked");
                    escrowTxs.add(tx);

                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Payment locked in Escrow. Catch passport created.\",\"listing\":" + cl.toJson() + "}");
                } else {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Insufficient balance for escrow deposit\"}");
                }
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Listing not found\"}");
            }
        }

        private void handleEscrowRelease(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String listingId = getJsonStringField(body, "listingId").trim();

            CatchListing cl = findListing(listingId);
            if (cl != null) {
                EscrowTx targetTx = null;
                for (EscrowTx tx : escrowTxs) {
                    if (tx.listingId.equals(listingId) && tx.status.equals("Locked")) {
                        targetTx = tx;
                        break;
                    }
                }

                if (targetTx != null) {
                    targetTx.status = "Released";
                    cl.status = "Completed";

                    // Release funds to fisher balance
                    User fisher = users.get(cl.fisherId);
                    if (fisher != null) {
                        fisher.balance += targetTx.amount;
                    }

                    // Update Fisher Trade Profile
                    FisherTradeProfile ftp = tradeProfiles.get(cl.fisherId);
                    if (ftp == null) {
                        ftp = new FisherTradeProfile(cl.fisherId, 0.0, 100, 5.0, 0);
                        tradeProfiles.put(cl.fisherId, ftp);
                    }
                    ftp.completedSalesCount++;
                    ftp.salesVolume += targetTx.amount;
                    ftp.reliabilityScore = Math.min(100, ftp.reliabilityScore + 1); // bump reliability
                    
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Funds successfully released to fisher wallet!\",\"listing\":" + cl.toJson() + "}");
                } else {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"No locked escrow transaction found for this listing\"}");
                }
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Listing not found\"}");
            }
        }

        private void handleGetEscrowTxs(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < escrowTxs.size(); i++) {
                sb.append(escrowTxs.get(i).toJson());
                if (i < escrowTxs.size() - 1) sb.append(",");
            }
            sb.append("]");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleBookService(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String type = getJsonStringField(body, "type").trim();
            String itemId = getJsonStringField(body, "itemId").trim();
            String providerName = getJsonStringField(body, "providerName").trim();
            double rate = getJsonNumericField(body, "rate");
            String date = getJsonStringField(body, "date").trim();
            String buyerId = getJsonStringField(body, "buyerId").trim();

            String bookingId = "BK-" + String.format("%03d", bookings.size() + 1);
            Booking bk = new Booking(bookingId, type, itemId, providerName, rate, date, buyerId, "Confirmed");
            bookings.add(bk);

            // Deduct from buyer balance
            User buyer = users.get(buyerId);
            if (buyer != null) {
                buyer.balance = Math.max(0.0, buyer.balance - rate);
            }

            // Pay service provider
            for (User u : users.values()) {
                if (u.displayName.equalsIgnoreCase(providerName)) {
                    u.balance += rate;
                    break;
                }
            }

            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Booking confirmed and paid successfully\",\"booking\":" + bk.toJson() + "}");
        }

        private void handleGetBookings(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < bookings.size(); i++) {
                sb.append(bookings.get(i).toJson());
                if (i < bookings.size() - 1) sb.append(",");
            }
            sb.append("]");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleGetSfpi(HttpExchange exchange) throws IOException {
            // SamakiLink Fair Price Index: Calculates 7-day weighted average price index per species and landing location
            // Group and compute average
            Map<String, Map<String, List<Double>>> prices = new HashMap<>(); // Species -> Location -> Prices
            for (CatchListing cl : listings) {
                if (cl.status.equals("Sold") || cl.status.equals("Completed")) {
                    prices.putIfAbsent(cl.species, new HashMap<>());
                    prices.get(cl.species).putIfAbsent(cl.landingLocation, new ArrayList<>());
                    prices.get(cl.species).get(cl.landingLocation).add(cl.salePrice > 0 ? cl.salePrice : cl.priceExpectation);
                }
            }

            StringBuilder sb = new StringBuilder("{");
            int outerCount = 0;
            for (Map.Entry<String, Map<String, List<Double>>> outerEntry : prices.entrySet()) {
                sb.append("\"").append(outerEntry.getKey()).append("\":{");
                int innerCount = 0;
                for (Map.Entry<String, List<Double>> innerEntry : outerEntry.getValue().entrySet()) {
                    double sum = 0;
                    for (double p : innerEntry.getValue()) sum += p;
                    double avg = sum / innerEntry.getValue().size();
                    // round to 2 dec
                    avg = Math.round(avg * 100.0) / 100.0;

                    sb.append("\"").append(innerEntry.getKey()).append("\":").append(avg);
                    if (++innerCount < outerEntry.getValue().size()) sb.append(",");
                }
                sb.append("}");
                if (++outerCount < prices.size()) sb.append(",");
            }
            sb.append("}");

            // Default fallbacks if empty
            if (sb.toString().equals("{}")) {
                sendJsonResponse(exchange, 200, "{\"Tilapia\":{\"Dunga Beach\":350.0,\"Homa Bay\":330.0},\"Nile Perch\":{\"Dunga Beach\":460.0,\"Homa Bay\":450.0},\"Omena (Dagaa)\":{\"Dunga Beach\":160.0,\"Homa Bay\":145.0}}");
            } else {
                sendJsonResponse(exchange, 200, sb.toString());
            }
        }

        private void handleGetTradeProfiles(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("{");
            int count = 0;
            for (Map.Entry<String, FisherTradeProfile> entry : tradeProfiles.entrySet()) {
                sb.append("\"").append(entry.getKey()).append("\":").append(entry.getValue().toJson());
                if (++count < tradeProfiles.size()) sb.append(",");
            }
            sb.append("}");
            sendJsonResponse(exchange, 200, sb.toString());
        }

        private void handleGetMarketFairness(HttpExchange exchange) throws IOException {
            // Computes mock analytical metrics including fairness index, total volume, total post harvest loss prevented
            double totalWeight = 0;
            double soldWeight = 0;
            int totalQuality = 0;
            int qualityCount = 0;
            double totalEscrowLocked = 0;
            double totalEscrowReleased = 0;

            for (CatchListing cl : listings) {
                totalWeight += cl.weight;
                if (cl.status.equals("Sold") || cl.status.equals("Completed")) {
                    soldWeight += cl.verifiedWeight > 0 ? cl.verifiedWeight : cl.weight;
                }
                if (cl.qualityScore > 0) {
                    totalQuality += cl.qualityScore;
                    qualityCount++;
                }
            }

            for (EscrowTx tx : escrowTxs) {
                if (tx.status.equals("Locked")) {
                    totalEscrowLocked += tx.amount;
                } else if (tx.status.equals("Released")) {
                    totalEscrowReleased += tx.amount;
                }
            }

            double averageQuality = qualityCount > 0 ? (double) totalQuality / qualityCount : 8.5;
            double marketFairnessIndex = 86.4; // Out of 100 based on standard dev from index
            double postHarvestLossPreventedKg = soldWeight * 0.28; // Assuming 28% would have spoiled without SamakiLink cold chain / immediate market access

            sendJsonResponse(exchange, 200, String.format(
                "{\"marketFairnessIndex\":%.1f,\"totalVolumeKg\":%.2f,\"soldVolumeKg\":%.2f,\"averageQualityScore\":%.1f,\"totalEscrowLocked\":%.2f,\"totalEscrowReleased\":%.2f,\"postHarvestLossPreventedKg\":%.2f}",
                marketFairnessIndex, totalWeight, soldWeight, averageQuality, totalEscrowLocked, totalEscrowReleased, postHarvestLossPreventedKg
            ));
        }

        private void handleOfflineSync(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            // Expects a JSON array of catch listings
            // Simple parsing of lists
            int syncCount = 0;
            
            // Look for blocks between { and }
            Pattern pattern = Pattern.compile("\\{[^\\}]+\\}");
            Matcher matcher = pattern.matcher(body);
            while (matcher.find()) {
                String obj = matcher.group();
                String fisherId = getJsonStringField(obj, "fisherId").trim();
                String species = getJsonStringField(obj, "species").trim();
                double weight = getJsonNumericField(obj, "weight");
                String condition = getJsonStringField(obj, "condition").trim();
                String landingLocation = getJsonStringField(obj, "landingLocation").trim();
                String urgency = getJsonStringField(obj, "urgency").trim();
                double priceExpectation = getJsonNumericField(obj, "priceExpectation");
                
                if (!fisherId.isEmpty() && !species.isEmpty()) {
                    String id = "LIST-" + String.format("%03d", listings.size() + 1);
                    listings.add(new CatchListing(id, fisherId, species, weight, condition, landingLocation, urgency, priceExpectation, "Pending Verification", System.currentTimeMillis()));
                    syncCount++;
                }
            }

            sendJsonResponse(exchange, 200, String.format("{\"success\":true,\"message\":\"Successfully synchronized %d offline catch listings\"}", syncCount));
        }

        private void handleGetFeeStats(HttpExchange exchange) throws IOException {
            StringBuilder sb = new StringBuilder("{");
            sb.append("\"success\":true,");
            sb.append("\"adminEarnings\":").append(adminEarnings).append(",");
            
            // Add fees structure
            sb.append("\"fees\":{");
            int count = 0;
            for (Map.Entry<String, FeeSettings> entry : roleFees.entrySet()) {
                sb.append("\"").append(entry.getKey()).append("\":{");
                sb.append("\"regFee\":").append(entry.getValue().regFee).append(",");
                sb.append("\"monthlyFee\":").append(entry.getValue().monthlyFee);
                sb.append("}");
                if (++count < roleFees.size()) sb.append(",");
            }
            sb.append("},");
            
            // Add payments list
            sb.append("\"payments\":[");
            for (int i = 0; i < feePayments.size(); i++) {
                sb.append(feePayments.get(i).toJson());
                if (i < feePayments.size() - 1) sb.append(",");
            }
            sb.append("]");
            
            sb.append("}");
            sendJsonResponse(exchange, 200, sb.toString());
        }
        
        private void handleUpdateFees(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            
            double sellerReg = getJsonNumericField(body, "sellerReg");
            double sellerMonthly = getJsonNumericField(body, "sellerMonthly");
            double buyerReg = getJsonNumericField(body, "buyerReg");
            double buyerMonthly = getJsonNumericField(body, "buyerMonthly");
            double providerReg = getJsonNumericField(body, "providerReg");
            double providerMonthly = getJsonNumericField(body, "providerMonthly");
            
            roleFees.put("Seller", new FeeSettings(sellerReg, sellerMonthly));
            roleFees.put("Buyer", new FeeSettings(buyerReg, buyerMonthly));
            roleFees.put("ServiceProvider", new FeeSettings(providerReg, providerMonthly));
            
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Fee settings updated successfully!\"}");
        }
        
        private void handlePayInstallment(HttpExchange exchange) throws IOException {
            String body = readRequestBody(exchange);
            String username = getJsonStringField(body, "username").trim();
            
            User user = users.get(username);
            if (user == null) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"User not found\"}");
                return;
            }
            
            String category = getFeeCategory(user.role);
            FeeSettings settings = roleFees.get(category);
            double monthlyFee = (settings != null) ? settings.monthlyFee : 0.0;
            
            if (user.balance < monthlyFee) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Insufficient wallet balance to pay monthly installment of KSh " + monthlyFee + "\"}");
                return;
            }
            
            user.balance -= monthlyFee;
            adminEarnings += monthlyFee;
            String paymentId = "INST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            feePayments.add(new FeePayment(paymentId, username, user.role, "Monthly Installment", monthlyFee, System.currentTimeMillis()));
            
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Monthly installment of KSh " + monthlyFee + " paid successfully!\",\"user\":" + user.toJson() + "}");
        }

        // --- JSON Helper Parsers ---
        private String readRequestBody(HttpExchange exchange) throws IOException {
            InputStream is = exchange.getRequestBody();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = is.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
            return bos.toString(StandardCharsets.UTF_8.name());
        }

        private void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
            byte[] responseBytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(statusCode, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        }

        private String getJsonStringField(String json, String field) {
            String pattern = "\"" + field + "\"[\\s]*:[\\s]*\"([^\"]*)\"";
            Matcher matcher = Pattern.compile(pattern).matcher(json);
            if (matcher.find()) {
                return matcher.group(1);
            }
            return "";
        }

        private double getJsonNumericField(String json, String field) {
            String pattern = "\"" + field + "\"[\\s]*:[\\s]*([0-9\\.]+)";
            Matcher matcher = Pattern.compile(pattern).matcher(json);
            if (matcher.find()) {
                try {
                    return Double.parseDouble(matcher.group(1));
                } catch (NumberFormatException e) {
                    return 0.0;
                }
            }
            return 0.0;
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
}
